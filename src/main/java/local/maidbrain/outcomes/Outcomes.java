package local.maidbrain.outcomes;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import local.maidbrain.MaidBrain;
import local.maidbrain.MaidBrainConfig;
import local.maidbrain.journal.Journal;
import local.maidbrain.path.Planner;
import local.maidbrain.routine.Program;
import local.maidbrain.routine.Render;
import local.maidbrain.routines.Runner;
import local.maidbrain.routines.WorkAs;
import local.maidbrain.senses.BlockMemory;
import local.maidbrain.world.ContainerMemory;
import local.maidbrain.world.Containers;
import local.maidbrain.world.Errand;
import local.maidbrain.world.Errands;
import local.maidbrain.world.Places;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * The outcome log (0.24.0, roadmap step 12 phase 1): one line for each errand, each routine run and each step, with how
 * it turned out, counted by code. Nothing of it reaches her yet (0.24.1 shows her a record from it). The fields are the
 * design's of 2026-11-23 with the planner's (planner/outcome-log-fields.md, re-confirmed with Planner on 2026-11-29).
 *
 * <p>A step line is one action: a routine's action (a Take is its walk there and the taking), or a plain errand's step,
 * a walk joined with what it was for (a walk to a place and the Take there; a walk to her master and the hand-over).
 * {@code op} is the routine language's word for it either way. Her action under way is kept in memory (a routine
 * paused for an errand keeps its own, to go on with); what was under way when the server stopped is lost.
 */
public final class Outcomes {
    public static final int V = 1;

    private Outcomes() {}

    /** Her walk at the start of an action. */
    static final class Walk {
        final long start, pausedAtStart;
        final BlockPos from;
        @Nullable final BlockPos to;
        final int dist;
        @Nullable final String fromPlace;
        @Nullable Long expected, actual;
        /** 0.24.1 (Planner): when in the walk the plan that set {@code expected} was searched, ticks from its start. */
        @Nullable Long plannedAt;
        boolean partial, reached;
        /** 0.24.1 (Planner): left out partway (she went on to the next errand, or her master was gone). */
        boolean left;
        int shortBy;
        /** 0.26.6 (Planner's want): a lead step's walk; the ticks she stood waiting for her master to catch up. */
        boolean lead;
        long waited;

        Walk(long start, long pausedAtStart, BlockPos from, @Nullable BlockPos to, @Nullable String fromPlace) {
            this.start = start;
            this.pausedAtStart = pausedAtStart;
            this.from = from;
            this.to = to;
            this.dist = to == null ? -1 : (int) Math.round(Math.sqrt(from.distSqr(to)));
            this.fromPlace = fromPlace;
        }
    }

    /** A Work as step. */
    static final class Work {
        String task = "";
        long asked = -1, worked;
        @Nullable Map<String, Integer> bagStart, gain, bagSeen;
        long gainFirst = -1, gainLast = -1; // 0.24.6: worked ticks at which her bag first and last grew
        boolean bagLeft;
        @Nullable JsonObject crops, cropsEnd;
        @Nullable String season, term, weather;
        /** 0.26.0 (Planner's spec, section 8): the step had an until; how it ended ("until" when it held, else its hours). */
        boolean until, passed;
        @Nullable String ended;
        /**
         * The times her until held and she checked before deciding: 0.26.6 a 60-tick look round; 0.26.7 at once, a glance
         * toward each way not seen within coverTask ({@code untilGlanced} counts those glances).
         */
        int untilLooks, untilGlanced;
        /** 0.26.7: TLM's farm search brought forward because she knew of a ripe crop (FarmNudge), and the ticks of its wait cut short. */
        int nudges;
        long nudgeSaved;
        /** 0.26.6 (Planner's ask): her cuts in the step, at TLM's own harvest call, and by the crop's block id. */
        int cuts;
        final Map<String, Integer> cutsBy = new LinkedHashMap<>();
    }

    /** One kind asked for in a container step or a hand-over. */
    static final class Kind {
        final String query;
        String id;
        final int asked;
        int moved = -1;

        Kind(String query, String id, int asked) {
            this.query = query;
            this.id = id;
            this.asked = asked;
        }
    }

    /** Her action under way: a step line to be. */
    static final class Act {
        final String id, in;
        final boolean routine;
        @Nullable final String runId, block;
        final int index;
        @Nullable final Errand errand;
        final long began;
        final String dim;
        final BlockPos at;
        String op = "", what = "";
        @Nullable Integer line;
        @Nullable String place, routineName, hash, json;
        /** 0.26.3: the run's routine with its calls filled in (null: no calls), and where a step inside a call comes from. */
        @Nullable String expanded;
        @Nullable JsonObject call;
        long pausedAt, paused, asked = -1;
        final List<Errand.Step> steps = new ArrayList<>();
        int lastSeq = Integer.MIN_VALUE;
        @Nullable Walk walk;
        int plans, longest, circling, tlm;
        /** 0.26.8: the times she was set back on her way (SetBack). */
        int setBack;
        /** 0.24.4: what her navigation did with each path asked of it during the action, for a walk with no plan of hers. */
        final Map<String, Integer> asks = new LinkedHashMap<>();
        double walked;
        @Nullable Vec3 last;
        /** 0.24.3 (Planner, the lead's decision): ticks she had her master in sight, the nearest she saw him, his last sighting. */
        int masterSeen;
        double masterNearest = Double.MAX_VALUE;
        long masterSighting = -1;
        final Map<String, Integer> taken = new LinkedHashMap<>(), stored = new LinkedHashMap<>(), given = new LinkedHashMap<>();
        boolean containers;
        int known = -1, free;
        final Set<BlockPos> opened = new HashSet<>();
        @Nullable Integer freeBelieved;
        @Nullable Boolean fit;
        @Nullable Map<String, Integer> believed;
        long believedAge = -1;
        final Map<String, Integer> found = new HashMap<>();
        final List<Kind> kinds = new ArrayList<>();
        final List<JsonObject> boxes = new ArrayList<>();
        @Nullable Work work;
        @Nullable Errands.Why why;
        /** 0.26.0: a routine's Work as with an until. */
        boolean until;

        Act(String id, String in, boolean routine, @Nullable String runId, @Nullable String block, int index, @Nullable Errand errand,
            long began, String dim, BlockPos at) {
            this.id = id;
            this.in = in;
            this.routine = routine;
            this.runId = runId;
            this.block = block;
            this.index = index;
            this.errand = errand;
            this.began = began;
            this.dim = dim;
            this.at = at;
        }
    }

    /** What an errand or a run began with, and the items its steps moved. */
    static final class Totals {
        final long began;
        @Nullable final Map<String, Integer> bag;
        final int hp;
        final BlockPos at;
        final String dim;
        final Map<String, Integer> taken = new LinkedHashMap<>(), stored = new LinkedHashMap<>(), given = new LinkedHashMap<>();
        /** 0.26.0: what was in her hands as it began (Planner's find: TLM puts what she picks up there when her bag is full). */
        @Nullable Map<String, Integer> hands;

        Totals(long began, @Nullable Map<String, Integer> bag, int hp, BlockPos at, String dim) {
            this.began = began;
            this.bag = bag;
            this.hp = hp;
            this.at = at;
            this.dim = dim;
        }
    }

    /** Who ended what comes next, and how (set just before; read by the end it is for). */
    record Hint(String who, String how, long t) {}

    /** A kind she was asked for in a container step, for the log. */
    public record Want(String query, String id, int asked) {}

    static final Map<UUID, Act> OPEN = new ConcurrentHashMap<>(), PAUSED = new ConcurrentHashMap<>();
    static final Map<Errand, Totals> ERRANDS = Collections.synchronizedMap(new WeakHashMap<>());
    static final Map<String, Totals> RUNS = new ConcurrentHashMap<>();
    static final Map<UUID, Hint> END_BY = new ConcurrentHashMap<>();
    /**
     * 0.26.0 (Planner's spec, section 8): a routine's failed step line, held until the run knows whether the piece after it
     * (or a Try) took the failure ({@link #settle}); then written, with {@code caught} when it was taken.
     */
    record Pending(JsonObject line, @Nullable OutcomeFiles.Def def, long now) {}
    static final Map<UUID, Pending> PENDING = new ConcurrentHashMap<>();
    /** 0.25.1: the ids of her last step line and her last errand or run line, and the tick they were written (for the Mind trace). */
    record Last(long stepAt, @Nullable String step, long endedAt, @Nullable String ended) {}
    static final Map<UUID, Last> LAST = new ConcurrentHashMap<>();
    static final AtomicLong SEQ = new AtomicLong();

    public static void register() {
        NeoForge.EVENT_BUS.addListener((com.github.tartaricacid.touhoulittlemaid.api.event.MaidWirelessIOEvent.MaidToChest e) -> bagTouched(e.getMaid()));
        NeoForge.EVENT_BUS.addListener((com.github.tartaricacid.touhoulittlemaid.api.event.MaidWirelessIOEvent.ChestToMaid e) -> bagTouched(e.getMaid()));
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.PlayerContainerEvent.Open e) -> {
            if (e.getContainer() instanceof com.github.tartaricacid.touhoulittlemaid.inventory.container.AbstractMaidContainer c && c.getMaid() != null) bagTouched(c.getMaid());
        });
    }

    /** While set (the self-test standing in for a reload), errands end without lines: nothing ended in play. */
    private static volatile boolean quiet;

    /** For the self-test: runs {@code r} with no lines written for the errands it ends (a reload, simulated). */
    public static void quietly(Runnable r) {
        quiet = true;
        try {
            r.run();
        } finally {
            quiet = false;
        }
    }

    static boolean on() {
        if (quiet) return false;
        try {
            return MaidBrainConfig.OUTCOMES.get();
        } catch (IllegalStateException e) {
            return false;
        }
    }

    static int days() {
        try {
            return MaidBrainConfig.OUTCOME_DAYS.get();
        } catch (IllegalStateException e) {
            return 60;
        }
    }

    /** At server stop. */
    static void clear() {
        OPEN.clear();
        PAUSED.clear();
        ERRANDS.clear();
        RUNS.clear();
        END_BY.clear();
        LAST.clear();
        TrackRecord.clear();
    }

    // --- ids ----------------------------------------------------------------------------------------------------------

    static String newId(String prefix, long now) {
        return prefix + "-" + Long.toString(now, 36) + "-" + Long.toString(SEQ.incrementAndGet(), 36);
    }

    static String errandId(Errand e, long now) {
        if (e.logId.isEmpty()) e.logId = newId("e", now);
        return e.logId;
    }

    static String runId(Runner.Run r) {
        return "r-" + r.id;
    }

    /** 0.26.0: the hash of a routine's steps alone (no name, notes or layout), or null when its JSON can't be read. */
    @Nullable
    static String stepsHash(String json) {
        try {
            local.maidbrain.routine.Program p = local.maidbrain.routine.ProgramJson.read(json).program();
            return p == null ? null : hash(local.maidbrain.routine.ProgramJson.stepsOnly(p));
        } catch (RuntimeException ex) {
            return null;
        }
    }

    /** A short hash of a routine's JSON: 8 hex digits of its SHA-1. */
    public static String hash(String json) {
        return local.maidbrain.routine.Calls.hash8(json); // 0.26.3: one definition, also for a Call's called_hash
    }

    // --- hints ----------------------------------------------------------------------------------------------------------

    /** Who is about to end her errand or routine, and how (her cancel_errand, her master's stop in the editor). */
    public static void endBy(EntityMaid maid, String who, String how) {
        END_BY.put(maid.getUUID(), new Hint(who, how, maid.level().getGameTime()));
    }

    @Nullable
    static Hint hint(EntityMaid maid, long now) {
        Hint h = END_BY.remove(maid.getUUID());
        return h != null && now - h.t() <= 5 ? h : null;
    }

    // --- from the errand engine ------------------------------------------------------------------------------------------

    /** Every tick of her errand with a step to do (also a Work as step): a plain errand's action opens; her walk is counted. */
    public static void tick(EntityMaid maid, Errand e, long now) {
        if (!on() || e == null || maid.level().isClientSide) return;
        Errand.Step s = e.step();
        if (s == null) return;
        try {
            boolean routine = Runner.isRoutine(e);
            UUID id = maid.getUUID();
            Act a = OPEN.get(id);
            if (!routine) {
                if (!ERRANDS.containsKey(e)) { // 0.26.6: a plain errand begins: its begin line first
                    totals(maid, e, now);
                    errandBegan(maid, e, now);
                } else totals(maid, e, now);
                if (a == null || a.errand != e || a.routine) {
                    if (a != null && !a.routine) close(maid, a, "cancelled", null, "game", "lost", now);
                    a = new Act(newId("s", now), errandId(e, now), false, null, null, 0, e, now, dim(maid), maid.blockPosition());
                    OPEN.put(id, a);
                }
            } else if (a == null || !a.routine) {
                return; // a routine between its actions
            }
            if (a.lastSeq != e.seq) {
                a.lastSeq = e.seq;
                a.steps.add(s);
                stepBegan(maid, a, s, now);
            }
            if (s.type() == Errand.Type.LEAD && e.leadPaused && a.walk != null && a.walk.lead && a.walk.actual == null) a.walk.waited++; // 0.26.6
            Vec3 p = maid.position();
            if (a.last != null) {
                double d = Math.sqrt(Math.pow(p.x - a.last.x, 2) + Math.pow(p.z - a.last.z, 2));
                if (d <= MAX_STRIDE) a.walked += d; // farther in a tick is a jump (a teleport, a portal), not walked
            }
            a.last = p;
            master(maid, a, now);
        } catch (RuntimeException ex) {
            warn(ex);
        }
    }

    static boolean walkType(Errand.Type t) {
        return t == Errand.Type.GO_TO || t == Errand.Type.GO_TO_MASTER || t == Errand.Type.RETURN;
    }

    /** 0.26.6: steps that get a walk on their line: the walking steps, and leading her master (Planner's want). */
    static boolean walks(Errand.Type t) {
        return walkType(t) || t == Errand.Type.LEAD;
    }

    private static void stepBegan(EntityMaid maid, Act a, Errand.Step s, long now) {
        if (a.place == null && s.pos() != null) a.place = placeName(maid, s.label());
        if (walks(s.type()) && a.walk == null) {
            a.walk = new Walk(now, a.paused, maid.blockPosition(), Errands.walkTarget(maid, s), placeAt(maid, maid.blockPosition(), 6));
            a.walk.lead = s.type() == Errand.Type.LEAD;
        }
        if ((s.type() == Errand.Type.WAIT) && a.asked < 0 && s.until() > now) a.asked = s.until() - now;
        if (s.type() == Errand.Type.WORK && a.work == null) a.work = new Work();
    }

    /** A step of her errand is done and the next begins: her walk ended if it was one; a plain errand's action closes unless the next step is part of it. */
    public static void advancing(EntityMaid maid, Errand e, long now) {
        if (!on()) return;
        try {
            Act a = OPEN.get(maid.getUUID());
            Errand.Step cur = e.step();
            if (a == null || cur == null) return;
            if (a.walk != null && a.walk.actual == null && walks(cur.type())) endWalk(a, now, 0);
            if (a.routine || a.errand != e) return;
            Errand.Step next = e.index + 1 < e.steps.size() ? e.steps.get(e.index + 1) : null;
            if (continues(cur, next)) return;
            OPEN.remove(maid.getUUID());
            close(maid, a, "done", null, null, null, now);
        } catch (RuntimeException ex) {
            warn(ex);
        }
    }

    /**
     * 0.24.3 (Planner's stage 1 of "What others do around her", the lead's decision): whether she has her master in sight
     * this tick, as her recent events judge "seen now" (her track of him, from her sight only), and how near he was at
     * each new sighting.
     */
    static void master(EntityMaid maid, Act a, long now) {
        UUID owner = maid.getOwnerUUID();
        if (owner == null) return;
        local.maidbrain.senses.Tracks.Track t = local.maidbrain.senses.Tracks.of(maid).get(owner);
        if (t == null || !t.seenWithin(now, local.maidbrain.senses.Events.SEEN_NOW)) return;
        a.masterSeen++;
        if (t.last != a.masterSighting && t.at != null) {
            a.masterSighting = t.last;
            a.masterNearest = Math.min(a.masterNearest, maid.position().distanceTo(t.at));
        }
    }

    /** Farther than this in one tick is not walking (a teleport, a portal). */
    static final double MAX_STRIDE = 4;

    /**
     * A plain errand's step left out before she did anything for it (the walk back skipped as she goes straight on to
     * the next errand, or with nowhere to go back to): no line, as there was no action. Left out partway, its walk ends
     * there with {@code left} (0.24.1), short by what was left (not known with no fixed target).
     */
    public static void skipped(EntityMaid maid, Errand e) {
        if (!on()) return;
        UUID id = maid.getUUID();
        Act a = OPEN.get(id);
        if (a == null || a.errand != e || a.routine) return;
        if (a.steps.size() == 1 && a.steps.getFirst() == e.step() && a.walked == 0) OPEN.remove(id);
        else if (a.walk != null && a.walk.actual == null) { // partway: it ends where she turned to the next, flagged (0.24.1)
            a.walk.left = true;
            endWalk(a, maid.level().getGameTime(), a.walk.to == null ? -1 // no fixed target: how far short isn't known
                    : (int) Math.round(Math.sqrt(maid.blockPosition().distSqr(a.walk.to))));
        }
    }

    /** Whether {@code next} belongs to the same action as {@code cur}: a walk and what it was for. */
    static boolean continues(Errand.Step cur, @Nullable Errand.Step next) {
        if (next == null) return false;
        Errand.Type c = cur.type(), n = next.type();
        if (c == Errand.Type.GO_TO && (n == Errand.Type.TAKE || n == Errand.Type.STORE || n == Errand.Type.LOOK))
            return Objects.equals(cur.pos(), next.pos()) && Objects.equals(cur.dim(), next.dim());
        return (c == Errand.Type.GO_TO_MASTER || c == Errand.Type.GIVE) && n == Errand.Type.GIVE;
    }

    private static void endWalk(Act a, long now, int shortBy) {
        Walk w = a.walk;
        if (w == null || w.actual != null) return;
        w.actual = Math.max(0, now - w.start - (a.paused - w.pausedAtStart));
        w.shortBy = shortBy;
    }

    /** One of her errand's steps failed (why): kept for the step line. */
    public static void failing(EntityMaid maid, Errands.Why why) {
        Act a = OPEN.get(maid.getUUID());
        if (a != null) a.why = why;
    }

    /** 0.17.2's "no way back": the action goes on where she is, so that failure is not its end. */
    public static void clearFailure(EntityMaid maid) {
        Act a = OPEN.get(maid.getUUID());
        if (a != null) a.why = null;
    }

    /**
     * Her errand ends: its action (if one is under way) and the errand get their lines; for a routine's errand, the run
     * does, unless it is only paused or already written.
     */
    public static void errandEnded(EntityMaid maid, Errand e, Errands.Outcome outcome, @Nullable Errands.Why why, boolean report,
                                   @Nullable String trace, long now) {
        if (!on()) return;
        try {
            Hint h = hint(maid, now);
            String out, who = null, how = null;
            switch (outcome) {
                case DONE -> out = "done";
                case FAILED -> out = "failed";
                default -> {
                    if (report) {
                        out = "stopped";
                        who = "master";
                        how = why == null ? null : why.key();
                    } else {
                        out = "cancelled";
                        if (trace != null && trace.contains("safety")) who = "safety";
                        else if (h != null) {
                            who = h.who();
                            how = h.how();
                        } else who = "her";
                    }
                }
            }
            Errands.Why w = why;
            if (w == null && outcome == Errands.Outcome.FAILED && !maid.isAlive()) w = new Errands.Why("died");
            if (Runner.isRoutine(e)) {
                Runner.Run r = Runner.run(maid, e);
                if (r != null && !r.logged && r.pausedAt == 0) runEnded(maid, r, out, w, null, who, how, now);
                return;
            }
            Act a = OPEN.get(maid.getUUID());
            if (a != null && a.errand == e) {
                OPEN.remove(maid.getUUID());
                close(maid, a, out, w != null ? w : a.why, who, how, now);
            }
            writeErrand(maid, e, out, w, who, how, now);
            ERRANDS.remove(e);
        } catch (RuntimeException ex) {
            warn(ex);
        }
    }

    // --- 0.26.6: the begin line (Planner's simulator: section 11 of its build design; the fields as answered) -----------

    /** Most containers on a place's {@code boxes}, nearest its spot first; most ids for one name in {@code names}. */
    static final int BEGIN_BOXES = 16, BEGIN_IDS = 32;

    /**
     * As a run begins, its calls filled in and before its first step: what she believes then about the places, items and
     * tasks the routine names, and about herself and the moment. One line, kind {@code begin}, {@code in} the run.
     */
    public static void runBegan(EntityMaid maid, Runner.Run r, long now) {
        if (!on() || maid.level().isClientSide) return;
        try {
            Program p = r.program();
            if (p == null) return;
            local.maidbrain.routine.Mentions.Named n = local.maidbrain.routine.Mentions.of(p);
            Map<String, String> tasks = new LinkedHashMap<>();
            for (String t : n.tasks()) {
                com.github.tartaricacid.touhoulittlemaid.api.task.IMaidTask k = local.maidbrain.routines.GameWorld.task(maid, t);
                tasks.put(t, k == null ? "" : k.getUid().toString());
            }
            begin(maid, runId(r), r.name, n.places(), n.items(), tasks, now);
        } catch (RuntimeException ex) {
            warn(ex);
        }
    }

    /** A plain errand begins: the same line, for the household places and the items its steps name. */
    static void errandBegan(EntityMaid maid, Errand e, long now) {
        try {
            Set<String> places = new java.util.LinkedHashSet<>(), items = new java.util.LinkedHashSet<>();
            Map<String, String> tasks = new LinkedHashMap<>();
            for (Errand.Step s : e.steps) {
                if (s.pos() != null) {
                    String pl = placeName(maid, s.label());
                    if (pl != null) places.add(pl);
                }
                for (Errand.Item it : s.items()) {
                    String w = it.query() == null || it.query().isBlank() ? it.id() : it.query();
                    if (w != null && !w.isBlank()) items.add(w);
                }
                if (s.type() == Errand.Type.WORK && !s.item().isEmpty()) tasks.put(s.item(), s.item());
            }
            begin(maid, errandId(e, now), e.kind, places, items, tasks, now);
        } catch (RuntimeException ex) {
            warn(ex);
        }
    }

    private static void begin(EntityMaid maid, String in, String what, Set<String> placeNames, Set<String> itemNames,
                              Map<String, String> tasks, long now) {
        JsonObject o = head(maid, newId("b", now), in, "begin", what, now);
        o.addProperty("mode", mode(maid)); // 0.26.9 (Planner's ask): home or follow, as her master set it
        o.addProperty("dim", dim(maid));
        o.add("at", pos(maid.blockPosition()));
        String here = placeAt(maid, maid.blockPosition(), 6);
        if (here != null) o.addProperty("place", here);
        o.add("bag", counts(bag(maid)));
        Map<String, Integer> h = hands(maid);
        if (!h.isEmpty()) o.add("hands", counts(h));
        int free = 0;
        IItemHandler b = maid.getAvailableBackpackInv();
        for (int i = 0; i < b.getSlots(); i++) if (b.getStackInSlot(i).isEmpty()) free++;
        o.addProperty("free", free);
        local.maidbrain.routine.Interp.Env env = local.maidbrain.routines.GameWorld.env(maid);
        o.addProperty("hp", Math.round(env.health() * 10) / 10.0);
        o.addProperty("food", (int) env.food());
        o.addProperty("favorability", (int) env.favorability());
        o.addProperty("master_near", env.masterNear());
        o.addProperty("hostiles", (int) env.hostilesInSight());
        o.addProperty("raining", env.raining());
        UUID master = maid.getOwnerUUID(); // 0.26.7 (Planner's want): where she believes her master is, from her own senses
        local.maidbrain.senses.Tracks.Track mt = master == null ? null : local.maidbrain.senses.Tracks.of(maid).get(master);
        if (mt != null && (mt.sightings > 0 || mt.heard > 0)) {
            JsonObject mj = new JsonObject();
            net.minecraft.world.phys.Vec3 at = mt.place();
            if (at != null) mj.add("at", pos(BlockPos.containing(at)));
            mj.addProperty("age", Math.max(0, now - mt.latest()));
            mj.addProperty("by", mt.byEar() ? "ear" : "sight");
            o.add("master", mj);
        }
        Work ctx = new Work();
        workContext(maid, ctx, null, now);
        if (ctx.weather != null) o.addProperty("weather", ctx.weather);
        if (ctx.season != null) o.addProperty("season", ctx.season);
        if (ctx.term != null) o.addProperty("term", ctx.term);
        UUID owner = maid.getOwnerUUID();
        MinecraftServer server = maid.getServer();
        JsonObject places = new JsonObject();
        for (String name : placeNames) {
            JsonObject pj = new JsonObject();
            Places.Place pl = owner == null || server == null ? null : Places.get(server).find(owner, name);
            pj.addProperty("exists", pl != null);
            if (pl != null) {
                pj.add("at", pos(pl.pos()));
                pj.addProperty("dim", pl.dim());
                List<ContainerMemory.Seen> mem = new ArrayList<>(ContainerMemory.at(maid, pl));
                pj.addProperty("known", mem.size());
                long oldest = Long.MAX_VALUE;
                for (ContainerMemory.Seen x : mem) oldest = Math.min(oldest, x.time());
                if (!mem.isEmpty()) pj.addProperty("looked_age", Math.max(0, now - oldest));
                Map<String, Integer> inMem = new LinkedHashMap<>();
                Map<String, Long> room = new LinkedHashMap<>();
                Set<String> named = new java.util.LinkedHashSet<>();
                for (String item : itemNames) {
                    Map<String, Integer> k = local.maidbrain.routines.GameWorld.kindsAt(maid, pl, item);
                    k.forEach((id, c) -> inMem.merge(id, c, Integer::sum));
                    named.addAll(k.keySet());
                    Map.Entry<String, Long> r = local.maidbrain.routines.GameWorld.roomAt(maid, pl, item);
                    if (r != null) {
                        room.put(r.getKey(), r.getValue());
                        named.add(r.getKey());
                    }
                }
                if (!itemNames.isEmpty()) {
                    pj.add("in", counts(inMem));
                    JsonObject rj = new JsonObject();
                    room.forEach(rj::addProperty);
                    pj.add("room", rj);
                }
                if (pl.dim().equals(dim(maid))) {
                    JsonObject c = crops(maid, pl.pos(), now);
                    if (c != null && c.has("total") && c.get("total").getAsInt() > 0) pj.add("crops", c);
                }
                if (!mem.isEmpty()) {
                    BlockPos spot = pl.pos();
                    mem.sort(java.util.Comparator.comparingDouble(x -> x.pos().distSqr(spot)));
                    JsonArray boxes = new JsonArray();
                    for (ContainerMemory.Seen x : mem.subList(0, Math.min(BEGIN_BOXES, mem.size()))) {
                        JsonObject bj = new JsonObject();
                        bj.add("at", pos(x.pos()));
                        bj.addProperty("age", Math.max(0, now - x.time()));
                        bj.addProperty("free", x.free());
                        if (!named.isEmpty()) {
                            Map<String, Integer> items = new LinkedHashMap<>();
                            for (ContainerMemory.Kind k : x.kinds()) if (named.contains(k.id()) && k.count() > 0) items.merge(k.id(), k.count(), Integer::sum);
                            bj.add("items", counts(items));
                        }
                        boxes.add(bj);
                    }
                    pj.add("boxes", boxes);
                    if (mem.size() > BEGIN_BOXES) pj.addProperty("boxes_more", mem.size() - BEGIN_BOXES);
                }
            }
            places.add(name, pj);
        }
        o.add("places", places);
        JsonObject names = new JsonObject(), more = new JsonObject();
        for (String item : itemNames) {
            List<String> ids = new ArrayList<>();
            if (local.maidbrain.world.ItemClass.is(item)) {
                var tag = local.maidbrain.world.ItemClass.tag(item);
                if (tag != null) BuiltInRegistries.ITEM.getTag(tag).ifPresent(set -> set.forEach(hd -> ids.add(BuiltInRegistries.ITEM.getKey(hd.value()).toString())));
            } else {
                net.minecraft.world.item.Item it = local.maidbrain.world.MaidItems.resolveAny(item);
                if (it != null) ids.add(BuiltInRegistries.ITEM.getKey(it).toString());
            }
            JsonArray a = new JsonArray();
            for (String id : ids.subList(0, Math.min(BEGIN_IDS, ids.size()))) a.add(id);
            names.add(item, a);
            if (ids.size() > BEGIN_IDS) more.addProperty(item, ids.size() - BEGIN_IDS);
        }
        o.add("names", names);
        if (!more.isEmpty()) o.add("names_more", more);
        if (!tasks.isEmpty()) {
            JsonObject tj = new JsonObject();
            tasks.forEach(tj::addProperty);
            o.add("tasks", tj);
        }
        write(maid, o, null, now);
    }

    // --- from the routine engine ---------------------------------------------------------------------------------------

    /** Every tick of a run: when it began; a pause behind it ends. */
    public static void runTick(EntityMaid maid, Runner.Run r, long now) {
        if (!on()) return;
        if (r.began == 0) {
            r.began = now;
            Totals t = new Totals(now, bag(maid), hp(maid), maid.blockPosition(), dim(maid));
            t.hands = hands(maid);
            RUNS.put(runId(r), t);
        }
        if (r.pausedAt != 0) {
            r.pausedTicks += Math.max(0, now - r.pausedAt);
            r.pausedAt = 0;
        }
    }

    /** A routine's action begins (its errand steps are set), or picks up after a pause. */
    public static void actionStarted(EntityMaid maid, Errand e, Runner.Run r, Program.Step act, long now) {
        if (!on()) return;
        try {
            UUID id = maid.getUUID();
            String run = runId(r);
            Act p = PAUSED.remove(id);
            if (p != null && run.equals(p.runId) && Objects.equals(p.block, r.st.actionBlock) && p.index == r.st.actionIndex) {
                p.paused += Math.max(0, now - p.pausedAt);
                p.pausedAt = 0;
                p.lastSeq = Integer.MIN_VALUE;
                p.last = null;
                OPEN.put(id, p);
                return;
            }
            if (p != null) close(maid, p, "cancelled", null, "game", "not picked up", now);
            Act old = OPEN.remove(id);
            if (old != null) close(maid, old, "cancelled", null, "game", "lost", now);
            Act a = new Act(newId("s", now), run, true, run, r.st.actionBlock, r.st.actionIndex, e, now, dim(maid), maid.blockPosition());
            a.op = act.kind;
            a.what = Render.step(act);
            a.line = Runner.lineOf(r, act);
            a.until = act.params.containsKey("until") && act.kind.equals("work_as"); // 0.26.0
            routineOf(a, r, act);
            OPEN.put(id, a);
        } catch (RuntimeException ex) {
            warn(ex);
        }
    }

    /**
     * A routine's action couldn't start (its place gone, she carries none of it, ...): a step line of its own. 0.26.0: its
     * key is the reason's (Planner's spec, section 2: place_gone, carries_none, work_task_gone, ...), its sentence the
     * argument; held until the run knows whether it was taken ({@link #settle}).
     */
    public static void actionCouldNotStart(EntityMaid maid, Runner.Run r, Program.Step act, @Nullable String key, String why, long now) {
        if (!on()) return;
        try {
            Act a = new Act(newId("s", now), runId(r), true, runId(r), r.st.actionBlock, r.st.actionIndex, null, now, dim(maid), maid.blockPosition());
            a.op = act.kind;
            a.what = Render.step(act);
            a.line = Runner.lineOf(r, act);
            a.until = act.params.containsKey("until") && act.kind.equals("work_as");
            routineOf(a, r, act);
            close(maid, a, "failed", new Errands.Why(key == null ? "start" : key, why), null, null, now);
        } catch (RuntimeException ex) {
            warn(ex);
        }
    }

    /**
     * 0.26.0: a Work as whose until held as it began: done without working (Planner's spec, section 8: {@code passed},
     * with {@code until} and {@code ended}).
     */
    public static void actionPassed(EntityMaid maid, Runner.Run r, Program.Step act, long now) {
        if (!on()) return;
        try {
            Act a = new Act(newId("s", now), runId(r), true, runId(r), r.st.actionBlock, r.st.actionIndex, null, now, dim(maid), maid.blockPosition());
            a.op = act.kind;
            a.what = Render.step(act);
            a.line = Runner.lineOf(r, act);
            a.until = true;
            a.place = placeAt(maid, maid.blockPosition(), 6);
            routineOf(a, r, act);
            a.work = new Work();
            a.work.task = act.params.get("task") instanceof Program.Const c && c.value instanceof String t ? t : "";
            a.work.ended = "until";
            a.work.passed = true;
            workContext(maid, a.work, maid.blockPosition(), now); // 0.26.1 (Planner's ask): what she remembered as it held
            close(maid, a, "done", null, null, null, now);
        } catch (RuntimeException ex) {
            warn(ex);
        }
    }

    /** 0.26.0: her Work as's until held: the step ends now, done (for its line's {@code ended}). */
    public static void untilMet(EntityMaid maid) {
        Act a = OPEN.get(maid.getUUID());
        if (a != null && a.work != null) a.work.ended = "until";
    }

    /** Her Work as's until held and she checked before deciding: 0.26.7 with {@code glances} glances at once (its line's {@code until_looks}, {@code until_glanced}). */
    public static void untilLook(EntityMaid maid, int glances) {
        Act a = OPEN.get(maid.getUUID());
        if (a == null || a.work == null) return;
        a.work.untilLooks++;
        a.work.untilGlanced += glances;
    }

    /** 0.26.7: TLM's farm search was brought forward for her (FarmNudge): counted on her Work as step's line. */
    public static void nudged(EntityMaid maid, int saved) {
        if (!on() || maid.level().isClientSide) return;
        Act a = OPEN.get(maid.getUUID());
        if (a == null || a.work == null) return;
        a.work.nudges++;
        a.work.nudgeSaved += saved;
    }

    @Nullable
    private static volatile Boolean cutsCounted;

    /** 0.26.6: whether her cuts are counted (the hook into TLM's farm behaviour is in place); checked once. */
    public static boolean cutsCounted() {
        Boolean c = cutsCounted;
        if (c == null) {
            boolean on = false;
            try {
                for (java.lang.reflect.Method m : com.github.tartaricacid.touhoulittlemaid.entity.ai.brain.task.MaidFarmPlantTask.class.getDeclaredMethods()) {
                    if (m.getName().contains("maidbrain$countCut")) on = true;
                }
            } catch (RuntimeException | LinkageError e) {
                on = false;
            }
            if (!on) local.maidbrain.MaidBrain.LOG.warn("Maid Brain: her cuts aren't counted (the hook into TLM's farm behaviour wasn't applied)");
            cutsCounted = c = on;
        }
        return c;
    }

    /**
     * 0.26.6 (Planner's ask): she cut a crop, at TLM's own harvest call (every farm task's, add-ons' too): counted on her
     * Work as step's line, by the crop's block id. Outside a Work as step nothing is counted.
     */
    public static void cut(EntityMaid maid, net.minecraft.world.level.block.state.BlockState state) {
        if (!on() || maid.level().isClientSide) return;
        Act a = OPEN.get(maid.getUUID());
        if (a == null || a.work == null) return;
        a.work.cuts++;
        a.work.cutsBy.merge(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString(), 1, Integer::sum);
    }

    /**
     * 0.26.0: the run went on past a failed step: write its line, with {@code caught} (by "try", or the kind of the piece
     * that read last_step_worked or last_step_why) when the failure was taken; null: it wasn't (the run fails, or its line
     * just goes out).
     */
    /** 0.26.1: the why of a routine's failed step whose line waits to be settled (its run is about to fail), or null. */
    @Nullable
    public static JsonObject pendingWhy(EntityMaid maid) {
        Pending p = PENDING.get(maid.getUUID());
        return p == null || !p.line().has("why") || !p.line().get("why").isJsonObject() ? null : p.line().getAsJsonObject("why").deepCopy();
    }

    public static void settle(EntityMaid maid, @Nullable String caught) {
        Pending p = PENDING.remove(maid.getUUID());
        if (p == null) return;
        try {
            if (caught != null) p.line().addProperty("caught", caught);
            MinecraftServer server = maid.getServer();
            if (server == null) return;
            TrackRecord.written(maid, p.line(), p.now());
            OutcomeFiles.write(server, maid.getUUID(), p.line(), p.def(), p.now(), days());
        } catch (RuntimeException ex) {
            warn(ex);
        }
    }

    /**
     * A routine's action had nothing to do (0.21.1: nothing left of it after a pause): if it was the one paused, it is
     * done now; one that never began writes nothing.
     */
    public static void actionSkipped(EntityMaid maid, Runner.Run r, long now) {
        if (!on()) return;
        UUID id = maid.getUUID();
        Act p = PAUSED.get(id);
        if (p != null && runId(r).equals(p.runId) && Objects.equals(p.block, r.st.actionBlock) && p.index == r.st.actionIndex) {
            PAUSED.remove(id);
            // 0.24.2 (Planner): a Store with nothing left of it put all of it away before the pause; its finish never ran
            if ("store".equals(p.op) && p.containers && p.fit == null) p.fit = true;
            p.paused += Math.max(0, now - p.pausedAt);
            close(maid, p, "done", null, null, null, now);
        }
    }

    /** A routine's action ended, done or failed (a Wait until whose condition came true is done). */
    public static void actionEnded(EntityMaid maid, Runner.Run r, boolean worked, @Nullable String why, long now) {
        if (!on()) return;
        try {
            Act a = OPEN.get(maid.getUUID());
            if (a == null || !a.routine || !runId(r).equals(a.runId)) return;
            OPEN.remove(maid.getUUID());
            if (worked) close(maid, a, "done", null, null, null, now);
            else close(maid, a, "failed", a.why != null ? a.why : new Errands.Why("step", why == null ? "" : why), null, null, now);
        } catch (RuntimeException ex) {
            warn(ex);
        }
    }

    /** A Wait until ran out of time. */
    public static void actionTimedOut(EntityMaid maid, Runner.Run r, long now) {
        if (!on()) return;
        Act a = OPEN.get(maid.getUUID());
        if (a == null || !a.routine || !runId(r).equals(a.runId)) return;
        OPEN.remove(maid.getUUID());
        close(maid, a, "failed", new Errands.Why("timeout"), null, null, now);
    }

    /** Her routine task pauses (an errand comes in, her shift ends, she gets to safety, she paused it): its action waits for it. */
    public static void paused(EntityMaid maid, Runner.Run r, long now) {
        if (!on()) return;
        settle(maid, null); // 0.26.0: whether the piece after it takes it is decided after the pause; its line goes out now
        r.pausedAt = now;
        Act a = OPEN.get(maid.getUUID());
        if (a != null && a.routine && runId(r).equals(a.runId)) {
            OPEN.remove(maid.getUUID());
            a.pausedAt = now;
            PAUSED.put(maid.getUUID(), a);
        }
    }

    /** A run ended (done, failed, stopped, cancelled): its line, once; an action of it under way or paused ends with it. */
    public static void runEnded(EntityMaid maid, Runner.Run r, String out, @Nullable Errands.Why why, @Nullable String whyText,
                                @Nullable String who, @Nullable String how, long now) {
        runEnded(maid, r, out, why, whyText, null, null, who, how, now);
    }

    /**
     * A run ended. 0.26.1 (Planner's ask): a failed run's {@code why} says what failed: {@code stepWhy}, the why of the
     * step whose failure ended it, as its own line has it; else {@code whyKey} ({@code bad_value}, {@code limit}, or the
     * failed step's key) with {@code whyText}; without either the key stays {@code routine}, with {@code whyText}.
     */
    public static void runEnded(EntityMaid maid, Runner.Run r, String out, @Nullable Errands.Why why, @Nullable String whyText,
                                @Nullable String whyKey, @Nullable JsonObject stepWhy, @Nullable String who, @Nullable String how, long now) {
        if (!on() || r.logged) return;
        r.logged = true;
        settle(maid, null); // 0.26.0: a failed step's line before its run's
        if (r.began == 0) return; // it never began: nothing ran
        try {
            UUID id = maid.getUUID();
            String run = runId(r);
            String stepOut = out.equals("done") ? "cancelled" : out;
            Act a = OPEN.get(id);
            if (a != null && a.routine && run.equals(a.runId)) {
                OPEN.remove(id);
                close(maid, a, stepOut, out.equals("failed") ? (a.why != null ? a.why : why) : why, who, how, now);
            }
            Act p = PAUSED.get(id);
            if (p != null && run.equals(p.runId)) {
                PAUSED.remove(id);
                close(maid, p, stepOut, why, who, how, now);
            }
            Totals tt = RUNS.remove(run);
            JsonObject o = head(maid, run, null, "run", r.name + " (" + hash(r.json) + ")", now);
            o.addProperty("routine", r.name);
            o.addProperty("hash", hash(r.json));
            String sh = stepsHash(r.expanded != null ? r.expanded : r.json); // 0.26.3: what ran, with its calls filled in
            if (sh != null) o.addProperty("steps_hash", sh); // 0.26.0: the same while only its notes or its layout change
            o.addProperty("as", r.task ? "task" : "once");
            o.addProperty("mode", mode(maid)); // 0.26.9: at the run's end (the begin line has it at its start)
            tail(o, out, why != null ? why : whyText == null ? null : new Errands.Why(whyKey == null || whyKey.isEmpty() ? "routine" : whyKey, whyText), who, how);
            if (why == null && stepWhy != null && out.equals("failed")) o.add("why", stepWhy.deepCopy()); // 0.26.1
            o.addProperty("ticks", Math.max(0, now - r.began));
            o.addProperty("paused", r.pausedTicks + (r.pausedAt != 0 ? Math.max(0, now - r.pausedAt) : 0));
            o.addProperty("actions", r.st.actions);
            if (!out.equals("done") && r.action() != null) o.addProperty("ended", Runner.lineOf(r, r.action()));
            if (tt != null && tt.bag != null) o.add("bag", counts(tt.bag));
            if (tt != null && tt.hands != null && !tt.hands.isEmpty()) o.add("hands", counts(tt.hands)); // 0.26.0
            if (tt != null) {
                JsonArray hp = new JsonArray();
                hp.add(tt.hp);
                hp.add(hp(maid));
                o.add("hp", hp);
                items(o, tt.taken, tt.stored, tt.given);
            }
            write(maid, o, def(r.name, r.json, r.expanded), now);
        } catch (RuntimeException ex) {
            warn(ex);
        }
    }

    // --- containers, hand-overs, items ------------------------------------------------------------------------------------

    /** A container step begins: the containers at the place, and what her memory said of them before. */
    public static void containersStart(EntityMaid maid, Errand.Step s, List<BlockPos> all, List<Want> wants, long now) {
        Act a = act(maid);
        if (a == null) return;
        try {
            if (a.containers) { // 0.24.2 (Planner): a visit started over (picked up after a pause, or a reload): the first start stands
                a.known = Math.max(a.known, all.size());
                return;
            }
            a.containers = true;
            a.known = all.size();
            List<ContainerMemory.Seen> mem = memoryAt(maid, s);
            if (!mem.isEmpty()) {
                Map<String, Integer> b = new HashMap<>();
                long oldest = Long.MAX_VALUE;
                int free = 0;
                for (ContainerMemory.Seen x : mem) {
                    for (ContainerMemory.Kind k : x.kinds()) b.merge(k.id(), k.count(), Integer::sum);
                    oldest = Math.min(oldest, x.time());
                    free += x.free();
                }
                a.believed = b;
                a.believedAge = Math.max(0, now - oldest);
                a.freeBelieved = free;
            }
            for (Want w : wants) a.kinds.add(new Kind(w.query(), w.id(), w.asked()));
        } catch (RuntimeException ex) {
            warn(ex);
        }
    }

    /** She opened a container (before taking or putting away): what it held, set against her memory of it. */
    public static void containerOpened(EntityMaid maid, Errand.Step s, BlockPos c, IItemHandler h, long now) {
        Act a = act(maid);
        if (a == null || !a.opened.add(c.immutable())) return;
        try {
            Map<String, Integer> held = new LinkedHashMap<>();
            for (int i = 0; i < h.getSlots(); i++) {
                ItemStack st = h.getStackInSlot(i);
                if (!st.isEmpty()) held.merge(BuiltInRegistries.ITEM.getKey(st.getItem()).toString(), st.getCount(), Integer::sum);
            }
            held.forEach((k, v) -> a.found.merge(k, v, Integer::sum));
            a.free += Containers.free(h);
            JsonObject b = new JsonObject();
            b.add("at", pos(c));
            ContainerMemory.Seen old = null;
            for (ContainerMemory.Seen x : ContainerMemory.all(maid)) if (x.is(s.dim(), c)) old = x; // 0.26.7: by either half
            if (old != null) {
                Map<String, Integer> believed = new LinkedHashMap<>();
                for (ContainerMemory.Kind k : old.kinds()) believed.merge(k.id(), k.count(), Integer::sum);
                b.addProperty("age", Math.max(0, now - old.time()));
                b.addProperty("kinds", believed.size());
                int same = 0;
                for (Map.Entry<String, Integer> en : believed.entrySet()) if (Objects.equals(held.get(en.getKey()), en.getValue())) same++;
                b.addProperty("same", same);
                JsonArray diff = new JsonArray();
                int more = 0;
                Set<String> ids = new java.util.LinkedHashSet<>(believed.keySet());
                ids.addAll(held.keySet());
                for (String k : ids) {
                    int was = believed.getOrDefault(k, 0), is = held.getOrDefault(k, 0);
                    if (was == is) continue;
                    if (diff.size() >= 8) {
                        more++;
                        continue;
                    }
                    JsonObject d = new JsonObject();
                    d.addProperty("item", k);
                    d.addProperty("believed", was);
                    d.addProperty("found", is);
                    diff.add(d);
                }
                if (!diff.isEmpty()) b.add("diff", diff);
                if (more > 0) b.addProperty("more", more);
            }
            a.boxes.add(b);
        } catch (RuntimeException ex) {
            warn(ex);
        }
    }

    /** A container step ends: the kinds as she resolved them (a loose name), and for putting away whether all of it went in. */
    public static void containersEnd(EntityMaid maid, List<Want> resolved, @Nullable Boolean fit) {
        Act a = act(maid);
        if (a == null) return;
        for (int i = 0; i < Math.min(resolved.size(), a.kinds.size()); i++) {
            if (a.kinds.get(i).id.isEmpty()) a.kinds.get(i).id = resolved.get(i).id();
        }
        if (fit != null) a.fit = fit;
    }

    /** A hand-over step: what was asked and how many she handed over. */
    public static void gave(EntityMaid maid, String id, int asked, int moved) {
        Act a = act(maid);
        if (a == null) return;
        Kind k = new Kind("", id, asked);
        k.moved = moved;
        a.kinds.add(k);
        if (moved > 0) a.given.merge(id, moved, Integer::sum);
    }

    /** 0.26.2: a hand-over of an item class's kind: one entry for the class (asked: the class's count), what moved by id. */
    public static void gave(EntityMaid maid, String cls, int clsAsked, String id, int moved) {
        Act a = act(maid);
        if (a == null) return;
        if (a.kinds.stream().noneMatch(k -> k.query.equals(cls))) a.kinds.add(new Kind(cls, "", clsAsked));
        if (moved > 0) a.given.merge(id, moved, Integer::sum);
    }

    /** Items she took, put away or handed over in this action (by id). */
    public static void moved(EntityMaid maid, String what, String id, int n) {
        Act a = act(maid);
        if (a == null || n <= 0 || id.isEmpty()) return;
        (what.equals("taken") ? a.taken : what.equals("stored") ? a.stored : a.given).merge(id, n, Integer::sum);
    }

    // --- Work as ------------------------------------------------------------------------------------------------------

    /**
     * 0.26.2 (Planner's ask, calls-and-classes spec, section 5): a kind asked for as an item class: {@code item} the class,
     * {@code asked}, and over its kinds {@code believed}, {@code found} (a Take) and {@code moved} as totals; {@code got},
     * the real items moved and how many of each.
     */
    static JsonObject classKind(Act a, Kind k) {
        JsonObject kj = new JsonObject();
        kj.addProperty("item", k.query);
        kj.addProperty("asked", k.asked);
        if (a.op.equals("take")) {
            if (a.believed != null) {
                int b = 0;
                for (Map.Entry<String, Integer> en : a.believed.entrySet()) if (local.maidbrain.world.ItemClass.holds(k.query, en.getKey())) b += en.getValue();
                kj.addProperty("believed", b);
                kj.addProperty("age", a.believedAge);
            }
            int f = 0;
            for (Map.Entry<String, Integer> en : a.found.entrySet()) if (local.maidbrain.world.ItemClass.holds(k.query, en.getKey())) f += en.getValue();
            kj.addProperty("found", f);
        }
        Map<String, Integer> movedBy = a.op.equals("take") ? a.taken : a.op.equals("store") ? a.stored : a.given;
        JsonObject got = new JsonObject();
        int moved = 0;
        for (Map.Entry<String, Integer> en : new java.util.TreeMap<>(movedBy).entrySet()) {
            if (!local.maidbrain.world.ItemClass.holds(k.query, en.getKey()) || en.getValue() <= 0) continue;
            got.addProperty(en.getKey(), en.getValue());
            moved += en.getValue();
        }
        kj.addProperty("moved", moved);
        kj.add("got", got);
        return kj;
    }

    /** A Work as line's context as it begins: the crops she remembers within reach of where she works, the season, the weather. */
    private static void workContext(EntityMaid maid, Work w, @Nullable BlockPos at, long now) {
        if (at != null) w.crops = crops(maid, at, now);
        String season = local.maidbrain.context.PackContext.seasonName(maid);
        w.season = season == null || season.equals("none") ? null : season.toLowerCase(java.util.Locale.ROOT);
        w.term = local.maidbrain.context.PackContext.solarTerm(maid);
        w.weather = local.maidbrain.senses.Weather.here(maid).kind();
    }

    /** Her task is switched for a Work as step: what she has, the crops there, the season and the weather. */
    public static void workBegan(EntityMaid maid, Errand.Step s, long now) {
        Act a = act(maid);
        if (a == null) return;
        try {
            Work w = a.work == null ? a.work = new Work() : a.work;
            if (a.place == null) a.place = placeAt(maid, maid.blockPosition(), 6); // 0.24.2 (Planner): the household place she works at
            w.task = s.item();
            if (w.asked < 0) w.asked = Math.max(0, s.until() - now);
            if (w.bagStart == null) {
                w.bagStart = bagAndHands(maid); // 0.26.0: her hands too (Planner's find: with her bag full, what she picks up goes there)
                workContext(maid, w, s.pos(), now);
            }
        } catch (RuntimeException ex) {
            warn(ex);
        }
    }

    /** A tick of Work as with her task switched on. */
    public static void workTick(EntityMaid maid) {
        Act a = act(maid);
        if (a == null || a.work == null) return;
        a.work.worked++;
        if (a.work.worked % GAIN_EVERY == 0) gainSample(maid, a.work);
    }

    /** 0.24.6: how often (worked ticks) a Work as looks at her bag for when its gain came. */
    static final int GAIN_EVERY = 20;

    /**
     * 0.24.6 (Planner's want): when in a Work as her bag grew, for her planner to learn how long the work needs (in the
     * user's recording all 19 crops came in the first 193 ticks of a 2,000-tick step, and the line said only `worked`).
     * Any item more than at the last look counts; what her master or Wireless IO moved counts too (`bag_left` says so).
     */
    static void gainSample(EntityMaid maid, Work w) {
        if (w.bagStart == null) return;
        try {
            Map<String, Integer> now = bagAndHands(maid), before = w.bagSeen == null ? w.bagStart : w.bagSeen;
            for (Map.Entry<String, Integer> en : now.entrySet()) {
                if (en.getValue() > before.getOrDefault(en.getKey(), 0)) {
                    if (w.gainFirst < 0) w.gainFirst = w.worked;
                    w.gainLast = w.worked;
                    break;
                }
            }
            w.bagSeen = now;
        } catch (RuntimeException ex) {
            warn(ex);
        }
    }

    /** Her task is put back after Work as (its end, or cut off): what she gained, the crops there now. */
    public static void workEnded(EntityMaid maid, Errand.Step s, long now) {
        Act a = act(maid);
        if (a == null || a.work == null || a.work.bagStart == null) return;
        try {
            if (a.work.worked % GAIN_EVERY != 0) gainSample(maid, a.work); // the last few ticks too
            Map<String, Integer> end = bagAndHands(maid), gain = new LinkedHashMap<>();
            Set<String> ids = new java.util.LinkedHashSet<>(a.work.bagStart.keySet());
            ids.addAll(end.keySet());
            for (String k : ids) {
                int d = end.getOrDefault(k, 0) - a.work.bagStart.getOrDefault(k, 0);
                if (d != 0) gain.put(k, d);
            }
            a.work.gain = gain;
            if (a.paused > 0) a.work.bagLeft = true; // paused in between: what she did meanwhile is in it too
            if (s.pos() != null) a.work.cropsEnd = crops(maid, s.pos(), now);
            if (a.work.ended == null) a.work.ended = "hours";
        } catch (RuntimeException ex) {
            warn(ex);
        }
    }

    /** Something else moved items in or out of her bag (her master in her inventory, TLM's Wireless IO). */
    static void bagTouched(@Nullable EntityMaid maid) {
        if (maid == null || maid.level().isClientSide) return;
        Act a = OPEN.get(maid.getUUID());
        if (a != null && a.work != null && WorkAs.working(maid)) a.work.bagLeft = true;
    }

    // --- her pathfinder --------------------------------------------------------------------------------------------------

    /**
     * A plan of her pathfinder for her errand's walk, searched from where she was at {@code startedAt}: counted; the
     * first that reaches the target sets the walk's expected ticks (else the first plan's, as a lower bound).
     */
    public static void planned(EntityMaid maid, Planner.Plan plan, long startedAt) {
        if (!on()) return;
        Act a = OPEN.get(maid.getUUID());
        if (a == null) return;
        a.plans++;
        if (plan.steps().size() > 1) {
            Planner.Step s0 = plan.steps().getFirst(), s1 = plan.steps().getLast();
            a.longest = Math.max(a.longest, (int) Math.round(Math.sqrt(Math.pow(s0.x() - s1.x(), 2) + Math.pow(s0.z() - s1.z(), 2))));
        }
        Walk w = a.walk;
        if (w == null || w.actual != null || w.reached) return;
        long at = Math.max(0, startedAt - w.start), e = at + Math.round(plan.cost());
        if (plan.reached()) {
            w.expected = e;
            w.plannedAt = at;
            w.partial = false;
            w.reached = true;
        } else if (w.expected == null) {
            w.expected = e;
            w.plannedAt = at;
            w.partial = true;
        }
    }

    /** 0.24.4: the id of her action under way (a path counted for it isn't counted again), or null. */
    @Nullable
    public static String actId(EntityMaid maid) {
        if (!on()) return null;
        Act a = OPEN.get(maid.getUUID());
        return a == null ? null : a.id;
    }

    /** 0.24.4: a path asked of her navigation during her action, and what came of it ("planned", "cached, scope tasks"). */
    public static void asked(EntityMaid maid, String how) {
        if (!on()) return;
        Act a = OPEN.get(maid.getUUID());
        if (a != null && a.asks.size() < 12) a.asks.merge(how, 1, Integer::sum);
    }

    /** 0.24.3: her errand's walk planned by TLM's pathfinder instead of hers. */
    public static void plannedByTlm(EntityMaid maid) {
        if (!on()) return;
        Act a = OPEN.get(maid.getUUID());
        if (a != null) a.tlm++;
    }

    public static void circling(EntityMaid maid) {
        Act a = OPEN.get(maid.getUUID());
        if (a != null) a.circling++;
    }

    /** 0.26.8: she was set back on her way (back within 1.5 blocks of where she was 30 or more ticks before, after having been 2 or more blocks nearer her goal). */
    public static void setBack(EntityMaid maid) {
        Act a = OPEN.get(maid.getUUID());
        if (a != null) a.setBack++;
    }

    // --- the lines -------------------------------------------------------------------------------------------------------

    /** Her action under way, for the hooks inside a step. */
    @Nullable
    static Act act(EntityMaid maid) {
        return on() ? OPEN.get(maid.getUUID()) : null;
    }

    static Totals totals(EntityMaid maid, Errand e, long now) {
        return ERRANDS.computeIfAbsent(e, k -> new Totals(e.started, bag(maid), hp(maid), maid.blockPosition(), dim(maid)));
    }

    private static void close(EntityMaid maid, Act a, String out, @Nullable Errands.Why why, @Nullable String who, @Nullable String how, long now) {
        try {
            if (!a.routine) {
                a.op = op(a.steps);
                a.what = what(a.steps, a.op);
            }
            // 0.24.4: a routine's look-around, stay or Wait until names no place: the household place where she was (Skadi's
            // "Lookout" routine looked around at Lookout Point with no place on the line)
            if (a.place == null && (a.op.equals("look_around") || a.op.equals("stay") || a.op.equals("wait_until"))) a.place = placeAt(maid, a.at, 6);
            if (a.walk != null && a.plans == 0 && a.tlm == 0 && a.walked > 4) // 0.24.4: the walk home in play that showed no plan
                MaidBrain.LOG.info("Maid Brain: {}'s step \"{}\" walked {} blocks with no plan of her pathfinder counted; paths asked: {}",
                        maid.getName().getString(), a.what.isEmpty() ? op(a.steps) : a.what, Math.round(a.walked), a.asks.isEmpty() ? "none" : a.asks);
            if (a.walk != null && a.walk.actual == null) {
                int shortBy = 0;
                Errand e = a.errand != null ? a.errand : Errands.get(maid);
                if (!out.equals("done")) {
                    double best = e == null ? Double.MAX_VALUE : e.bestDistance();
                    if (best == Double.MAX_VALUE && a.walk.to != null) best = Math.sqrt(maid.blockPosition().distSqr(a.walk.to));
                    shortBy = best == Double.MAX_VALUE ? -1 : (int) Math.round(best);
                }
                endWalk(a, now, shortBy);
            }
            JsonObject o = head(maid, a.id, a.in, "step", a.what, now);
            o.addProperty("op", a.op);
            if (a.line != null && a.line > 0) o.addProperty("line", a.line);
            if (a.call != null) o.add("call", a.call); // 0.26.3 (Planner's ask): the called routine it comes from, its hash, its line there
            if (a.place != null) o.addProperty("place", a.place);
            o.addProperty("dim", a.dim);
            o.add("at", pos(a.at));
            tail(o, out, why, who, how);
            long ticks = Math.max(0, now - a.began);
            o.addProperty("ticks", ticks);
            o.addProperty("paused", a.paused);
            JsonObject path = new JsonObject();
            path.addProperty("plans", a.plans);
            path.addProperty("longest", a.longest);
            path.addProperty("walked", (int) Math.round(a.walked));
            path.addProperty("circling", a.circling);
            if (a.setBack > 0) path.addProperty("set_back", a.setBack); // 0.26.8
            if (a.tlm > 0) path.addProperty("tlm", a.tlm);
            o.add("path", path);
            if (a.walk != null) {
                Walk w = a.walk;
                JsonObject wj = new JsonObject();
                if (w.dist >= 0) wj.addProperty("dist", w.dist);
                if (w.expected != null) wj.addProperty("expected", w.expected);
                if (w.expected != null) wj.addProperty("partial", w.partial);
                if (w.expected != null && w.plannedAt != null) wj.addProperty("planned_at", w.plannedAt);
                wj.addProperty("actual", w.actual == null ? 0 : w.actual);
                if (w.shortBy >= 0) wj.addProperty("short", w.shortBy);
                if (w.fromPlace != null) wj.addProperty("from", w.fromPlace);
                wj.add("from_at", pos(w.from));
                if (w.to != null) wj.add("to_at", pos(w.to));
                if (w.left) wj.addProperty("left", true);
                if (w.lead) wj.addProperty("waited", w.waited); // 0.26.6
                o.add("walk", wj);
            }
            // 0.25.2 (Planner's note): counted on every tick from her first to her last, both ends in, so it could come out a
            // tick or two over the step's own ticks; capped at them.
            long seen = Math.min(a.masterSeen, ticks);
            if (seen > 0) {
                JsonObject m = new JsonObject();
                m.addProperty("seen", seen);
                if (a.masterNearest < Double.MAX_VALUE) m.addProperty("nearest", (int) Math.round(a.masterNearest));
                o.add("master", m);
            }
            if (a.asked >= 0 && a.work == null) o.addProperty("asked", a.asked);
            if (!a.kinds.isEmpty()) {
                JsonArray ks = new JsonArray();
                for (Kind k : a.kinds) {
                    if (local.maidbrain.world.ItemClass.is(k.query) && k.id.isEmpty()) { // 0.26.2: a class: totals over its kinds, and what she got
                        ks.add(classKind(a, k));
                        continue;
                    }
                    JsonObject kj = new JsonObject();
                    kj.addProperty("item", k.id);
                    if (k.id.isEmpty() && !k.query.isEmpty()) kj.addProperty("query", k.query);
                    kj.addProperty("asked", k.asked);
                    if (a.op.equals("take") && !k.id.isEmpty()) {
                        if (a.believed != null) {
                            kj.addProperty("believed", a.believed.getOrDefault(k.id, 0));
                            kj.addProperty("age", a.believedAge);
                        }
                        kj.addProperty("found", a.found.getOrDefault(k.id, 0));
                    }
                    int moved = k.moved >= 0 ? k.moved : (a.op.equals("take") ? a.taken : a.op.equals("store") ? a.stored : a.given).getOrDefault(k.id, 0);
                    kj.addProperty("moved", moved);
                    ks.add(kj);
                }
                o.add("kinds", ks);
            }
            if (a.containers) {
                o.addProperty("opened", a.opened.size());
                o.addProperty("known", Math.max(0, a.known));
                if (a.op.equals("store")) {
                    o.addProperty("free", a.free);
                    if (a.freeBelieved != null) o.addProperty("free_believed", a.freeBelieved);
                    if (a.fit != null) o.addProperty("fit", a.fit);
                }
                JsonArray bx = new JsonArray();
                a.boxes.forEach(bx::add);
                o.add("boxes", bx);
            }
            items(o, a.taken, a.stored, a.given);
            if (a.work != null) {
                Work w = a.work;
                if (!w.task.isEmpty()) o.addProperty("task", w.task);
                o.addProperty("asked", Math.max(0, w.asked));
                o.addProperty("worked", w.worked);
                if (w.gain != null) o.add("gain", counts(w.gain));
                if (w.gainFirst >= 0) { // 0.24.6
                    JsonObject g = new JsonObject();
                    g.addProperty("first", w.gainFirst);
                    g.addProperty("last", w.gainLast);
                    o.add("gain_at", g);
                }
                o.addProperty("bag_left", w.bagLeft);
                if (w.crops != null) o.add("crops", w.crops);
                if (w.cropsEnd != null) o.add("crops_end", w.cropsEnd);
                if (w.season != null) o.addProperty("season", w.season);
                if (w.term != null) o.addProperty("term", w.term);
                if (w.weather != null) o.addProperty("weather", w.weather);
                if (cutsCounted()) { // 0.26.6 (Planner's ask); left out if the hook isn't in place, so 0 always means none
                    o.addProperty("cuts", w.cuts);
                    if (!w.cutsBy.isEmpty()) o.add("cuts_by", counts(w.cutsBy));
                }
                if (w.nudges > 0) { // 0.26.7
                    o.addProperty("nudged", w.nudges);
                    o.addProperty("nudge_saved", w.nudgeSaved);
                }
                if (w.untilLooks > 0) { // 0.26.6; 0.26.7: checked at once, with until_glanced glances
                    o.addProperty("until_looks", w.untilLooks);
                    o.addProperty("until_glanced", w.untilGlanced);
                }
            }
            if (a.until) { // 0.26.0 (Planner's spec, section 8)
                o.addProperty("until", true);
                if (out.equals("done")) o.addProperty("ended", a.work != null && a.work.ended != null ? a.work.ended : "hours");
                if (a.work != null && a.work.passed) o.addProperty("passed", true);
            }
            Totals t = a.routine ? (a.runId == null ? null : RUNS.get(a.runId)) : a.errand == null ? null : ERRANDS.get(a.errand);
            if (t != null) {
                a.taken.forEach((k, v) -> t.taken.merge(k, v, Integer::sum));
                a.stored.forEach((k, v) -> t.stored.merge(k, v, Integer::sum));
                a.given.forEach((k, v) -> t.given.merge(k, v, Integer::sum));
            }
            if (MaidBrainConfig.OUTCOME_DETAIL.get() && (out.equals("failed") || out.equals("stopped"))) { // 0.25.0: how it went, for the report
                String d = TrackRecord.stepDetail(out.equals("failed"), why == null ? null : why.key(), a.walk == null ? 0 : a.walk.shortBy,
                        Math.max(0, now - a.began - a.paused) / 20, a.plans, a.longest, a.circling);
                if (d != null) TrackRecord.stash(maid.getUUID(), now, d);
            }
            OutcomeFiles.Def def = a.json == null ? null : def(a.routineName, a.json, a.expanded);
            if (a.routine && out.equals("failed")) { // 0.26.0: held until the run knows whether it was taken
                settle(maid, null);
                PENDING.put(maid.getUUID(), new Pending(o, def, now));
                noteLast(maid, o, now); // its id for the Mind trace now, as if written
                return;
            }
            write(maid, o, def, now);
        } catch (RuntimeException ex) {
            warn(ex);
        }
    }

    private static void writeErrand(EntityMaid maid, Errand e, String out, @Nullable Errands.Why why, @Nullable String who, @Nullable String how, long now) {
        Totals t = ERRANDS.get(e);
        JsonObject o = head(maid, errandId(e, now), null, "errand", e.what, now);
        o.addProperty("errand", e.kind);
        o.addProperty("mode", mode(maid)); // 0.26.9: at the errand's end, as on run lines
        for (Errand.Step s : e.steps) {
            String p = s.pos() == null ? null : placeName(maid, s.label());
            if (p != null) {
                o.addProperty("place", p);
                break;
            }
        }
        o.addProperty("dim", t != null ? t.dim : dim(maid));
        o.add("at", pos(t != null ? t.at : maid.blockPosition()));
        tail(o, out, why, who, how);
        o.addProperty("ticks", Math.max(0, now - e.started));
        o.addProperty("paused", 0);
        if (t != null && t.bag != null) o.add("bag", counts(t.bag));
        JsonArray hp = new JsonArray();
        hp.add(t != null ? t.hp : hp(maid));
        hp.add(hp(maid));
        o.add("hp", hp);
        if (t != null) items(o, t.taken, t.stored, t.given);
        write(maid, o, null, now);
    }

    /**
     * 0.26.9 (Planner's ask, 2026-12-07; the user: "let's make it into 0.26.9"): her mode as her master set it, "home" or
     * "follow" (TLM's home mode, read past Work as's stand-in), so runs of a following maid can be told apart (Day 68's
     * slow walks came from Personality's follow jumps).
     */
    public static String mode(EntityMaid maid) {
        return local.maidbrain.routines.WorkAs.realHomeMode(maid) ? "home" : "follow";
    }

    private static JsonObject head(EntityMaid maid, String id, @Nullable String in, String kind, String what, long now) {
        JsonObject o = new JsonObject();
        o.addProperty("v", V);
        o.addProperty("id", id);
        if (in != null) o.addProperty("in", in);
        o.addProperty("t", now);
        MinecraftServer server = maid.getServer();
        if (server != null) {
            o.addProperty("day", Journal.today(server));
            o.addProperty("tod", Math.floorMod(server.overworld().getDayTime(), 24000L));
        }
        o.addProperty("kind", kind);
        o.addProperty("what", what);
        return o;
    }

    private static void tail(JsonObject o, String out, @Nullable Errands.Why why, @Nullable String who, @Nullable String how) {
        o.addProperty("outcome", out);
        if (who != null) o.addProperty("by", who);
        if (how != null) o.addProperty("how", how);
        if (why != null && !out.equals("done")) o.add("why", why(why));
    }

    static JsonObject why(Errands.Why w) {
        JsonObject o = new JsonObject();
        o.addProperty("key", w.key());
        JsonArray args = new JsonArray();
        for (Object x : w.args()) {
            if (x instanceof Number n) args.add(n);
            else if (x instanceof Boolean b) args.add(b);
            else args.add(String.valueOf(x));
        }
        o.add("args", args);
        return o;
    }

    private static void items(JsonObject o, Map<String, Integer> taken, Map<String, Integer> stored, Map<String, Integer> given) {
        if (taken.isEmpty() && stored.isEmpty() && given.isEmpty()) return;
        JsonObject it = new JsonObject();
        if (!taken.isEmpty()) it.add("taken", counts(taken));
        if (!stored.isEmpty()) it.add("stored", counts(stored));
        if (!given.isEmpty()) it.add("given", counts(given));
        o.add("items", it);
    }

    static JsonObject counts(Map<String, Integer> m) {
        JsonObject o = new JsonObject();
        m.forEach(o::addProperty);
        return o;
    }

    static JsonArray pos(BlockPos p) {
        JsonArray a = new JsonArray();
        a.add(p.getX());
        a.add(p.getY());
        a.add(p.getZ());
        return a;
    }

    private static void write(EntityMaid maid, JsonObject o, @Nullable OutcomeFiles.Def def, long now) {
        MinecraftServer server = maid.getServer();
        if (server == null) return;
        TrackRecord.written(maid, o, now); // 0.25.0: her track record, and an unusual errand's detail for its report
        OutcomeFiles.write(server, maid.getUUID(), o, def, now, days());
        noteLast(maid, o, now);
    }

    /** 0.25.1: the line's id as her last step, errand or run line (for the Mind trace). */
    private static void noteLast(EntityMaid maid, JsonObject o, long now) {
        String kind = o.has("kind") ? o.get("kind").getAsString() : "", id = o.has("id") ? o.get("id").getAsString() : null;
        if (kind.equals("step")) LAST.merge(maid.getUUID(), new Last(now, id, -1, null), (a, b) -> new Last(now, id, a.endedAt(), a.ended()));
        else if (kind.equals("run") || kind.equals("errand"))
            LAST.merge(maid.getUUID(), new Last(-1, null, now, id), (a, b) -> new Last(a.stepAt(), a.step(), now, id));
    }

    /**
     * 0.25.1: the id of the step line ({@code step}) or the errand or run line written for her this tick, or "" (for the
     * Mind trace, so her master can mark that outcome good or bad).
     */
    public static String justWritten(EntityMaid maid, boolean step) {
        Last l = LAST.get(maid.getUUID());
        if (l == null) return "";
        long now = maid.level().getGameTime();
        String id = step ? (l.stepAt() == now ? l.step() : null) : (l.endedAt() == now ? l.ended() : null);
        return id == null ? "" : id;
    }

    /** 0.25.1: the id her errand's line (a routine's: its run line) will have, or "" (outcomes off, no run). */
    public static String idOf(EntityMaid maid, Errand e) {
        if (!on() || e == null) return "";
        if (Runner.isRoutine(e)) {
            Runner.Run r = Runner.run(maid, e);
            return r == null ? "" : runId(r);
        }
        return errandId(e, maid.level().getGameTime());
    }

    /**
     * 0.25.1: her master's word on an outcome, from the Mind tab: {@code verdict} good, bad or stop, a note of his (may be
     * empty), the outcome's line id ({@code on}) and what it was (the trace's words). A line of its own, kind feedback.
     */
    public static void feedback(EntityMaid maid, String on, String what, String verdict, String note) {
        if (!on() || maid.level().isClientSide) return;
        try {
            long now = maid.level().getGameTime();
            JsonObject o = head(maid, newId("f", now), null, "feedback", what, now);
            o.addProperty("on", on);
            o.addProperty("verdict", verdict);
            if (!note.isEmpty()) o.addProperty("note", note);
            o.addProperty("by", "master");
            write(maid, o, null, now);
        } catch (RuntimeException ex) {
            warn(ex);
        }
    }

    private static void routineOf(Act a, Runner.Run r, @Nullable Program.Step act) {
        a.routineName = r.name;
        a.hash = hash(r.json);
        a.json = r.json;
        a.expanded = r.expanded; // 0.26.3
        a.call = Runner.callOf(r, act);
    }

    /** 0.26.3: a def line for a run's routine: with calls, what ran with them filled in, and its steps' hash. */
    static OutcomeFiles.Def def(String name, String json, @Nullable String expanded) {
        return expanded == null ? new OutcomeFiles.Def(name, hash(json), json) : new OutcomeFiles.Def(name, hash(json), json, expanded, stepsHash(expanded));
    }

    /** A plain errand's action in the routine language's word: what the walk was for, else its one step. */
    static String op(List<Errand.Step> steps) {
        Errand.Type main = null;
        for (Errand.Step s : steps) {
            Errand.Type t = s.type();
            if (t == Errand.Type.TAKE || t == Errand.Type.STORE || t == Errand.Type.LOOK || t == Errand.Type.GIVE) {
                main = t;
                break;
            }
        }
        if (main == null && !steps.isEmpty()) main = steps.getFirst().type();
        if (main == null) return "";
        return switch (main) {
            case GO_TO -> "go_to";
            case GO_TO_MASTER -> "come_to_master";
            case WAIT -> "stay";
            case TAKE -> "take";
            case STORE -> "store";
            case LOOK -> "look_in";
            case LOOK_AROUND -> "look_around";
            case GIVE -> "hand_over";
            case WORK -> "work_as";
            default -> main.name().toLowerCase(java.util.Locale.ROOT);
        };
    }

    static String what(List<Errand.Step> steps, String op) {
        Errand.Step main = null;
        for (Errand.Step s : steps) if (!walkType(s.type())) main = main == null ? s : main;
        if (main == null && !steps.isEmpty()) main = steps.getFirst();
        if (main == null) return op;
        String items = String.join(", ", main.items().stream().map(Errand.Item::describe).toList());
        return switch (main.type()) {
            case TAKE -> "take " + (items.isEmpty() ? "" : items + " ") + "from " + main.label();
            case STORE -> "store " + (items.isEmpty() ? main.item() : items) + " at " + main.label();
            case LOOK -> "look in " + main.label();
            case GIVE -> "hand over " + (main.count() > 0 ? main.count() + " " : "") + main.label();
            case GO_TO -> "go to " + main.label();
            case GO_TO_MASTER -> "come to her master";
            case WAIT -> "stay at " + main.label();
            default -> op.replace('_', ' ') + " (" + main.label() + ")";
        };
    }

    // --- what she has, where she is -------------------------------------------------------------------------------------

    /** 0.26.0: what's in her hands, by item id. */
    static Map<String, Integer> hands(EntityMaid maid) {
        Map<String, Integer> m = new LinkedHashMap<>();
        for (ItemStack st : new ItemStack[]{maid.getMainHandItem(), maid.getOffhandItem()}) {
            if (!st.isEmpty()) m.merge(BuiltInRegistries.ITEM.getKey(st.getItem()).toString(), st.getCount(), Integer::sum);
        }
        return m;
    }

    /** 0.26.0: her bag and her hands together (what a Work as gained: Planner's find, her hands take what her full bag can't). */
    static Map<String, Integer> bagAndHands(EntityMaid maid) {
        Map<String, Integer> m = bag(maid);
        hands(maid).forEach((k, v) -> m.merge(k, v, Integer::sum));
        return m;
    }

    static Map<String, Integer> bag(EntityMaid maid) {
        Map<String, Integer> m = new LinkedHashMap<>();
        IItemHandler b = maid.getAvailableBackpackInv();
        for (int i = 0; i < b.getSlots(); i++) {
            ItemStack st = b.getStackInSlot(i);
            if (!st.isEmpty()) m.merge(BuiltInRegistries.ITEM.getKey(st.getItem()).toString(), st.getCount(), Integer::sum);
        }
        return m;
    }

    static int hp(EntityMaid maid) {
        return Math.round(maid.getHealth());
    }

    static String dim(EntityMaid maid) {
        return maid.level().dimension().location().toString();
    }

    /** The household place of this name, as saved; null if there's none (her master, "back", "where she is"). */
    @Nullable
    static String placeName(EntityMaid maid, String label) {
        if (maid.getOwnerUUID() == null || maid.getServer() == null || label == null || label.isBlank()) return null;
        Places.Place p = Places.get(maid.getServer()).find(maid.getOwnerUUID(), label);
        return p == null ? null : p.name();
    }

    /** The nearest household place within {@code within} blocks of a spot, or null. */
    @Nullable
    static String placeAt(EntityMaid maid, BlockPos at, int within) {
        if (maid.getOwnerUUID() == null || maid.getServer() == null) return null;
        String dim = dim(maid), best = null;
        double bd = (double) within * within;
        for (Places.Place p : Places.get(maid.getServer()).all(maid.getOwnerUUID())) {
            if (!p.dim().equals(dim)) continue;
            double d = p.pos().distSqr(at);
            if (d <= bd) {
                bd = d;
                best = p.name();
            }
        }
        return best;
    }

    /** The containers she remembers in the place's box around a step's spot. */
    static List<ContainerMemory.Seen> memoryAt(EntityMaid maid, Errand.Step s) {
        if (s.pos() == null || s.dim() == null) return List.of();
        int r = MaidBrainConfig.CONTAINER_RADIUS.get(), h = MaidBrainConfig.CONTAINER_HEIGHT.get();
        BlockPos c = s.pos();
        List<ContainerMemory.Seen> out = new ArrayList<>();
        for (ContainerMemory.Seen x : ContainerMemory.all(maid)) {
            if (x.dim().equals(s.dim()) && ContainerMemory.within(x, c, r, h)) out.add(x); // 0.26.7: by either half
        }
        return out;
    }

    /**
     * The crop areas of her block memory within the task's reach of a spot: ripe, total, ticks since she last saw them;
     * 0.25.2 (Planner's want, the lead's go): {@code stages}, per crop by its block id, how many she remembers at each
     * value of its {@code age} state, from 0 to its last ({@code "minecraft:wheat": [0,2,0,5,0,0,0,7]}).
     */
    @Nullable
    public static JsonObject crops(EntityMaid maid, BlockPos at, long now) {
        float r = WorkAs.radius();
        int ripe = 0, total = 0;
        long last = -1;
        int[] box = {Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE};
        java.util.Map<String, int[]> stages = new java.util.TreeMap<>();
        for (BlockMemory.Entry en : BlockMemory.of(maid).in(BlockMemory.dim(maid.level()))) {
            if (!en.isArea() || en.centre().distSqr(at) > (double) r * r) continue;
            int[] rr = en.ripeness();
            if (rr[1] == 0) continue;
            ripe += rr[0];
            total += rr[1];
            last = Math.max(last, en.last);
            stages(en, stages);
            for (long p : en.positions()) { // 0.26.7 (Planner's want): the box of the crops counted
                if (en.stateAt(p) == null || !en.stateAt(p).startsWith("age=")) continue;
                int x = BlockPos.getX(p), y = BlockPos.getY(p), z = BlockPos.getZ(p);
                box[0] = Math.min(box[0], x);
                box[1] = Math.min(box[1], y);
                box[2] = Math.min(box[2], z);
                box[3] = Math.max(box[3], x);
                box[4] = Math.max(box[4], y);
                box[5] = Math.max(box[5], z);
            }
        }
        if (total == 0) return null;
        JsonObject o = new JsonObject();
        o.addProperty("ripe", ripe);
        o.addProperty("total", total);
        o.addProperty("age", Math.max(0, now - last));
        if (box[0] != Integer.MAX_VALUE) {
            JsonArray b = new JsonArray();
            for (int v : box) b.add(v);
            o.add("bounds", b);
        }
        if (!stages.isEmpty()) {
            JsonObject st = new JsonObject();
            stages.forEach((k, v) -> {
                JsonArray a = new JsonArray();
                for (int n : v) a.add(n);
                st.add(k, a);
            });
            o.add("stages", st);
        }
        return o;
    }

    /** Adds an area's members to {@code stages}: by block id, a count for each value of its age state. */
    static void stages(BlockMemory.Entry en, java.util.Map<String, int[]> stages) {
        for (long p : en.positions()) {
            String s = en.stateAt(p);
            if (!s.startsWith("age=")) continue;
            net.minecraft.world.level.block.Block b = en.blockAt(p);
            int max = local.maidbrain.senses.BlockWords.maxAge(b), age;
            try {
                age = Integer.parseInt(s.substring(4));
            } catch (NumberFormatException e) {
                continue;
            }
            if (max < 1 || age < 0 || age > max) continue;
            stages.computeIfAbsent(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(b).toString(), k -> new int[max + 1])[age]++;
        }
    }

    private static void warn(RuntimeException ex) {
        MaidBrain.LOG.warn("Maid Brain: the outcome log missed a line", ex);
    }
}
