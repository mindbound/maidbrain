package local.maidbrain.path;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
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
        boolean walk = wt != null && goals.contains(wt.getTarget().currentBlockPosition());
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
        if (wt == null || !local.maidbrain.world.Errands.isErrandWalk(maid, wt)) return false;
        net.minecraft.core.BlockPos t = wt.getTarget().currentBlockPosition();
        if (goals.contains(t)) return true;
        // 0.24.4: the game's ground navigation plans to the first free block above a solid target, or the ground below one
        // in the air: the same column, another height (a check_seen walk to a door; in play, her walk home), and those
        // plans went uncounted in the outcome log
        for (net.minecraft.core.BlockPos g : goals) if (g.getX() == t.getX() && g.getZ() == t.getZ()) return true;
        return false;
    }

    static void fallback(EntityMaid maid, String why) {
        FALLBACKS.incrementAndGet();
        if (maid.getNavigation() instanceof MaidBrainNavigation nav && nav.scope() == MaidBrainNavigation.Scope.OWN) MindTrace.path(maid, "left her way to " + why, "fallback");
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

    /** For {@code /maidbrain path stats}. */
    public static String stats() {
        double minutes = Math.max(1e-3, (System.currentTimeMillis() - STARTED) / 60000.0);
        long i = INSTANT.get(), w = WORKER.get();
        return String.format("Her pathfinder since the start (%.0f min): %,d instant searches (%.0f a minute, %.2f ms each), %,d on the worker thread (%.1f ms each), "
                        + "%,d partial, %,d left to TLM's pathfinder, %,d planned again, %,d given up, %,d times circling.", minutes, i, i / minutes,
                i == 0 ? 0 : INSTANT_NANOS.get() / 1e6 / i, w, w == 0 ? 0 : WORKER_NANOS.get() / 1e6 / w, PARTIAL.get(), FALLBACKS.get(), REPLANS.get(), GAVE_UP.get(), CIRCLING.get());
    }
}
