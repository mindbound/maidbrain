package local.maidbrain.report;

import com.github.tartaricacid.touhoulittlemaid.api.event.MaidAndItemTransformEvent;
import com.github.tartaricacid.touhoulittlemaid.api.event.MaidFavorabilityLevelChangeEvent;
import com.github.tartaricacid.touhoulittlemaid.api.event.MaidTombstoneEvent;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.BiFunction;
import local.maidbrain.MaidBrainConfig;
import local.maidbrain.net.Payloads;
import local.maidbrain.server.ChatSessions;
import local.maidbrain.server.MaidFood;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * What makes a maid report, each kind switchable in maidbrain-common.toml:
 * <ul>
 *   <li>{@code hurt_half}, {@code hurt_quarter}: her health falls below half / a quarter (one report per crossing);</li>
 *   <li>{@code no_food}: she's hurt (missing 2 or more health, where TLM's heal-meal task starts) and carries nothing a
 *       heal meal lets her eat; at most once per {@code noFoodCooldown} seconds;</li>
 *   <li>{@code threat}: a living hostile mob (vanilla's {@link Enemy} marker) from one of {@code threatMods} within
 *       {@code threatRange} blocks (checked every two seconds); at most once per {@code threatCooldown} seconds. The marker
 *       matters: the threat mods also add friendly or helper entities (Cult of Azazel's believers and traders, Spore's
 *       multipart pieces and scent markers, WariumCE's vehicle seats), none of them marked hostile;</li>
 *   <li>{@code death} (with the death message and place) and {@code tombstone} (where her things are);</li>
 *   <li>{@code favorability}: her favorability level went up;</li>
 *   <li>{@code shift_over}: her work shift ended (TLM's schedule: work until 18:00 on the day shift, until 6:00 on the
 *       night shift; never on "all day") while she had a task other than idle. TLM's tasks don't finish on their own, so
 *       this stands for "done" for now (the user's choice, 2026-11-20).</li>
 * </ul>
 * Reports are stored for her owner ({@link ReportStore}) and sent to the owner when online: at once, or, when the LLM
 * words the report ({@link ReportWording}), with her words once they come (in fixed text if they don't come within
 * {@link #WORDING_WAIT_TICKS} or the request fails).
 */
public final class ReportTriggers {
    private static final int THREAT_CHECK_TICKS = 40;
    static final int WORDING_WAIT_TICKS = 30 * 20;
    private static final float NO_FOOD_MISSING_HEALTH = 2; // MaidHealSelfTask.MAX_CHECK_MISSING_HEATH in TLM 1.5.3

    /** Game time of each maid's last report of a kind, for the cooldowns. */
    private static final Map<UUID, Map<String, Long>> LAST = new HashMap<>();
    /** Her health as the damage event began (TLM's maids apply damage after more events than vanilla's mobs). */
    private static final Map<EntityMaid, Float> HEALTH_BEFORE = new WeakHashMap<>();
    /** Maids just made from an item, with the UUID saved in it: see {@link #onToMaid}. */
    private static final List<Map.Entry<EntityMaid, UUID>> FROM_ITEMS = new ArrayList<>();
    private static int tick;
    /** Each maid's schedule and its activity at the last scan, for the shift-over report. */
    private static final Map<UUID, Shift> ACTIVITY = new HashMap<>();

    private record Shift(com.github.tartaricacid.touhoulittlemaid.entity.ai.brain.MaidSchedule schedule,
                         net.minecraft.world.entity.schedule.Activity activity) {}
    /** Reports waiting for her words before they're sent to the owner, by report id. */
    private static final Map<Long, Pending> PENDING = new HashMap<>();

    private record Pending(UUID owner, UUID maid, Component maidName, String kind, Component text, int deadline) {}

    /** Who gets a report sent at once: the owner, if online. (Replaced in the self-test.) */
    public static BiFunction<MinecraftServer, UUID, ServerPlayer> owners = (server, id) -> server.getPlayerList().getPlayer(id);

    private ReportTriggers() {}

    public static void report(EntityMaid maid, String kind, Component text) {
        report(maid, kind, text, null);
    }

    /**
     * A report; {@code journal}: how it reads in her own journal when that differs from the report to her master
     * ("Brought Bob 2 Bread" for "Brought you 2 Bread"), or null for the same.
     */
    public static void report(EntityMaid maid, String kind, Component text, @org.jetbrains.annotations.Nullable Component journal) {
        UUID owner = maid.getOwnerUUID();
        if (owner == null || !(maid.level() instanceof ServerLevel level)) return;
        MinecraftServer server = level.getServer();
        String detail = local.maidbrain.outcomes.TrackRecord.detailFor(maid, kind, level.getGameTime()); // 0.25.0
        if (detail != null) {
            text = text.copy().append(" " + detail);
            if (journal != null) journal = journal.copy().append(" " + detail);
        }
        ReportStore.Entry entry = ReportStore.get(server).add(owner, maid.getUUID(), kind, text, level.getGameTime());
        local.maidbrain.mind.MindTrace.report(maid, kind, text.getString());
        LAST.computeIfAbsent(maid.getUUID(), k -> new HashMap<>()).put(kind, level.getGameTime());
        local.maidbrain.journal.JournalSensors.onReport(maid, kind, journal == null ? text : journal);
        ServerPlayer player = owners.apply(server, owner);
        if (player == null) return;
        if (ReportWording.wanted(kind) && ReportWording.start.test(new ReportWording.Request(maid, player, entry, ReportWording.offersTools(maid, kind)))) {
            PENDING.put(entry.id(), new Pending(owner, maid.getUUID(), maid.getName(), kind, text, server.getTickCount() + WORDING_WAIT_TICKS));
        } else {
            ChatSessions.out.send(player, new Payloads.Report(maid.getUUID(), maid.getName(), kind, text, ""));
        }
    }

    /**
     * 0.17.2: a report that's kept (the report list, her journal, the Mind tab) but not sent or worded: a routine that
     * ended with its own report has told her master already.
     */
    public static void recordOnly(EntityMaid maid, String kind, Component text, @org.jetbrains.annotations.Nullable Component journal) {
        UUID owner = maid.getOwnerUUID();
        if (owner == null || !(maid.level() instanceof ServerLevel level)) return;
        String detail = local.maidbrain.outcomes.TrackRecord.detailFor(maid, kind, level.getGameTime()); // 0.25.0
        if (detail != null) {
            text = text.copy().append(" " + detail);
            if (journal != null) journal = journal.copy().append(" " + detail);
        }
        ReportStore.get(level.getServer()).add(owner, maid.getUUID(), kind, text, level.getGameTime());
        local.maidbrain.mind.MindTrace.report(maid, kind, text.getString() + " (not told again: the routine's own report said it)");
        LAST.computeIfAbsent(maid.getUUID(), k -> new HashMap<>()).put(kind, level.getGameTime());
        local.maidbrain.journal.JournalSensors.onReport(maid, kind, journal == null ? text : journal);
    }

    /**
     * Her words for a report arrived (server thread): stored with the report, sent with it if it's still waiting, and
     * (if set) the event and her words added to her TLM history, so she remembers it in later chats.
     */
    public static void onWords(MinecraftServer server, UUID owner, UUID maidId, long reportId, String chat, String tts) {
        onWords(server, owner, maidId, reportId, chat, tts, false);
    }

    /** The same; {@code eventWritten}: the event went into her history already, before her tool calls (0.14.0). */
    public static void onWords(MinecraftServer server, UUID owner, UUID maidId, long reportId, String chat, String tts, boolean eventWritten) {
        ReportStore store = ReportStore.get(server);
        if (!store.setWords(owner, maidId, reportId, chat)) return;
        ReportStore.Entry entry = store.of(owner, maidId).stream().filter(e -> e.id() == reportId).findFirst().orElse(null);
        EntityMaid maid = findMaid(server, maidId);
        if (MaidBrainConfig.WORDING_REMEMBER.get() && maid != null && entry != null) {
            if (!eventWritten) maid.getAiChatManager().addUserHistory(ReportWording.eventLine(entry));
            maid.getAiChatManager().addAssistantHistory(chat + "---" + tts);
        }
        if (entry != null && maid != null && local.maidbrain.server.Welcome.KIND.equals(entry.kind())) { // 0.26.9: her greeting, over her head when he's near
            ServerPlayer near = owners.apply(server, owner);
            double r = local.maidbrain.server.Welcome.BUBBLE_RANGE;
            if (near != null && near.level() == maid.level() && near.distanceToSqr(maid) <= r * r) maid.getChatBubbleManager().addTextChatBubble(chat);
        }
        Pending p = PENDING.remove(reportId);
        ServerPlayer player = p == null ? null : owners.apply(server, p.owner());
        if (player != null) ChatSessions.out.send(player, new Payloads.Report(p.maid(), p.maidName(), p.kind(), p.text(), chat));
    }

    /** 0.14.0: she's using tools while wording it: the report waits for her words until {@code deadline} (server ticks), if that's later. */
    public static void extendWait(long reportId, int deadline) {
        Pending p = PENDING.get(reportId);
        if (p != null && deadline > p.deadline()) {
            PENDING.put(reportId, new Pending(p.owner(), p.maid(), p.maidName(), p.kind(), p.text(), deadline));
        }
    }

    public static int deadlineOf(long reportId) {
        Pending p = PENDING.get(reportId);
        return p == null ? -1 : p.deadline();
    }

    /** The LLM couldn't word it: the report goes out in fixed text. */
    public static void onWordsFailed(MinecraftServer server, long reportId) {
        sendFixed(server, PENDING.remove(reportId));
    }

    /** Sends in fixed text the reports that waited too long for her words. */
    public static void expirePending(MinecraftServer server, int now) {
        if (PENDING.isEmpty()) return;
        var it = PENDING.values().iterator();
        while (it.hasNext()) {
            Pending p = it.next();
            if (now >= p.deadline()) {
                it.remove();
                sendFixed(server, p);
            }
        }
    }

    private static void sendFixed(MinecraftServer server, @org.jetbrains.annotations.Nullable Pending p) {
        if (p == null) return;
        ServerPlayer player = owners.apply(server, p.owner());
        if (player != null) ChatSessions.out.send(player, new Payloads.Report(p.maid(), p.maidName(), p.kind(), p.text(), ""));
    }

    public static int pendingCount() {
        return PENDING.size();
    }

    @org.jetbrains.annotations.Nullable
    static EntityMaid findMaid(MinecraftServer server, UUID id) {
        for (ServerLevel level : server.getAllLevels()) {
            if (level.getEntity(id) instanceof EntityMaid m) return m;
        }
        return null;
    }

    static boolean cooledDown(EntityMaid maid, String kind, int seconds) {
        Long last = LAST.getOrDefault(maid.getUUID(), Map.of()).get(kind);
        return last == null || maid.level().getGameTime() - last >= seconds * 20L;
    }

    /** ", by Zombie", or for damage without a source entity its kind, as " (fall)", " (on fire)", " (lightning bolt)". */
    static Component cause(DamageSource source) {
        Entity e = source.getEntity() != null ? source.getEntity() : source.getDirectEntity();
        if (e != null) return ReportText.tr("maidbrain.report.cause.entity", e.getName());
        String kind = source.getMsgId().replaceAll("([a-z])([A-Z])", "$1 $2").replace('_', ' ').toLowerCase(java.util.Locale.ROOT);
        return ReportText.tr("maidbrain.report.cause.other", kind);
    }

    public static void onDamagePre(LivingDamageEvent.Pre event) {
        if (event.getEntity() instanceof EntityMaid maid && !maid.level().isClientSide()) HEALTH_BEFORE.put(maid, maid.getHealth());
    }

    public static void onDamage(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof EntityMaid maid) || maid.level().isClientSide()) return;
        Float was = HEALTH_BEFORE.remove(maid);
        if (maid.getOwnerUUID() == null) return;
        float max = maid.getMaxHealth(), after = maid.getHealth(), before = was != null ? was : after + event.getNewDamage();
        if (after <= 0) return; // a death is its own report
        if (MaidBrainConfig.REPORT_HURT.get()) {
            String hp = "%d/%d".formatted((int) Math.ceil(after), (int) Math.ceil(max));
            if (before > max * 0.25f && after <= max * 0.25f) {
                report(maid, "hurt_quarter", ReportText.tr("maidbrain.report.hurt_quarter", hp, cause(event.getSource())));
            } else if (before > max * 0.5f && after <= max * 0.5f) {
                report(maid, "hurt_half", ReportText.tr("maidbrain.report.hurt_half", hp, cause(event.getSource())));
            }
        }
        if (MaidBrainConfig.REPORT_NO_FOOD.get() && max - after >= NO_FOOD_MISSING_HEALTH
                && cooledDown(maid, "no_food", MaidBrainConfig.NO_FOOD_COOLDOWN.get()) && MaidFood.count(maid) == 0) {
            report(maid, "no_food", ReportText.tr("maidbrain.report.no_food"));
        }
    }

    public static void onDeath(LivingDeathEvent event) {
        if (event.isCanceled() || !(event.getEntity() instanceof EntityMaid maid) || maid.level().isClientSide()) return;
        if (!MaidBrainConfig.REPORT_DEATH.get() || maid.getOwnerUUID() == null) return;
        BlockPos p = maid.blockPosition();
        report(maid, "death", ReportText.tr("maidbrain.report.death", event.getSource().getLocalizedDeathMessage(maid),
                p.getX(), p.getY(), p.getZ(), maid.level().dimension().location().toString()));
    }

    public static void onTombstone(MaidTombstoneEvent event) {
        if (event.isCanceled() || !MaidBrainConfig.REPORT_DEATH.get()) return;
        EntityMaid maid = event.getMaid();
        if (maid.level().isClientSide() || maid.getOwnerUUID() == null) return;
        BlockPos p = event.getTombstone().blockPosition();
        report(maid, "tombstone", ReportText.tr("maidbrain.report.tombstone", p.getX(), p.getY(), p.getZ()));
    }

    public static void onFavorability(MaidFavorabilityLevelChangeEvent event) {
        EntityMaid maid = event.getMaid();
        if (maid.level().isClientSide() || !MaidBrainConfig.REPORT_FAVORABILITY.get() || event.getNewLevel() <= event.getOldLevel()) return;
        report(maid, "favorability", ReportText.tr("maidbrain.report.favorability", event.getNewLevel()));
    }

    /**
     * A maid made from an item: TLM's photo and soul-jar items restore her UUID (after this event), its film doesn't
     * (a revived maid is a new entity). A tick later, if her UUID isn't the saved one, her reports move to the new one.
     */
    public static void onToMaid(MaidAndItemTransformEvent.ToMaid event) {
        EntityMaid maid = event.getMaid();
        if (maid.level() == null || maid.level().isClientSide() || !event.getData().hasUUID("UUID")) return;
        FROM_ITEMS.add(Map.entry(maid, event.getData().getUUID("UUID")));
    }

    public static void onServerTick(ServerTickEvent.Post event) {
        settleFromItems(event.getServer());
        expirePending(event.getServer(), event.getServer().getTickCount());
        if (++tick % THREAT_CHECK_TICKS == 0) {
            scanThreats(event.getServer());
            scanShifts(event.getServer());
            local.maidbrain.journal.Diary.scan(event.getServer());
        }
    }

    /**
     * Every owned maid: did her work shift just end? (Compared with the last scan, every two seconds.) Only when the
     * time ran out: a change of her schedule (day shift to night shift at noon) isn't the end of a shift.
     */
    public static void scanShifts(MinecraftServer server) {
        for (ServerLevel level : server.getAllLevels()) {
            for (EntityMaid maid : level.getEntities(EntityMaid.TYPE, m -> m.isAlive() && m.getOwnerUUID() != null)) {
                var now = maid.getScheduleDetail();
                Shift was = ACTIVITY.put(maid.getUUID(), new Shift(maid.getSchedule(), now));
                boolean ended = was != null && was.schedule() == maid.getSchedule()
                        && was.activity() == net.minecraft.world.entity.schedule.Activity.WORK && now != net.minecraft.world.entity.schedule.Activity.WORK;
                String daily = ended ? local.maidbrain.outcomes.TrackRecord.shiftEnded(maid) : null; // 0.25.0: her daily line, into her journal
                if (ended && MaidBrainConfig.REPORT_SHIFT.get()
                        && maid.getTask() != com.github.tartaricacid.touhoulittlemaid.entity.task.TaskManager.getIdleTask()) {
                    Component shift = Component.translatable("gui.touhou_little_maid.schedule." + maid.getSchedule().name().toLowerCase(java.util.Locale.ROOT));
                    String paused = local.maidbrain.routines.Runner.pausedNote(maid); // 0.17.3: her routine stopped partway, not done
                    net.minecraft.network.chat.MutableComponent text = paused != null ? ReportText.tr("maidbrain.report.shift_over.routine", shift, paused)
                            : ReportText.tr("maidbrain.report.shift_over", shift, maid.getTask().getName());
                    report(maid, "shift_over", daily == null ? text : text.append(" " + daily));
                }
                if (ended) local.maidbrain.journal.Diary.onShiftEnd(maid);
            }
        }
    }

    public static void settleFromItems(MinecraftServer server) {
        if (FROM_ITEMS.isEmpty()) return;
        for (Map.Entry<EntityMaid, UUID> e : FROM_ITEMS) {
            if (!e.getKey().getUUID().equals(e.getValue())) {
                ReportStore.get(server).move(e.getValue(), e.getKey().getUUID());
                local.maidbrain.journal.Journal.move(server, e.getValue(), e.getKey().getUUID());
                local.maidbrain.outcomes.OutcomeFiles.move(server, e.getValue(), e.getKey().getUUID()); // 0.24.0
                local.maidbrain.senses.Events.onRevived(e.getKey(), e.getValue()); // 0.21.0: a new UUID: brought back from a film
            }
        }
        FROM_ITEMS.clear();
    }

    /** Every owned maid in every dimension, each at most once per threat cooldown. */
    public static void scanThreats(MinecraftServer server) {
        if (!MaidBrainConfig.REPORT_THREAT.get()) return;
        List<? extends String> mods = MaidBrainConfig.THREAT_MODS.get();
        if (mods.isEmpty()) return;
        int range = MaidBrainConfig.THREAT_RANGE.get();
        int cooldown = MaidBrainConfig.THREAT_COOLDOWN.get();
        for (ServerLevel level : server.getAllLevels()) {
            for (EntityMaid maid : level.getEntities(EntityMaid.TYPE, m -> m.isAlive() && m.getOwnerUUID() != null)) {
                if (!cooledDown(maid, "threat", cooldown)) continue;
                checkThreats(maid, mods, range);
            }
        }
    }

    /**
     * Reports the threats near her, if any; returns how many there were. 0.20.0 ({@code senses.threatsFromSight}): the
     * ones she has seen within the range in her latest glances ("Saw an Ogre (15 blocks east, coming at her)."); blows
     * she only felt are the hurt report's.
     */
    public static int checkThreats(EntityMaid maid, List<? extends String> mods, int range) {
        if (local.maidbrain.senses.Tracks.fromSight(maid)) {
            long now = maid.level().getGameTime();
            List<local.maidbrain.senses.Tracks.Track> seen = new java.util.ArrayList<>();
            for (local.maidbrain.senses.Tracks.Track t : local.maidbrain.senses.Tracks.threats(maid, mods, now, SEEN_NOW)) {
                if (t.seenWithin(now, SEEN_NOW) && t.at != null && t.at.distanceToSqr(maid.position()) <= (double) range * range) seen.add(t);
            }
            if (seen.isEmpty()) return checkHeardThreats(maid, mods, range, now);
            local.maidbrain.senses.Tracks.Track n = seen.getFirst();
            String where = local.maidbrain.senses.Tracks.where(maid, n);
            Component text = seen.size() == 1 ? ReportText.tr("maidbrain.report.threat_seen_one", n.what, where)
                    : ReportText.tr("maidbrain.report.threat_seen_many", seen.size(), n.what, where);
            report(maid, "threat", text);
            return seen.size();
        }
        List<LivingEntity> threats = threatsNear(maid, mods, range);
        if (threats.isEmpty()) return 0;
        LivingEntity nearest = threats.stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(maid))).orElseThrow();
        int dist = (int) Math.round(Math.sqrt(nearest.distanceToSqr(maid)));
        Component text = threats.size() == 1
                ? ReportText.tr("maidbrain.report.threat_one", nearest.getName(), dist)
                : ReportText.tr("maidbrain.report.threat_many", threats.size(), nearest.getName(), dist);
        report(maid, "threat", text);
        return threats.size();
    }

    /**
     * 0.22.0: none in sight, but threats she heard just now and could tell for what they are ("Heard an Ogre (about 15
     * blocks north-east, behind a wall)."), at where she thinks they are; not one she has got used to hearing there.
     */
    static int checkHeardThreats(EntityMaid maid, List<? extends String> mods, int range, long now) {
        List<local.maidbrain.senses.Tracks.Track> heard = new java.util.ArrayList<>();
        for (local.maidbrain.senses.Tracks.Track t : local.maidbrain.senses.Tracks.threats(maid, mods, now, SEEN_NOW)) {
            if (t.byEar() && t.heardWithin(now, SEEN_NOW) && !t.heardUsed && t.heardAt.distanceToSqr(maid.position()) <= (double) range * range) heard.add(t);
        }
        if (heard.isEmpty()) return 0;
        local.maidbrain.senses.Tracks.Track n = heard.getFirst();
        String where = local.maidbrain.senses.Tracks.where(maid, n);
        Component text = heard.size() == 1 ? ReportText.tr("maidbrain.report.threat_heard_one", n.what, where)
                : ReportText.tr("maidbrain.report.threat_heard_many", heard.size(), n.what, where);
        report(maid, "threat", text);
        return heard.size();
    }

    /** 0.20.0: a threat seen within this many ticks counts as in sight now (her passive glances come every 10). */
    public static final long SEEN_NOW = 40;

    /** Living hostile mobs (vanilla's {@link Enemy} marker) of the threat mods within {@code range} blocks of her. */
    public static List<LivingEntity> threatsNear(EntityMaid maid, List<? extends String> mods, int range) {
        if (mods.isEmpty()) return List.of();
        return maid.level().getEntitiesOfClass(LivingEntity.class, maid.getBoundingBox().inflate(range),
                e -> e.isAlive() && e != maid && e instanceof Enemy && mods.contains(BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getNamespace())
                        && e.distanceToSqr(maid) <= (double) range * range);
    }

    /** For the self-test: forget the cooldowns. */
    public static void resetCooldowns() {
        LAST.clear();
        ACTIVITY.clear();
    }
}
