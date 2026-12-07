package local.maidbrain.world;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import java.util.WeakHashMap;
import local.maidbrain.report.ReportText;
import local.maidbrain.report.ReportTriggers;
import net.minecraft.core.BlockPos;

/**
 * 0.26.8 (the user's decision, 2026-12-07): a watch for her being set back on her errand's walks. Her walk to the
 * storage room on Day 68 took four to five times as long: in follow mode, Touhou Little Maid Personality's follow
 * movement jumped her back over a gap toward her master again and again, and each landing restarted her walk. Her
 * pathfinder's circling watch didn't see it (each was a new path, and she moved more than 1.5 blocks).
 *
 * <p>A set-back: on a walk to a fixed spot, she's back within 1.5 blocks (up and down too) of where she was at least 30
 * ticks before, having been at least 2 blocks nearer where she's going since: progress lost. Standing, waiting at a door
 * or being jostled isn't one (no progress); a path around a wall doesn't come back within 1.5 blocks; going forward
 * again over ground she was set back from isn't one either. Looked at every 10 ticks; counted in the outcome log
 * ({@code path.set_back}) and her trace. At the third in one errand (a run of her routine is one), her master is told
 * once, with what the likely reason is when she follows him.
 */
public final class SetBack {
    static final int EVERY = 10, OLD = 30, SLOTS = 32, TELL_AT = 3;
    static final double NEAR = 1.5, GAINED = 2;
    private static final WeakHashMap<EntityMaid, State> STATES = new WeakHashMap<>();

    private SetBack() {}

    /** Where she was lately on one walk, and the nearest she has been to its goal since each (pure: the self-test feeds it). */
    public static final class Watch {
        final double[] x = new double[SLOTS], y = new double[SLOTS], z = new double[SLOTS], nearest = new double[SLOTS];
        final long[] t = new long[SLOTS];
        final boolean[] used = new boolean[SLOTS];
        int n;
        long lastSample = Long.MIN_VALUE / 2; // not MIN_VALUE: now - it would overflow

        /** Her position at {@code now}, {@code goal} blocks from where she's going: whether this is a set-back. */
        public boolean feed(double px, double py, double pz, double goal, long now) {
            int filled = Math.min(n, SLOTS);
            for (int k = 0; k < filled; k++) nearest[k] = Math.min(nearest[k], goal); // every tick: a quick jump back counts
            if (now - lastSample < EVERY) return false;
            lastSample = now;
            boolean back = false;
            for (int k = 0; k < filled && !back; k++)
                if (!used[k] && now - t[k] >= OLD && goal - nearest[k] >= GAINED && dist(k, px, py, pz) <= NEAR) back = true;
            // one loss counts once: everything before it is used up (walking forward again over that ground isn't another)
            if (back) for (int k = 0; k < filled; k++) used[k] = true;
            int s = n % SLOTS;
            x[s] = px;
            y[s] = py;
            z[s] = pz;
            t[s] = now;
            nearest[s] = goal;
            used[s] = false;
            n++;
            return back;
        }

        private double dist(int k, double px, double py, double pz) {
            double dx = x[k] - px, dy = y[k] - py, dz = z[k] - pz;
            return Math.sqrt(dx * dx + dy * dy + dz * dz);
        }
    }

    static final class State {
        Errand errand;
        BlockPos goal;
        Watch watch = new Watch();
        int count;
        boolean told;
    }

    /** From her errand's walk to a fixed spot, every tick of it. */
    static void watch(EntityMaid maid, Errand e, BlockPos goal, long now) {
        State st = STATES.get(maid);
        if (st == null || st.errand != e) {
            st = new State();
            st.errand = e;
            STATES.put(maid, st);
        }
        if (!goal.equals(st.goal)) { // a new walk: where she was on the last one doesn't count
            st.goal = goal.immutable();
            st.watch = new Watch();
        }
        double gx = goal.getX() + 0.5 - maid.getX(), gy = goal.getY() - maid.getY(), gz = goal.getZ() + 0.5 - maid.getZ();
        if (!st.watch.feed(maid.getX(), maid.getY(), maid.getZ(), Math.sqrt(gx * gx + gy * gy + gz * gz), now)) return;
        st.count++;
        BlockPos at = maid.blockPosition();
        Errand.Step s = e.step();
        String to = s != null && !s.label().isBlank() ? s.label() : goal.getX() + ", " + goal.getY() + ", " + goal.getZ();
        String near = at.getX() + ", " + at.getY() + ", " + at.getZ();
        local.maidbrain.mind.MindTrace.path(maid, "set back on her way to " + to + ", near " + near + " (" + st.count + " in this errand)", "set_back");
        local.maidbrain.outcomes.Outcomes.setBack(maid);
        if (st.count < TELL_AT || st.told) return;
        st.told = true;
        boolean follows = !local.maidbrain.routines.WorkAs.realHomeMode(maid);
        String key = !follows ? "maidbrain.report.walk_set_back.home"
                : Boolean.TRUE.equals(local.maidbrain.server.Alerts.followJumps.get()) ? "maidbrain.report.walk_set_back" : "maidbrain.report.walk_set_back.follow";
        ReportTriggers.report(maid, "walk_set_back", ReportText.tr(key, to, st.count, near));
    }

    /** Tests: forget her walks. */
    public static void reset(EntityMaid maid) {
        STATES.remove(maid);
    }
}
