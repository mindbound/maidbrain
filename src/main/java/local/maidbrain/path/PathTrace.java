package local.maidbrain.path;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import local.maidbrain.mind.MindTrace;

/**
 * What her pathfinder did (pathfinder design, section 9): counters for {@code /maidbrain path stats}, and a line in the
 * Mind tab's trace for each plan of her own walks (TLM's tasks and following ask far too often to trace each one; they
 * are counted). Called from the worker thread too.
 */
public final class PathTrace {
    static final AtomicLong INSTANT = new AtomicLong(), INSTANT_NANOS = new AtomicLong(), WORKER = new AtomicLong(), WORKER_NANOS = new AtomicLong(),
            PARTIAL = new AtomicLong(), FALLBACKS = new AtomicLong(), REPLANS = new AtomicLong(), GAVE_UP = new AtomicLong(), CIRCLING = new AtomicLong();
    static final long STARTED = System.currentTimeMillis();

    private PathTrace() {}

    static String describe(Planner.Plan p) {
        double blocks = 0;
        if (p.steps().size() > 1) {
            Planner.Step a = p.steps().get(0), b = p.steps().get(p.steps().size() - 1);
            blocks = Math.sqrt(Math.pow(a.x() - b.x(), 2) + Math.pow(a.z() - b.z(), 2));
        }
        return String.format("%s, %.0f blocks, %.1f s of walking, %,d steps searched in %.1f ms", p.reached() ? "a whole path" : "a partial path (" + p.why() + ")",
                blocks, p.cost() / 20.0, p.expanded(), p.nanos() / 1e6);
    }

    static void planned(EntityMaid maid, Planner.Plan p, MaidBrainNavigation.Scope sc, String about) {
        INSTANT.incrementAndGet();
        INSTANT_NANOS.addAndGet(p.nanos());
        if (!p.reached()) PARTIAL.incrementAndGet();
        if (sc == MaidBrainNavigation.Scope.OWN) MindTrace.path(maid, "planned her way" + to(about) + ": " + describe(p), "instant search · " + sc.name().toLowerCase());
    }

    static void worker(EntityMaid maid, Planner.Plan p, MaidBrainNavigation.Scope sc, long copyNanos, String about) {
        WORKER.incrementAndGet();
        WORKER_NANOS.addAndGet(p.nanos());
        if (sc == MaidBrainNavigation.Scope.OWN) {
            MindTrace.path(maid, "planned her whole way" + to(about) + ": " + describe(p), String.format("worker thread · copy of the world %.1f ms · %s", copyNanos / 1e6, sc.name().toLowerCase()));
        }
    }

    private static String to(String about) {
        return about.isEmpty() ? "" : " to " + about;
    }

    /**
     * What a search of her own walks is for, for her trace (0.17.6): the target ("a Chest at 46 66 17", "a dropped Wheat
     * Seeds at …") and who asked: her errand, TLM (with the behaviours running then, as far as they tell), or only a
     * check (the goal isn't her walk target: something asked whether she could get there). Main thread.
     */
    static String about(EntityMaid maid, java.util.Set<net.minecraft.core.BlockPos> goals, int acc) {
        if (goals.isEmpty()) return "";
        net.minecraft.core.BlockPos g = goals.iterator().next();
        var wt = maid.getBrain().getMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.WALK_TARGET).orElse(null);
        boolean walk = wt != null && forTarget(goals, wt.getTarget().currentBlockPosition());
        if (walk) g = wt.getTarget().currentBlockPosition(); // 0.24.5: the block it's for, whatever she plans to for it
        String what;
        if (walk && wt.getTarget() instanceof net.minecraft.world.entity.ai.behavior.EntityTracker et) {
            net.minecraft.world.entity.Entity en = et.getEntity();
            what = en instanceof net.minecraft.world.entity.item.ItemEntity ie ? "a dropped " + ie.getItem().getHoverName().getString()
                    : en == maid.getOwner() ? "her master" : en.getName().getString();
        } else {
            var chunk = maid.level().getChunkSource().getChunkNow(g.getX() >> 4, g.getZ() >> 4);
            var st = chunk == null ? null : chunk.getBlockState(g);
            what = st == null || st.isAir() ? "a spot" : "a " + st.getBlock().getName().getString();
        }
        String who;
        if (!walk) who = "only a check";
        else if (local.maidbrain.world.Errands.isErrandWalk(maid, wt)) who = "her errand";
        else {
            java.util.List<String> running = new java.util.ArrayList<>();
            for (var b : maid.getBrain().getRunningBehaviors()) {
                String cn = b.getClass().getName();
                if (cn.startsWith("net.minecraft.") || cn.startsWith("local.maidbrain.")) continue;
                running.add(b.debugString());
                if (running.size() == 3) break;
            }
            who = running.isEmpty() ? "TLM" : "TLM: " + String.join(", ", running);
        }
        return what + " at " + g.getX() + " " + g.getY() + " " + g.getZ() + (goals.size() > 1 ? " (or " + (goals.size() - 1) + " more)" : "")
                + (acc > 0 ? " within " + acc : "") + " (" + who + ")";
    }

    /** 0.24.0: whether a search is for her errand's walk (its goals hold her walk target, and that walk is her errand's). */
    static boolean errandWalk(EntityMaid maid, java.util.Set<net.minecraft.core.BlockPos> goals) {
        var wt = maid.getBrain().getMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.WALK_TARGET).orElse(null);
        return wt != null && local.maidbrain.world.Errands.isErrandWalk(maid, wt) && forTarget(goals, wt.getTarget().currentBlockPosition());
    }

    /**
     * Whether a search for these goals is one for a walk to {@code t}: the block itself; 0.24.4, another height of its
     * column (the game's ground navigation plans to the first free block above a solid target, or the ground below one in
     * the air: a check_seen walk to a door, in play her walk home, went uncounted in the outcome log); 0.24.5, the blocks
     * beside a block she uses, a block higher or lower too ({@link MaidBrainNavigation#goalsFor}).
     */
    static boolean forTarget(java.util.Set<net.minecraft.core.BlockPos> goals, net.minecraft.core.BlockPos t) {
        if (goals.contains(t)) return true;
        for (net.minecraft.core.BlockPos g : goals) {
            int dx = Math.abs(g.getX() - t.getX()), dz = Math.abs(g.getZ() - t.getZ());
            if (dx == 0 && dz == 0) return true;
            if (dx <= 1 && dz <= 1 && Math.abs(g.getY() - t.getY()) <= 1) return true;
        }
        return false;
    }

    /**
     * 0.25.2: the walks left to TLM's pathfinder, by whose walk it was and why (the lead's run of 2026-12-02 had six, and
     * the stats couldn't say what they were), each with the last case (at most a second old): who, where she stood, and
     * what the walk was for.
     * At most {@link #FALLBACK_KINDS} kinds; more are counted as "other".
     */
    static final java.util.Map<String, Fallback> FALLBACK_BY = new java.util.concurrent.ConcurrentHashMap<>();
    static final int FALLBACK_KINDS = 24;

    static final class Fallback {
        final AtomicLong count = new AtomicLong();
        volatile String last = "";
        volatile long lastAt;
    }

    /** Whose walk a scope is, in words. */
    static String whose(MaidBrainNavigation.Scope sc) {
        return switch (sc) {
            case OWN -> "her own walks";
            case FOLLOW -> "following her master";
            case TASKS -> "TLM's tasks";
        };
    }

    /** Main thread. */
    static void fallback(EntityMaid maid, MaidBrainNavigation.Scope sc, String why, java.util.Set<net.minecraft.core.BlockPos> goals, int acc) {
        FALLBACKS.incrementAndGet();
        String key = whose(sc) + ", " + why;
        if (!FALLBACK_BY.containsKey(key) && FALLBACK_BY.size() >= FALLBACK_KINDS) key = whose(sc) + ", other";
        Fallback f = FALLBACK_BY.computeIfAbsent(key, k -> new Fallback());
        long n = f.count.incrementAndGet(), nowMs = System.currentTimeMillis();
        if (n == 1 || nowMs - f.lastAt >= 1000) { // the last case, at most once a second a kind (with her pathfinder off, every walk comes here)
            String about = about(maid, goals, acc);
            f.last = maid.getName().getString() + " " + where(maid) + (about.isEmpty() ? "" : ", for " + about);
            f.lastAt = nowMs;
        }
        if (n == 1) local.maidbrain.MaidBrain.LOG.info("Maid Brain: a walk left to TLM's pathfinder ({}): {} (the first of its kind; /maidbrain path stats counts them)", key, f.last);
        if (sc == MaidBrainNavigation.Scope.OWN) MindTrace.path(maid, "left her way to TLM's pathfinder: " + why, "fallback");
    }

    /** Where she stands: the block, what she's in and on, and what she rides. */
    static String where(EntityMaid maid) {
        net.minecraft.core.BlockPos p = maid.blockPosition();
        var lv = maid.level();
        String in = blockName(lv.getBlockState(p)), on = blockName(lv.getBlockState(p.below()));
        var v = maid.getVehicle();
        return "at " + p.getX() + " " + p.getY() + " " + p.getZ() + " (in " + in + ", on " + on + (v == null ? "" : ", riding " + v.getName().getString()) + ")";
    }

    private static String blockName(net.minecraft.world.level.block.state.BlockState st) {
        return st.isAir() ? "air" : st.getBlock().getName().getString();
    }

    /** For the self-test: how many walks of this kind ("TLM's tasks, ...") were left to TLM's pathfinder, and the last. */
    public static long fallbacks(String key) {
        Fallback f = FALLBACK_BY.get(key);
        return f == null ? 0 : f.count.get();
    }

    public static String lastFallback(String key) {
        Fallback f = FALLBACK_BY.get(key);
        return f == null ? "" : f.last;
    }

    static void replanned(EntityMaid maid, String why) {
        REPLANS.incrementAndGet();
        MindTrace.path(maid, "planned again: " + why, "replan");
    }

    static void gaveUp(EntityMaid maid, String why) {
        GAVE_UP.incrementAndGet();
        MindTrace.path(maid, "gave up on her way: " + why + ", three new plans didn't get her on", "gave up");
    }

    /** She stayed near one spot on her way (0.16.1): in the trace for every scope, since it's rare and worth seeing. */
    static void circling(EntityMaid maid, String where, MaidBrainNavigation.Scope sc) {
        CIRCLING.incrementAndGet();
        MindTrace.path(maid, "went round in circles " + where, "circling · " + sc.name().toLowerCase());
        local.maidbrain.MaidBrain.LOG.info("Maid Brain: {} went round in circles {} ({})", maid.getName().getString(), where, sc.name().toLowerCase());
    }

    /** For {@code /maidbrain path stats}; 0.25.2: then a line for each kind of walk left to TLM's pathfinder, the most first. */
    public static String stats() {
        long nowMs = System.currentTimeMillis();
        double minutes = Math.max(1e-3, (nowMs - STARTED) / 60000.0);
        long i = INSTANT.get(), w = WORKER.get();
        StringBuilder sb = new StringBuilder(String.format("Her pathfinder since the start (%.0f min): %,d instant searches (%.0f a minute, %.2f ms each), %,d on the worker thread (%.1f ms each), "
                        + "%,d partial, %,d left to TLM's pathfinder, %,d planned again, %,d given up, %,d times circling.", minutes, i, i / minutes,
                i == 0 ? 0 : INSTANT_NANOS.get() / 1e6 / i, w, w == 0 ? 0 : WORKER_NANOS.get() / 1e6 / w, PARTIAL.get(), FALLBACKS.get(), REPLANS.get(), GAVE_UP.get(), CIRCLING.get()));
        List<java.util.Map.Entry<String, Fallback>> kinds = new ArrayList<>(FALLBACK_BY.entrySet());
        kinds.sort((a, b) -> Long.compare(b.getValue().count.get(), a.getValue().count.get()));
        if (!kinds.isEmpty()) sb.append("\nLeft to TLM's pathfinder:");
        for (var k : kinds) {
            Fallback f = k.getValue();
            sb.append(String.format("\n- %s: %,d (the last %s: %s)", k.getKey(), f.count.get(), ago(nowMs - f.lastAt), f.last));
        }
        return sb.toString();
    }

    private static String ago(long ms) {
        long s = Math.max(0, ms / 1000);
        return s < 60 ? s + " s ago" : s < 3600 ? s / 60 + " min ago" : String.format("%.1f h ago", s / 3600.0);
    }
}
