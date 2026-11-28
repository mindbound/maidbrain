package local.maidbrain.senses;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import local.maidbrain.MaidBrain;
import local.maidbrain.MaidBrainConfig;
import local.maidbrain.journal.Journal;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

/**
 * 0.23.0: a recording of what a maid perceives, for study (Planner's experiments, replayed through reasoners): one JSON
 * object a line in {@code logs/maidbrain-senses/<date_time>-<maid>.jsonl}, started by {@code /maidbrain record start} or,
 * with {@code senses.recordOnLoad}, when she loads. The fields were settled with Planner on the team channel
 * (2026-11-28): everything outside a line's {@code truth} is what she perceived; {@code truth} is the game's own word, for
 * scoring only. Lines: start, self (once a second), seen, left, heard, event, pause, resume, stop. Nothing runs while no
 * maid is recorded; the lines are made on the server thread and written by a thread of their own.
 */
public final class Recorder {
    private Recorder() {}

    public static final int V = 1;
    /** A creature unseen this long (ticks; two glances) has left her sight. */
    static final long LEFT_AFTER = 20;
    /** A seen creature gets a new line when it has moved this far (blocks) since its last one. */
    static final double MOVE = 2;
    /** A named place this near (blocks) is named on a line. */
    static final int PLACE_NEAR = 16;
    /** For the tests: a cap in bytes in place of the config's (0: the config's). */
    public static long testCapBytes;

    /** One creature she has in sight, as the recording last wrote it. */
    static final class Vis {
        long lastSeen;
        @Nullable
        Vec3 at;
        @Nullable
        String hand, doing;
        boolean madeOut;
        /** Why the first glance that missed it missed it, and when; null while she sees it. */
        @Nullable
        String missHow;
        long missAt;
        /** 0.23.4: what hid it at that first miss (hidden only): the block, where, how wide; null otherwise. */
        @Nullable
        JsonObject missCover;
    }

    /** One maid's recording. Its writer fields are the writer thread's alone. */
    static final class Rec {
        final UUID maid;
        final String name;
        final Path file;
        final long cap;
        EntityMaid entity;
        boolean paused;
        String dim;
        long lastSelf = Long.MIN_VALUE;
        final Map<UUID, Vis> visible = new HashMap<>();
        /** 0.23.4: the covers this glance found for ones it missed (hidden), for their first miss. */
        final Map<UUID, JsonObject> covers = new HashMap<>();
        final Map<Events.Event, String> events = new IdentityHashMap<>();
        final Map<Events.Event, Integer> eventIds = new IdentityHashMap<>();
        int nextEvent = 1;
        BlockMemory.Household places;
        long placesAt = Long.MIN_VALUE;
        long nanos;
        /** Set by the writer when it closed the file (the cap): the server thread then forgets the recording. */
        volatile boolean closed;
        volatile long lines;
        volatile long bytes;
        // the writer's
        BufferedWriter out;
        boolean failed;
        final Map<String, Integer> counts = new LinkedHashMap<>();

        Rec(EntityMaid m, Path file, long cap) {
            this.maid = m.getUUID();
            this.name = m.getName().getString();
            this.file = file;
            this.cap = cap;
            this.entity = m;
            this.dim = m.level().dimension().location().toString();
        }
    }

    static final Map<UUID, Rec> ACTIVE = new LinkedHashMap<>();
    /** recordOnLoad: the maids that had a recording this session (stopped by the command: not started again). */
    static final Set<UUID> SESSION = new HashSet<>();

    public static void register() {
        NeoForge.EVENT_BUS.addListener(Recorder::onTick);
        NeoForge.EVENT_BUS.addListener(Recorder::onJoin);
        NeoForge.EVENT_BUS.addListener(Recorder::onCommands);
        NeoForge.EVENT_BUS.addListener((ServerStoppingEvent e) -> {
            stopAll(e.getServer(), "world stopping");
            sync();
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> {
            ACTIVE.clear();
            SESSION.clear();
        });
    }

    /** Whether this maid is being recorded (cheap: the hooks ask it first). */
    public static boolean on(EntityMaid maid) {
        return !ACTIVE.isEmpty() && ACTIVE.containsKey(maid.getUUID());
    }

    public static boolean recording(UUID maid) {
        return ACTIVE.containsKey(maid);
    }

    @Nullable
    public static Path file(UUID maid) {
        Rec r = ACTIVE.get(maid);
        return r == null ? null : r.file;
    }

    // ---- start and stop -----------------------------------------------------------------------------------------

    /** Starts her recording; what it says. {@code how}: "command" or "on load". */
    public static String start(EntityMaid maid, String how) {
        if (maid.getServer() == null || maid.getOwnerUUID() == null) return maid.getName().getString() + " has no master: nothing to record for.";
        Rec had = ACTIVE.get(maid.getUUID());
        if (had != null) return maid.getName().getString() + " is already being recorded, to " + had.file.getFileName() + ".";
        Path dir = FMLPaths.GAMEDIR.get().resolve("logs").resolve("maidbrain-senses");
        String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss"));
        String safe = maid.getName().getString().replaceAll("[^A-Za-z0-9_-]+", "_");
        Path file = dir.resolve(stamp + "-" + safe + ".jsonl");
        for (Rec r : ACTIVE.values()) if (r.file.equals(file)) file = dir.resolve(stamp + "-" + safe + "-" + maid.getUUID().toString().substring(0, 8) + ".jsonl");
        if (Files.exists(file)) file = dir.resolve(stamp + "-" + safe + "-" + maid.getUUID().toString().substring(0, 8) + ".jsonl");
        long cap = testCapBytes > 0 ? testCapBytes : capBytes();
        Rec r = new Rec(maid, file, cap);
        ACTIVE.put(r.maid, r);
        SESSION.add(r.maid);
        long now = maid.level().getGameTime();
        JsonObject o = line("start", now);
        o.addProperty("v", V);
        o.addProperty("mod", version());
        o.addProperty("maid", r.name);
        o.addProperty("uuid", r.maid.toString());
        o.addProperty("dim", r.dim);
        long dayTime = maid.level().getDayTime();
        o.addProperty("day", Journal.day(dayTime));
        o.addProperty("dayTime", Math.floorMod(dayTime, 24000L));
        o.addProperty("how", how);
        JsonObject settings = new JsonObject();
        for (SightTuning.Key k : SightTuning.Key.values()) settings.addProperty(k.id, SightTuning.get(k));
        o.add("settings", settings);
        JsonObject sw = new JsonObject();
        sw.addProperty("creatureGlances", flag(MaidBrainConfig.CREATURE_GLANCES));
        sw.addProperty("threatsFromSight", flag(MaidBrainConfig.THREATS_FROM_SIGHT));
        sw.addProperty("recentEvents", Events.enabled());
        sw.addProperty("hearing", Hearing.enabled());
        o.add("switches", sw);
        emit(r, o);
        Deque<Events.Event> d = Events.RECORDS.get(r.maid); // what happened before it started isn't news to it
        if (d != null) for (Events.Event e : d) r.events.put(e, signature(e));
        self(r, maid, now, true);
        return "Recording " + r.name + "'s senses to logs/maidbrain-senses/" + file.getFileName() + ".";
    }

    /** Stops her recording; what it says. */
    public static String stop(UUID maid, String why, long now) {
        Rec r = ACTIVE.remove(maid);
        if (r == null) return "Not being recorded.";
        JsonObject o = line("stop", now);
        o.addProperty("why", why);
        QUEUE.add(new Job(r, o, true, null));
        return "Stopped recording " + r.name + " (" + r.file.getFileName() + ").";
    }

    public static void stopAll(MinecraftServer server, String why) {
        long now = server.overworld().getGameTime();
        for (UUID id : new ArrayList<>(ACTIVE.keySet())) stop(id, why, now);
    }

    static long capBytes() {
        try {
            return MaidBrainConfig.RECORD_MAX_MB.get() * 1024L * 1024L;
        } catch (IllegalStateException e) {
            return 64L * 1024 * 1024;
        }
    }

    static boolean flag(net.neoforged.neoforge.common.ModConfigSpec.BooleanValue v) {
        try {
            return v.get();
        } catch (IllegalStateException e) {
            return v.getDefault();
        }
    }

    static String version() {
        return ModList.get() == null ? "?" : ModList.get().getModContainerById(MaidBrain.MODID).map(c -> c.getModInfo().getVersion().toString()).orElse("?");
    }

    // ---- the server's tick: her events, once a second herself -----------------------------------------------------

    static void onTick(ServerTickEvent.Post event) {
        if (!ACTIVE.isEmpty()) tick(event.getServer(), event.getServer().getTickCount() % 20 == 0);
    }

    /** Each tick: her events made or merged; {@code second}: herself, and whether she's still there. */
    public static void tick(MinecraftServer server, boolean second) {
        long now = server.overworld().getGameTime();
        for (Iterator<Rec> it = ACTIVE.values().iterator(); it.hasNext(); ) {
            Rec r = it.next();
            if (r.closed) {
                it.remove();
                continue;
            }
            long t0 = System.nanoTime();
            events(r);
            if (second) {
                EntityMaid m = r.entity;
                if (!r.paused && (m == null || m.isRemoved())) {
                    Entity.RemovalReason why = m == null ? null : m.getRemovalReason();
                    if (why == Entity.RemovalReason.KILLED || why == Entity.RemovalReason.DISCARDED) {
                        it.remove();
                        JsonObject o = line("stop", now);
                        o.addProperty("why", "maid gone");
                        QUEUE.add(new Job(r, o, true, null));
                        continue;
                    }
                    r.paused = true;
                    JsonObject o = line("pause", now);
                    o.addProperty("why", why == Entity.RemovalReason.CHANGED_DIMENSION ? "changing dimension" : "unloaded");
                    emit(r, o);
                    r.visible.clear();
                } else if (!r.paused && m != null) {
                    self(r, m, now, false);
                    stale(r, m, now);
                }
            }
            r.nanos += System.nanoTime() - t0;
        }
    }

    /** She loads (or comes back, or arrives from another dimension): a paused recording resumes; recordOnLoad starts one. */
    static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof EntityMaid m) || m.getOwnerUUID() == null) return;
        Rec r = ACTIVE.get(m.getUUID());
        if (r != null) {
            r.entity = m;
            if (r.paused) {
                r.paused = false;
                JsonObject o = line("resume", m.level().getGameTime());
                o.addProperty("dim", m.level().dimension().location().toString());
                emit(r, o);
            }
            return;
        }
        if (SESSION.contains(m.getUUID()) || !flag(MaidBrainConfig.RECORD_ON_LOAD)) return;
        String said = start(m, "on load");
        MaidBrain.LOG.info("Maid Brain: {}", said);
    }

    static void self(Rec r, EntityMaid m, long now, boolean first) {
        if (!first && now - r.lastSelf < 20 && now >= r.lastSelf) return;
        r.lastSelf = now;
        JsonObject o = line("self", now);
        o.add("at", vec(m.position()));
        o.addProperty("yaw", round(m.getYHeadRot()));
        o.addProperty("pitch", round(m.getXRot()));
        String dim = m.level().dimension().location().toString();
        if (first || !dim.equals(r.dim)) {
            o.addProperty("dim", dim);
            r.dim = dim;
        }
        if (m.isSleeping()) o.addProperty("asleep", true);
        if (m.isInSittingPose()) o.addProperty("sitting", true);
        if (m.isPassenger()) o.addProperty("riding", true);
        place(r, m, o, m.position());
        emit(r, o);
    }

    /** Ones she hasn't seen for a while with no glance to say why (asleep, glances off): left all the same. */
    static void stale(Rec r, EntityMaid m, long now) {
        for (Iterator<Map.Entry<UUID, Vis>> it = r.visible.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, Vis> en = it.next();
            Vis v = en.getValue();
            if (now - v.lastSeen < 2 * LEFT_AFTER && now >= v.lastSeen) continue;
            it.remove();
            left(r, m, en.getKey(), v, v.missHow != null ? v.missHow : m.isSleeping() ? "asleep" : "unseen", v.missHow != null ? v.missAt : now);
        }
    }

    static String signature(Events.Event e) {
        return e.count + "|" + e.last + "|" + e.open + "|" + e.text;
    }

    static void events(Rec r) {
        Deque<Events.Event> d = Events.RECORDS.get(r.maid);
        if (d == null || d.isEmpty()) return;
        for (Events.Event e : d) {
            String sig = signature(e);
            String old = r.events.put(e, sig);
            if (sig.equals(old)) continue;
            Integer id = r.eventIds.get(e);
            if (id == null) r.eventIds.put(e, id = r.nextEvent++);
            JsonObject o = line("event", e.last);
            o.addProperty("id", id);
            o.addProperty("key", e.key);
            o.addProperty("how", e.how.name());
            o.addProperty("count", e.count);
            o.addProperty("text", e.text);
            if (e.open) o.addProperty("open", true);
            o.addProperty("first", e.first);
            o.addProperty("last", e.last);
            emit(r, o);
        }
        if (r.events.size() > 2 * d.size() + 8) { // the ones that fell off her record
            Set<Events.Event> still = java.util.Collections.newSetFromMap(new IdentityHashMap<>());
            still.addAll(d);
            r.events.keySet().retainAll(still);
            r.eventIds.keySet().retainAll(still);
        }
    }

    // ---- what she sees -------------------------------------------------------------------------------------------

    /**
     * After a glance: a line for each creature newly in sight, moved 2+ blocks, or with a new hand, doing or made-out;
     * {@code fresh}: seen again without lines (no new line); {@code why}: why the ones not seen weren't ("budget": not
     * looked at, no miss). A creature unseen for {@link #LEFT_AFTER} has left, for the reason of the first glance that
     * missed it.
     */
    static void glanced(EntityMaid maid, List<Sight.Seen> out, Set<UUID> fresh, Map<UUID, String> why, long now) {
        Rec r = ACTIVE.get(maid.getUUID());
        if (r == null || r.paused || r.closed) return;
        long t0 = System.nanoTime();
        Tracks.Store st = Tracks.of(maid);
        Set<UUID> seenNow = new HashSet<>();
        for (Sight.Seen s : out) {
            seenNow.add(s.id());
            Vis v = r.visible.get(s.id());
            boolean write = v == null;
            if (v == null) r.visible.put(s.id(), v = new Vis());
            else write = v.at == null || v.at.distanceToSqr(s.at()) >= MOVE * MOVE || s.hand() != null && !s.hand().equals(v.hand)
                    || !Objects.equals(s.doing(), v.doing) || s.recognised() != v.madeOut;
            v.lastSeen = now;
            v.missHow = null;
            v.missCover = null;
            if (!write) continue;
            v.at = s.at();
            if (s.hand() != null) v.hand = s.hand();
            v.doing = s.doing();
            v.madeOut = s.recognised();
            seen(r, maid, st.get(s.id()), s.id(), s.at(), s.distance(), s.recognised(), s.where(), s.doing(), s.hand(), s.what(), s.entity(), now);
        }
        for (UUID id : fresh) {
            seenNow.add(id);
            Vis v = r.visible.get(id);
            if (v != null) {
                v.lastSeen = now;
                v.missHow = null;
                continue;
            }
            Tracks.Track t = st.get(id); // seen a moment before the recording began: its first line from her memory
            Entity e = ((ServerLevel) maid.level()).getEntity(id);
            if (t == null || e == null) continue;
            r.visible.put(id, v = new Vis());
            v.lastSeen = now;
            v.at = e.position();
            v.madeOut = t.madeOut;
            v.doing = t.doing;
            seen(r, maid, t, id, e.position(), maid.getEyePosition().distanceTo(e.getBoundingBox().getCenter()), false, null, t.doing, null,
                    t.what, e, now);
        }
        for (Iterator<Map.Entry<UUID, Vis>> it = r.visible.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, Vis> en = it.next();
            if (seenNow.contains(en.getKey())) continue;
            Vis v = en.getValue();
            String how = why.get(en.getKey());
            if ("budget".equals(how)) continue;
            if (v.missHow == null) {
                if (how == null) { // not among those near enough to look at at all
                    Entity e = ((ServerLevel) maid.level()).getEntity(en.getKey());
                    how = e == null || e.isRemoved() ? "gone" : "far";
                }
                v.missHow = how;
                v.missAt = now;
                v.missCover = "hidden".equals(how) ? r.covers.get(en.getKey()) : null;
            }
            if (now - v.lastSeen >= LEFT_AFTER) {
                it.remove();
                left(r, maid, en.getKey(), v, v.missHow, v.missAt);
            }
        }
        r.covers.clear();
        r.nanos += System.nanoTime() - t0;
    }

    /** 0.23.4: whether a glance should say what hides this one: recorded, seen until now, no miss yet. */
    public static boolean wantsCover(EntityMaid maid, UUID id) {
        Rec r = ACTIVE.get(maid.getUUID());
        if (r == null || r.paused || r.closed) return false;
        Vis v = r.visible.get(id);
        return v != null && v.missHow == null;
    }

    /** 0.23.4: a cover reaching more than this many blocks to a side of where her line met it is "this wide or more" ({@code capped}). */
    static final double COVER_MAX = 24;

    /**
     * 0.23.4 (Planner's question: how wide is what hid it, as she sees it?): her line to it stopped at a block; turning
     * that line left and right (a quarter block at the cover's distance a step, at most 85 degrees), as long as it stays
     * stopped before it gets there. The cover she sees: a block, its distance, its width (from where the last stopped
     * line on one side met it to where the last on the other side did, across the ground) and the yaws of its edges.
     * The line is to where it was at the miss, a moment after she last saw it: it picks the cover, not a place behind it.
     */
    @Nullable
    public static JsonObject cover(net.minecraft.world.level.Level level, EntityMaid maid, Vec3 eye, Entity e) {
        Vec3 mid = e.getBoundingBox().getCenter();
        net.minecraft.world.phys.BlockHitResult hit = clipVisual(level, maid, eye, mid);
        if (hit.getType() != net.minecraft.world.phys.HitResult.Type.BLOCK) return null;
        Vec3 d = mid.subtract(eye), centre = hit.getLocation();
        double dist = Math.max(0.5, centre.distanceTo(eye));
        double step = 0.25 / dist, limit = Math.toRadians(85);
        Vec3[] edge = {centre, centre};
        double[] angle = new double[2];
        boolean capped = false;
        for (int s = 0; s < 2; s++) {
            for (int n = 1; n * step <= limit; n++) {
                double a = (s == 0 ? 1 : -1) * n * step;
                double cos = Math.cos(a), sin = Math.sin(a);
                net.minecraft.world.phys.BlockHitResult h = clipVisual(level, maid, eye, eye.add(d.x * cos - d.z * sin, d.y, d.x * sin + d.z * cos));
                if (h.getType() != net.minecraft.world.phys.HitResult.Type.BLOCK) break;
                edge[s] = h.getLocation();
                angle[s] = a;
                if (Math.hypot(edge[s].x - centre.x, edge[s].z - centre.z) > COVER_MAX) {
                    capped = true;
                    break;
                }
            }
            if (Math.abs(angle[s]) + step > limit) capped = true;
        }
        JsonObject o = new JsonObject();
        o.addProperty("block", BuiltInRegistries.BLOCK.getKey(level.getBlockState(hit.getBlockPos()).getBlock()).toString());
        o.addProperty("dist", round(dist));
        o.addProperty("width", round(Math.hypot(edge[0].x - edge[1].x, edge[0].z - edge[1].z) + 0.25));
        JsonArray yaw = new JsonArray();
        for (int s = 1; s >= 0; s--) {
            double a = angle[s], x = d.x * Math.cos(a) - d.z * Math.sin(a), z = d.x * Math.sin(a) + d.z * Math.cos(a);
            yaw.add(round(net.minecraft.util.Mth.wrapDegrees(Math.toDegrees(Math.atan2(z, x)) - 90)));
        }
        o.add("yaw", yaw);
        if (capped) o.addProperty("capped", true);
        return o;
    }

    static net.minecraft.world.phys.BlockHitResult clipVisual(net.minecraft.world.level.Level level, EntityMaid maid, Vec3 from, Vec3 to) {
        return level.clip(new net.minecraft.world.level.ClipContext(from, to, net.minecraft.world.level.ClipContext.Block.VISUAL,
                net.minecraft.world.level.ClipContext.Fluid.NONE, maid));
    }

    /** 0.23.4: a glance found what hides one that was in sight until now (see {@link #cover}). */
    public static void cover(EntityMaid maid, UUID id, @Nullable JsonObject cover) {
        Rec r = ACTIVE.get(maid.getUUID());
        if (r != null && cover != null) r.covers.put(id, cover);
    }

    static void seen(Rec r, EntityMaid maid, @Nullable Tracks.Track t, UUID id, Vec3 at, double dist, boolean madeOut, @Nullable Sight.Where where,
                     @Nullable String doing, @Nullable String hand, String what, Entity e, long now) {
        JsonObject o = line("seen", now);
        o.addProperty("id", id.toString());
        boolean known = t != null && t.madeOut; // made out now or before: she knows what it is
        o.addProperty("what", known && t.what != null ? t.what : what);
        o.addProperty("madeOut", madeOut);
        if (where != null) o.addProperty("view", where == Sight.Where.CENTRE ? "centre" : "side");
        o.add("at", vec(at));
        o.addProperty("dist", round(dist));
        if (doing != null) o.addProperty("doing", doing);
        if (hand != null) o.addProperty("hand", hand);
        String type = BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString();
        if (known) {
            o.addProperty("type", type);
            o.addProperty("hostile", t.hostile);
            o.addProperty("person", t.person);
            o.addProperty("maid", t.maid);
            o.addProperty("master", t.master);
            o.addProperty("item", t.item);
        }
        place(r, maid, o, at);
        if (!known) {
            JsonObject truth = new JsonObject();
            truth.addProperty("type", type);
            o.add("truth", truth);
        }
        emit(r, o);
    }

    static void left(Rec r, EntityMaid maid, UUID id, Vis v, String how, long t) {
        JsonObject o = line("left", t);
        o.addProperty("id", id.toString());
        o.addProperty("how", how);
        o.addProperty("last", v.lastSeen);
        Tracks.Track tr = Tracks.of(maid).get(id);
        Vec3 at = tr != null && tr.at != null ? tr.at : v.at;
        if (at != null) o.add("at", vec(at));
        if (v.missCover != null && "hidden".equals(how)) o.add("cover", v.missCover);
        if (tr != null && tr.at != null && tr.before != null && tr.last > tr.beforeTime) {
            double s = (tr.last - tr.beforeTime) / 20.0;
            o.add("vel", vec(tr.at.subtract(tr.before).scale(1 / s)));
        }
        if (at != null) place(r, maid, o, at);
        emit(r, o);
    }

    /** From her creature memory: one she saw die (or killed) leaves her sight by dying. */
    public static void died(EntityMaid maid, UUID id, long now) {
        if (!on(maid)) return;
        Rec r = ACTIVE.get(maid.getUUID());
        if (r == null || r.paused) return;
        Vis v = r.visible.remove(id);
        if (v == null) return;
        v.lastSeen = Math.max(v.lastSeen, now);
        left(r, maid, id, v, "died", now);
    }

    // ---- what she hears -----------------------------------------------------------------------------------------

    /** A sound she heard (over her threshold; ones she's used to too), after its effects (her memory's link made). */
    static void heard(EntityMaid maid, Hearing.Noise n, Hearing.Heard h, double threshold, long now) {
        Rec r = ACTIVE.get(maid.getUUID());
        if (r == null || r.paused || r.closed) return;
        long t0 = System.nanoTime();
        Vec3 ear = maid.getEyePosition();
        JsonObject o = line("heard", now);
        o.addProperty("sound", n.kind.name().toLowerCase(java.util.Locale.ROOT));
        o.addProperty("what", h.what());
        if (n.verb != null) o.addProperty("verb", n.verb);
        if (h.clear() && n.gun != null && !n.silenced) o.addProperty("gun", n.gun);
        o.add("est", vec(h.est()));
        double dEst = h.est().distanceTo(ear);
        o.addProperty("r", round(errorRadius(h.factor(), dEst, n.range)));
        o.addProperty("dir", Sight.direction(ear, h.est()));
        o.addProperty("dist", round(dEst));
        o.addProperty("factor", round(h.factor()));
        o.addProperty("blocked", h.blocked());
        if (h.through() != 0) { // 0.23.4: what it came through (Planner's question: does what muffles it also hide it?)
            JsonArray th = new JsonArray();
            for (String k : Hearing.through(h.through())) th.add(k);
            o.add("through", th);
        }
        o.addProperty("clear", h.clear());
        o.addProperty("used", h.used());
        o.addProperty("loud", round(threshold > 0 ? h.loud() / threshold : 0));
        if (n.source instanceof LivingEntity le && le != maid) { // her memory linked it to a track (Tracks.heard): what she believes
            Tracks.Track t = Tracks.of(maid).get(le.getUUID());
            if (t != null && t.heard == now) o.addProperty("track", le.getUUID().toString());
        }
        place(r, maid, o, h.est());
        JsonObject truth = new JsonObject();
        truth.addProperty("sound", n.id != null ? n.id.toString() : n.origin != null ? n.origin : "?");
        truth.add("at", vec(n.at));
        Entity src = n.truth != null ? n.truth : n.cause;
        String how = n.truth != null ? n.truthHow : n.cause != null ? "named" : null;
        if (src != null) {
            truth.addProperty("src", src.getUUID().toString());
            truth.addProperty("type", BuiltInRegistries.ENTITY_TYPE.getKey(src.getType()).toString());
            truth.add("srcAt", vec(src.position()));
            if (how != null) truth.addProperty("how", how);
        } else {
            BlockState b = n.block != null ? n.block : maid.level().getBlockState(BlockPos.containing(n.at));
            if (!b.isAir()) truth.addProperty("block", BuiltInRegistries.BLOCK.getKey(b.getBlock()).toString());
        }
        o.add("truth", truth);
        emit(r, o);
        r.nanos += System.nanoTime() - t0;
    }

    public static double errorRadiusForTest(double factor, double dEst, double range) {
        return errorRadius(factor, dEst, range);
    }

    /** How far off her guess of where it was may be (blocks), from what she knows: as her ears' estimate spreads. */
    static double errorRadius(double factor, double dEst, double range) {
        double scale = Hearing.errorScale;
        if (scale <= 0) return 0;
        double spread = Math.toRadians(6 + 25 * (1 - factor) + 10 * Math.min(1, dEst / Math.max(1, range))) * scale;
        double k = (0.1 + 0.3 * (1 - factor)) * scale;
        return dEst * Math.hypot(Math.sin(spread), k);
    }

    // ---- places, numbers -----------------------------------------------------------------------------------------

    /** The nearest named place within {@link #PLACE_NEAR} of {@code at}, as {@code place} and {@code pd}. */
    static void place(Rec r, EntityMaid maid, JsonObject o, Vec3 at) {
        long now = maid.level().getGameTime();
        if (r.places == null || now - r.placesAt >= 20 || now < r.placesAt) {
            r.places = BlockMemory.household(maid);
            r.placesAt = now;
        }
        String dim = BlockMemory.dim(maid.level());
        BlockMemory.Household hh = r.places;
        int best = -1;
        double bd = (double) PLACE_NEAR * PLACE_NEAR;
        for (int i = 0; i < hh.at().size(); i++) {
            if (!hh.dims().get(i).equals(dim)) continue;
            double d = Vec3.atCenterOf(hh.at().get(i)).distanceToSqr(at);
            if (d <= bd) {
                bd = d;
                best = i;
            }
        }
        if (best < 0) return;
        o.addProperty("place", hh.names().get(best));
        o.addProperty("pd", round(Math.sqrt(bd)));
    }

    static JsonObject line(String kind, long t) {
        JsonObject o = new JsonObject();
        o.addProperty("t", t);
        o.addProperty("kind", kind);
        return o;
    }

    static JsonArray vec(Vec3 v) {
        JsonArray a = new JsonArray();
        a.add(round(v.x));
        a.add(round(v.y));
        a.add(round(v.z));
        return a;
    }

    static double round(double d) {
        return Math.round(d * 100) / 100.0;
    }

    // ---- the writer ----------------------------------------------------------------------------------------------

    record Job(@Nullable Rec rec, @Nullable JsonObject line, boolean close, @Nullable CountDownLatch done) {}

    static final BlockingQueue<Job> QUEUE = new LinkedBlockingQueue<>();
    static Thread writer;
    static final List<Rec> OPEN = new ArrayList<>(); // the writer's

    static void emit(Rec r, JsonObject o) {
        if (r.closed) return;
        ensureWriter();
        QUEUE.add(new Job(r, o, false, null));
    }

    static synchronized void ensureWriter() {
        if (writer != null && writer.isAlive()) return;
        writer = new Thread(Recorder::writeLoop, "Maid Brain recorder");
        writer.setDaemon(true);
        writer.start();
    }

    /** Waits until every line so far is written and flushed (the tests; the server stopping). */
    public static void sync() {
        if (writer == null || !writer.isAlive()) return;
        CountDownLatch done = new CountDownLatch(1);
        QUEUE.add(new Job(null, null, false, done));
        try {
            done.await(10, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    static void writeLoop() {
        while (true) {
            Job j;
            try {
                j = QUEUE.poll(1, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                return;
            }
            if (j == null) {
                flushAll();
                continue;
            }
            if (j.done() != null) {
                flushAll();
                j.done().countDown();
                continue;
            }
            Rec r = j.rec();
            if (r == null || r.failed || r.closed && !j.close()) continue;
            try {
                if (j.close()) {
                    finish(r, j.line());
                    continue;
                }
                write(r, j.line());
                if (r.bytes > r.cap) {
                    JsonObject o = line("stop", j.line().get("t").getAsLong());
                    o.addProperty("why", "size cap");
                    finish(r, o);
                }
            } catch (IOException e) {
                r.failed = true;
                r.closed = true;
                OPEN.remove(r);
                MaidBrain.LOG.warn("Maid Brain: couldn't write {}'s recording ({}): {}", r.name, r.file, e.toString());
            }
        }
    }

    static void write(Rec r, JsonObject o) throws IOException {
        if (r.out == null) {
            Files.createDirectories(r.file.getParent());
            r.out = Files.newBufferedWriter(r.file, StandardCharsets.UTF_8);
            OPEN.add(r);
        }
        String s = o.toString();
        r.out.write(s);
        r.out.write('\n');
        r.bytes += s.getBytes(StandardCharsets.UTF_8).length + 1;
        r.lines++;
        r.counts.merge(o.get("kind").getAsString(), 1, Integer::sum);
    }

    static void finish(Rec r, JsonObject stop) throws IOException {
        if (r.out == null && r.lines == 0) { // nothing was ever written: no file for it
            r.closed = true;
            return;
        }
        JsonObject counts = new JsonObject();
        for (Map.Entry<String, Integer> en : r.counts.entrySet()) counts.addProperty(en.getKey(), en.getValue());
        stop.add("counts", counts);
        write(r, stop);
        r.out.close();
        r.out = null;
        r.closed = true;
        OPEN.remove(r);
    }

    static void flushAll() {
        for (Rec r : OPEN) {
            try {
                if (r.out != null) r.out.flush();
            } catch (IOException e) {
                MaidBrain.LOG.warn("Maid Brain: couldn't flush {}'s recording: {}", r.name, e.toString());
            }
        }
    }

    // ---- /maidbrain record ---------------------------------------------------------------------------------------

    static void onCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> d = event.getDispatcher();
        d.register(Commands.literal("maidbrain").then(Commands.literal("record").executes(Recorder::cmdStatus)
                .then(Commands.literal("start").executes(c -> cmd(c, null, true))
                        .then(Commands.literal("all").executes(c -> cmdAll(c, true)))
                        .then(Commands.argument("maid", EntityArgument.entity()).executes(c -> cmd(c, EntityArgument.getEntity(c, "maid"), true))))
                .then(Commands.literal("stop").executes(c -> cmd(c, null, false))
                        .then(Commands.literal("all").executes(c -> cmdAll(c, false)))
                        .then(Commands.argument("maid", EntityArgument.entity()).executes(c -> cmd(c, EntityArgument.getEntity(c, "maid"), false))))));
    }

    static int cmd(CommandContext<CommandSourceStack> c, @Nullable Entity named, boolean start) throws CommandSyntaxException {
        EntityMaid m = SightShow.pick(c, named);
        if (m == null) return 0;
        String said = start ? start(m, "command") : stop(m.getUUID(), "command", m.level().getGameTime());
        c.getSource().sendSuccess(() -> Component.literal("Maid Brain: " + said), false);
        return 1;
    }

    static int cmdAll(CommandContext<CommandSourceStack> c, boolean start) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        List<String> said = new ArrayList<>();
        if (start) {
            for (ServerLevel l : p.server.getAllLevels())
                for (EntityMaid m : l.getEntities(EntityMaid.TYPE, m -> m.isAlive() && p.getUUID().equals(m.getOwnerUUID()))) said.add(start(m, "command"));
        } else {
            long now = p.server.overworld().getGameTime();
            for (UUID id : new ArrayList<>(ACTIVE.keySet())) said.add(stop(id, "command", now));
        }
        String msg = said.isEmpty() ? (start ? "no maid of yours is loaded." : "nothing is being recorded.") : String.join(" ", said);
        c.getSource().sendSuccess(() -> Component.literal("Maid Brain: " + msg), false);
        return said.size();
    }

    static int cmdStatus(CommandContext<CommandSourceStack> c) {
        if (ACTIVE.isEmpty()) {
            c.getSource().sendSuccess(() -> Component.literal("Maid Brain: nothing is being recorded. /maidbrain record start [maid|all]; the files go to logs/maidbrain-senses/."), false);
            return 0;
        }
        List<String> parts = new ArrayList<>();
        for (Rec r : ACTIVE.values())
            parts.add(r.name + (r.paused ? " (paused)" : "") + ": " + r.file.getFileName() + ", " + r.lines + " lines, " + (r.bytes / 1024) + " KB, "
                    + String.format(java.util.Locale.ROOT, "%.1f", r.nanos / 1e6) + " ms on the server so far");
        c.getSource().sendSuccess(() -> Component.literal("Maid Brain: recording " + String.join("; ", parts) + "."), false);
        return parts.size();
    }

    /** "2 maids recorded, 1,234 lines" (sight memory), or null when nothing is. */
    @Nullable
    public static String stats() {
        if (ACTIVE.isEmpty()) return null;
        long lines = 0, nanos = 0;
        for (Rec r : ACTIVE.values()) {
            lines += r.lines;
            nanos += r.nanos;
        }
        return ACTIVE.size() + (ACTIVE.size() == 1 ? " maid" : " maids") + " recorded, " + lines + " lines, "
                + String.format(java.util.Locale.ROOT, "%.1f", nanos / 1e6) + " ms on the server";
    }
}
