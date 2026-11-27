package local.maidbrain.server;

import com.github.tartaricacid.touhoulittlemaid.ai.manager.entity.ChatClientInfo;
import com.github.tartaricacid.touhoulittlemaid.config.subconfig.AIConfig;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.init.InitDataAttachment;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import local.maidbrain.MaidBrain;
import local.maidbrain.MaidBrainConfig;
import local.maidbrain.link.MaidLinks;
import local.maidbrain.link.MaidLinks.Reach;
import local.maidbrain.net.Payloads;
import local.maidbrain.net.Payloads.Failure;
import local.maidbrain.net.Payloads.MaidEntry;
import local.maidbrain.net.Payloads.Target;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The server side of the chat screen. While a player has it open there is a session: the screen asks for the maid list
 * every two seconds, says which maids it shows ({@link Payloads.Watch}), and gets their histories again whenever they
 * change (checked every half second). Sending goes through TLM's own entry point,
 * {@code MaidAIChatManager.chat(message, clientInfo, player)}, the same call TLM's chat screen and Tell Maids make, so
 * TLM's checks (token budget, LLM site, character setting) and the other add-ons' hooks all apply as usual.
 */
public final class ChatSessions {
    /** Where payloads go; the self-test swaps in a recorder. */
    public interface Out {
        void send(ServerPlayer player, CustomPacketPayload payload);
    }

    public static Out out = PacketDistributor::sendToPlayer;

    private static final Pattern LANGUAGE = Pattern.compile("[a-z]{2,3}_[a-z0-9]{2,8}");
    private static final int CHECK_EVERY_TICKS = 10;

    static final class Session {
        final LinkedHashSet<UUID> watched = new LinkedHashSet<>();
        final Map<UUID, Long> signatures = new HashMap<>();
    }

    private static final Map<UUID, Session> SESSIONS = new LinkedHashMap<>();
    private static int tick;

    private ChatSessions() {}

    public static synchronized boolean hasSession(ServerPlayer player) {
        return SESSIONS.containsKey(player.getUUID());
    }

    public static synchronized List<UUID> watched(ServerPlayer player) {
        Session s = SESSIONS.get(player.getUUID());
        return s == null ? List.of() : List.copyOf(s.watched);
    }

    public static synchronized void onOpen(ServerPlayer player) {
        SESSIONS.computeIfAbsent(player.getUUID(), k -> new Session());
        out.send(player, buildList(player));
    }

    public static synchronized void onClose(ServerPlayer player) {
        SESSIONS.remove(player.getUUID());
    }

    public static synchronized void onWatch(ServerPlayer player, List<UUID> maids) {
        Session s = SESSIONS.computeIfAbsent(player.getUUID(), k -> new Session());
        s.watched.clear();
        for (UUID id : maids) {
            if (s.watched.size() >= Payloads.MAX_TARGETS) break;
            s.watched.add(id);
        }
        s.signatures.keySet().retainAll(s.watched);
        push(player, s);
    }

    public static Payloads.MaidList buildList(ServerPlayer player) {
        List<MaidEntry> entries = new ArrayList<>();
        for (Reach r : MaidLinks.reachable(player)) {
            EntityMaid m = r.maid();
            float distance = m.level() == player.level() ? (float) Math.sqrt(m.distanceToSqr(player)) : -1f;
            entries.add(new MaidEntry(m.getUUID(), m.getId(), m.getName(), distance, m.getModelId(), m.isYsmModel(),
                    r.link().id(), MaidCommands.status(m)));
        }
        int tokens = player.getData(InitDataAttachment.CHAT_TOKENS).get();
        return new Payloads.MaidList(entries, tokens, AIConfig.MAX_TOKENS_PER_PLAYER.get(), AIConfig.LLM_ENABLED.get(),
                MaidBrainConfig.RANGE.get(), Alerts.collect());
    }

    public static synchronized void onSend(ServerPlayer player, Payloads.Send send) {
        List<UUID> started = new ArrayList<>();
        List<Failure> failures = new ArrayList<>();
        Map<UUID, Target> targets = new LinkedHashMap<>();
        for (Target t : send.targets()) {
            if (targets.size() >= Payloads.MAX_TARGETS) break;
            targets.putIfAbsent(t.id(), t);
        }
        String message = send.message().strip();

        if (message.isEmpty()) {
            targets.keySet().forEach(id -> failures.add(new Failure(id, Component.translatable("maidbrain.error.empty"))));
        } else if (!AIConfig.LLM_ENABLED.get()) {
            // TLM's own wording for "the AI chat is turned off"
            targets.keySet().forEach(id -> failures.add(new Failure(id, Component.translatable("ai.touhou_little_maid.chat.disable"))));
        } else {
            String language = language(send.language(), player);
            for (Target t : targets.values()) {
                Reach r = MaidLinks.find(player, t.id());
                if (r == null) {
                    failures.add(new Failure(t.id(), Component.translatable("maidbrain.error.unreachable")));
                    continue;
                }
                EntityMaid maid = r.maid();
                ChatClientInfo info = new ChatClientInfo(language, name(t.name(), maid), List.copyOf(t.description()));
                try {
                    maid.getAiChatManager().chat(message, info, player);
                    started.add(t.id());
                } catch (Exception e) {
                    MaidBrain.LOG.error("Maid Brain: TLM couldn't start a chat with {}", maid.getName().getString(), e);
                    failures.add(new Failure(t.id(), Component.translatable("maidbrain.error.chat_failed")));
                }
            }
        }

        // Keep the maids just written to in view, so their replies arrive.
        Session s = SESSIONS.computeIfAbsent(player.getUUID(), k -> new Session());
        for (UUID id : started) {
            if (s.watched.size() >= Payloads.MAX_TARGETS) break;
            s.watched.add(id);
        }
        out.send(player, new Payloads.SendResult(started, failures));
    }

    public static String language(String fromClient, ServerPlayer player) {
        return fromClient != null && LANGUAGE.matcher(fromClient).matches() ? fromClient : player.clientInformation().language();
    }

    public static String name(String fromClient, EntityMaid maid) {
        String n = fromClient == null ? "" : fromClient.strip();
        return n.isEmpty() ? maid.getName().getString() : n;
    }

    /** Sends the histories that changed since they were last sent. */
    static void push(ServerPlayer player, Session s) {
        for (UUID id : s.watched) {
            Reach r = MaidLinks.find(player, id);
            if (r == null) continue;
            long sig = HistoryLines.signature(r.maid());
            Long old = s.signatures.get(id);
            if (old == null || old != sig) {
                s.signatures.put(id, sig);
                out.send(player, new Payloads.History(id, HistoryLines.of(r.maid())));
            }
        }
    }

    public static synchronized void onServerTick(ServerTickEvent.Post event) {
        if (SESSIONS.isEmpty() || ++tick % CHECK_EVERY_TICKS != 0) return;
        var it = SESSIONS.entrySet().iterator();
        while (it.hasNext()) {
            var e = it.next();
            ServerPlayer player = event.getServer().getPlayerList().getPlayer(e.getKey());
            if (player == null) {
                it.remove();
                continue;
            }
            push(player, e.getValue());
        }
    }

    public static synchronized void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        SESSIONS.remove(event.getEntity().getUUID());
    }

    public static synchronized void onServerStopped(ServerStoppedEvent event) {
        SESSIONS.clear();
    }

    /** For the self-test: forget the stored signatures, so the next push sends every watched history. */
    public static synchronized void forgetSignatures(ServerPlayer player) {
        Session s = SESSIONS.get(player.getUUID());
        if (s != null) s.signatures.clear();
    }

    /** For the self-test: run one round of history checks for this player now. */
    public static synchronized void pushNow(ServerPlayer player) {
        Session s = SESSIONS.get(player.getUUID());
        if (s != null) push(player, s);
    }
}
