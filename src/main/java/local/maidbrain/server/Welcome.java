package local.maidbrain.server;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;
import local.maidbrain.MaidBrain;
import local.maidbrain.MaidBrainConfig;
import local.maidbrain.journal.Journal;
import local.maidbrain.link.MaidLinks;
import local.maidbrain.report.ReportStore;
import local.maidbrain.report.ReportTriggers;
import local.maidbrain.report.ReportWording;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * 0.26.9: Maid Brain's own welcome greeting, phase 2 of taking over from Self-Talk (the roadmap tab "Taking over from
 * Self-Talk"; the user's choices of 2026-12-07: time away and where things stand, the maids within chat range, shown
 * like a worded report). When her master joins the world, each of his maids that Maid Brain's chat reaches (loaded,
 * within {@code chat.range} in his dimension) greets him once, one a second from 2 seconds after he joins until
 * {@code welcome.seconds}: a report of kind {@value #KIND} that her LLM words in her voice ({@link ReportWording}), so it
 * shows in her conversation with her words, as a toast while the screen is closed, as a bubble over her head when she's
 * within 16 blocks of him, and goes into her history as the event and her words. Not while she's asleep (she greets
 * him if she wakes within the window), not without an LLM site she can use, not with the report wording off
 * ({@code reports.wording}), and not after an absence shorter than {@code welcome.minMinutes} (unknown absences greet).
 * If her LLM fails, the event goes out as a plain report, like any report's.
 *
 * <p>In single player the world stands still while he's away, so what she's told is how long he was gone by the clock
 * ({@link Presence}) and where things stand; when the world ran on (a server), also what she reported meanwhile.
 */
public final class Welcome {
    public static final String KIND = "welcome";
    /** One greeting a second, server-wide; the first two seconds left to the world (chunks, her history) to settle. */
    static final int SPACING = 20, SETTLE = 40;
    /** His presence noted once a minute while he's on, so a crash still leaves a time. */
    static final int HEARTBEAT = 1200;
    /** Game ticks that count as the world having run on while he was away. */
    static final long RAN_ON = 1200;
    /** A bubble over her head when she's this close to him (blocks). */
    public static final double BUBBLE_RANGE = 16;

    /** The clock, a seam for the self-test. */
    public static LongSupplier clock = System::currentTimeMillis;
    /** Seams for the self-test: a player by id, and whether a maid can talk to him through her LLM site. */
    public static java.util.function.BiFunction<MinecraftServer, UUID, ServerPlayer> players = (s, id) -> s.getPlayerList().getPlayer(id);
    public static java.util.function.BiPredicate<EntityMaid, ServerPlayer> canTalk = (m, p) -> ReportWording.usableSite(m, p) != null;

    /** A login waiting for greetings: when (server tick), how long he was away (ms, -1 unknown), game times, who greeted. */
    public record Login(long tick, long awayMs, long leftGameTime, long loginGameTime, Set<UUID> greeted) {}

    static final Map<UUID, Login> LOGINS = new ConcurrentHashMap<>();
    static long lastGreet = Long.MIN_VALUE / 2;

    private Welcome() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) onLogin(p);
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) onLogout(p);
        });
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> tick(e.getServer()));
    }

    public static void onLogin(ServerPlayer p) {
        try {
            MinecraftServer server = p.server;
            Presence pr = Presence.get(server);
            Presence.Seen s = pr.seen(p.getUUID());
            long now = clock.getAsLong(), game = server.overworld().getGameTime();
            LOGINS.put(p.getUUID(), new Login(server.getTickCount(), s == null ? -1 : Math.max(0, now - s.realMs()), s == null ? -1 : s.gameTime(),
                    game, ConcurrentHashMap.newKeySet()));
            pr.saw(p.getUUID(), now, game);
        } catch (RuntimeException e) {
            MaidBrain.LOG.warn("Maid Brain: couldn't note a player joining for the welcome", e);
        }
    }

    public static void onLogout(ServerPlayer p) {
        LOGINS.remove(p.getUUID());
        try {
            Presence.get(p.server).saw(p.getUUID(), clock.getAsLong(), p.server.overworld().getGameTime());
        } catch (RuntimeException e) {
            MaidBrain.LOG.warn("Maid Brain: couldn't note a player leaving", e);
        }
    }

    /** The login waiting for greetings for a player, or null (for the self-test). */
    @Nullable
    public static Login login(UUID player) {
        return LOGINS.get(player);
    }

    /** For the self-test: forget logins and the spacing. */
    public static void reset() {
        LOGINS.clear();
        lastGreet = Long.MIN_VALUE / 2;
    }

    static void tick(MinecraftServer server) {
        tick(server, server.getTickCount());
    }

    /** One server tick at {@code t} (the self-test passes its own). */
    public static void tick(MinecraftServer server, long t) {
        if (t % HEARTBEAT == 0) {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) Presence.get(server).saw(p.getUUID(), clock.getAsLong(), server.overworld().getGameTime());
        }
        if (LOGINS.isEmpty()) return;
        boolean on;
        int window, minMinutes;
        try {
            on = MaidBrainConfig.WELCOME.get() && ReportWording.wanted(KIND); // a greeting in her words, or none
            window = MaidBrainConfig.WELCOME_SECONDS.get() * 20;
            minMinutes = MaidBrainConfig.WELCOME_MIN_MINUTES.get();
        } catch (RuntimeException notLoaded) {
            return;
        }
        for (Iterator<Map.Entry<UUID, Login>> it = LOGINS.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, Login> en = it.next();
            Login l = en.getValue();
            long age = t - l.tick();
            ServerPlayer p = players.apply(server, en.getKey());
            if (!on || p == null || age > window || l.awayMs() >= 0 && l.awayMs() < minMinutes * 60_000L) {
                it.remove();
                continue;
            }
            if (age < SETTLE || t - lastGreet < SPACING) continue;
            EntityMaid next = next(p, l);
            if (next == null) continue;
            l.greeted().add(next.getUUID());
            lastGreet = t;
            greet(next, p, l);
            return;
        }
    }

    /** The next of his maids to greet him: reached by Maid Brain's chat, his, awake, with an LLM site she can use. */
    @Nullable
    static EntityMaid next(ServerPlayer p, Login l) {
        for (MaidLinks.Reach r : MaidLinks.reachable(p)) {
            EntityMaid m = r.maid();
            if (l.greeted().contains(m.getUUID()) || !p.getUUID().equals(m.getOwnerUUID()) || m.isSleeping()) continue;
            if (!canTalk.test(m, p)) continue;
            return m;
        }
        return null;
    }

    static void greet(EntityMaid maid, ServerPlayer p, Login l) {
        try {
            long now = maid.level().getGameTime();
            String away = l.awayMs() >= 0 ? "after " + span(l.awayMs()) + " away" : "";
            String master = local.maidbrain.world.Errands.masterName(maid);
            ReportTriggers.report(maid, KIND, Component.literal(text(maid, l, now)),
                    Component.literal(master + " came back" + (away.isEmpty() ? "" : " " + away) + "."));
        } catch (RuntimeException e) {
            MaidBrain.LOG.warn("Maid Brain: couldn't greet her master", e);
        }
    }

    /**
     * "You're back after about 2 days away (real time; nothing moved in this world meanwhile). She's on her routine
     * "Harvest Time", at home." On a server, where the world ran on: how long it ran, and what she reported meanwhile.
     */
    public static String text(EntityMaid maid, Login l, long now) {
        StringBuilder b = new StringBuilder("You're back");
        long ran = l.leftGameTime() < 0 ? -1 : Math.max(0, l.loginGameTime() - l.leftGameTime());
        if (l.awayMs() >= 0) {
            b.append(" after ").append(span(l.awayMs())).append(" away");
            if (ran >= 0) b.append(ran < RAN_ON ? " (real time; nothing moved in this world meanwhile)" : " (real time; " + gameSpan(ran) + " passed in this world)");
        }
        b.append(". ").append(state(maid)).append('.');
        if (ran >= RAN_ON) {
            String since = since(maid, l);
            if (!since.isEmpty()) b.append(' ').append(since);
        }
        return b.toString();
    }

    /** Where things stand: her errand, else her routine or task, and whether she's home or following him. */
    static String state(EntityMaid maid) {
        String errand = local.maidbrain.world.Errands.doing(maid);
        if (errand != null && !errand.isBlank()) return "She's " + errand;
        boolean home = local.maidbrain.routines.WorkAs.realHomeMode(maid);
        String where = maid.isMaidInSittingPose() ? ", sitting" : home ? ", at home" : ", following you";
        String routine = local.maidbrain.routines.Runner.onTask(maid) ? local.maidbrain.routines.Runner.taskRoutineNow(maid) : "";
        if (!routine.isEmpty()) return "She's on her routine \"" + routine + "\"" + where;
        String id = maid.getTask().getUid().toString();
        if (id.equals("touhou_little_maid:idle")) return "She's idle" + where;
        return "She's working as " + local.maidbrain.routines.GameWorld.taskName(maid.getTask()) + where;
    }

    /** On a server: her reports while he was away (the last three) and how many journal lines she wrote. */
    static String since(EntityMaid maid, Login l) {
        if (!(maid.level() instanceof net.minecraft.server.level.ServerLevel level) || maid.getOwnerUUID() == null) return "";
        MinecraftServer server = level.getServer();
        List<String> reports = new ArrayList<>();
        for (ReportStore.Entry e : ReportStore.get(server).of(maid.getOwnerUUID(), maid.getUUID())) {
            if (e.kind().equals(KIND) || e.gameTime() <= l.leftGameTime() || e.gameTime() > l.loginGameTime()) continue;
            reports.add(e.text().getString());
        }
        int lines = 0;
        for (Journal.Entry e : Journal.entries(server, maid.getUUID())) {
            if (e.gameTime() > l.leftGameTime() && e.gameTime() <= l.loginGameTime()) lines++;
        }
        if (reports.isEmpty() && lines == 0) return "While you were away she reported nothing.";
        StringBuilder b = new StringBuilder("While you were away: ");
        if (reports.isEmpty()) b.append("no reports");
        else {
            List<String> last = reports.subList(Math.max(0, reports.size() - 3), reports.size());
            b.append(reports.size()).append(reports.size() == 1 ? " report" : " reports").append(reports.size() > 3 ? ", the last three: " : ": ")
                    .append(String.join("; ", last.stream().map(s -> "\"" + s + "\"").toList()));
        }
        if (lines > 0) b.append("; ").append(lines).append(lines == 1 ? " line" : " lines").append(" in her journal");
        return b.append('.').toString();
    }

    /** "a moment", "about 20 minutes", "about an hour", "about 3 hours", "about 2 days", "about 3 weeks". */
    public static String span(long ms) {
        long min = ms / 60_000;
        if (min < 2) return "a moment";
        if (min < 55) return "about " + min + " minutes";
        long h = Math.round(min / 60.0);
        if (h < 36) return h == 1 ? "about an hour" : "about " + h + " hours";
        long d = Math.round(min / 1440.0);
        if (d < 14) return "about " + d + " days";
        return "about " + Math.round(d / 7.0) + " weeks";
    }

    /** In-game time: "about an hour", "about 3 hours", "about a day", "about 2 days" (24,000 ticks a day, 1,000 an hour). */
    static String gameSpan(long ticks) {
        if (ticks < 24_000) {
            long h = Math.max(1, Math.round(ticks / 1000.0));
            return h == 1 ? "about an hour" : "about " + h + " hours";
        }
        long d = Math.round(ticks / 24_000.0);
        return d == 1 ? "about a day" : "about " + d + " days";
    }
}
