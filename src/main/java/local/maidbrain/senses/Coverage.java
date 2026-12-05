package local.maidbrain.senses;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import local.maidbrain.world.Errand;
import local.maidbrain.world.Errands;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.schedule.Activity;

/**
 * 0.26.7 (the user's decision, 2026-12-05): looking around in the background. Looking is part of her ongoing
 * perception, not a step she takes: for each of eight directions she keeps when it was last in the centre of her view,
 * and one passive glance in {@code aimEvery} goes where a fresh look is worth most instead of where her head points.
 * That's active perception (Bajcsy 1988): a score for each direction, the sum over what's in view of how much it matters
 * to what she's doing times the chance it has changed since she saw it, plus how long the direction has gone unseen.
 * Here: the age term (every direction within {@code coverTask} ticks during a task, {@code coverIdle} while idle), and
 * one task term: during a Work as, the unripe crops she remembers in its work area, each by the chance it has ripened
 * since she last looked its way (growth as a Poisson process, {@code cropStageTicks} a stage, until she learns it). The
 * design: "Her own initiative: plan and technical overview", section Attention. Not saved: after a load every direction
 * is due, and the first aimed glances look round.
 */
public final class Coverage {
    public static final int SECTORS = 8;
    private static final WeakHashMap<EntityMaid, State> STATES = new WeakHashMap<>();

    private Coverage() {}

    static final class State {
        final long[] seen = new long[SECTORS];
        int glances;
    }

    static State of(EntityMaid maid) {
        return STATES.computeIfAbsent(maid, m -> new State());
    }

    /** The direction a yaw falls in: 0 south, 2 west, 4 north, 6 east (the game's yaw, 45 degrees a direction). */
    public static int sector(float yaw) {
        return Math.floorMod(Math.round(yaw / 45f), SECTORS);
    }

    public static float yawOf(int sector) {
        return sector * 45f;
    }

    /** A glance at {@code yaw}: the centre of her view (60 degrees to each side) takes in that direction and the two beside it. */
    public static void saw(EntityMaid maid, float yaw, long now) {
        State st = of(maid);
        int s = sector(yaw);
        for (int d = -1; d <= 1; d++) st.seen[Math.floorMod(s + d, SECTORS)] = now;
    }

    /** Ticks since the direction was last in the centre of her view (a large number if never). */
    public static long age(EntityMaid maid, int sector, long now) {
        long seen = of(maid).seen[Math.floorMod(sector, SECTORS)];
        return seen <= 0 ? Long.MAX_VALUE / 4 : Math.max(0, now - seen);
    }

    /** Busy: an errand or a routine, or her TLM task at work. */
    public static boolean onTask(EntityMaid maid) {
        if (Errands.get(maid) != null) return true;
        try {
            return maid.getScheduleDetail() == Activity.WORK && !maid.getTask().getUid().getPath().equals("idle");
        } catch (RuntimeException e) {
            return false;
        }
    }

    /** Within how many ticks every direction should be seen now (0: aimed glances off). */
    public static int target(EntityMaid maid) {
        return onTask(maid) ? SightTuning.coverTask() : SightTuning.coverIdle();
    }

    /** For a passive glance: the yaw to aim it at, or null to look where her head points. */
    @Nullable
    public static Float aim(EntityMaid maid, long now) {
        int target = target(maid);
        if (target <= 0) return null;
        State st = of(maid);
        st.glances++;
        if (st.glances % Math.max(1, SightTuning.aimEvery()) != 0) return null;
        double[] task = taskTerm(maid, now);
        int best = -1, head = sector(maid.getYHeadRot());
        double bv = 0;
        for (int s = 0; s < SECTORS; s++) {
            if (s == head) continue; // where her head points gets its glances anyway
            double v = 0;
            for (int d = -1; d <= 1; d++) v += Math.min(2.0, age(maid, s + d, now) / (double) target);
            v = v / 3 + task[s];
            if (v > bv) {
                bv = v;
                best = s;
            }
        }
        if (best < 0 || bv < 1) return null;
        return yawOf(best);
    }

    /**
     * During a Work as step: for each direction, the chance summed over the unripe crops she remembers in its work area
     * (those the centre of a glance that way takes in) that a crop has ripened since she last looked its way.
     */
    public static double[] taskTerm(EntityMaid maid, long now) {
        double[] out = new double[SECTORS];
        Errand e = Errands.get(maid);
        Errand.Step s = e == null ? null : e.step();
        if (s == null || s.type() != Errand.Type.WORK || s.pos() == null) return out;
        BlockPos at = s.pos();
        double r = local.maidbrain.routines.WorkAs.radius(), stage = Math.max(1, SightTuning.cropStageTicks());
        double ex = maid.getX(), ez = maid.getZ();
        for (BlockMemory.Entry en : BlockMemory.of(maid).in(BlockMemory.dim(maid.level()))) {
            if (!en.isArea() || en.centre().distSqr(at) > r * r) continue;
            for (long p : en.positions()) {
                String st = en.stateAt(p);
                if (st == null || !st.startsWith("age=")) continue;
                int max = BlockWords.maxAge(en.blockAt(p)), a;
                try {
                    a = Integer.parseInt(st.substring(4));
                } catch (NumberFormatException ex2) {
                    continue;
                }
                if (max < 1 || a >= max) continue;
                double dx = BlockPos.getX(p) + 0.5 - ex, dz = BlockPos.getZ(p) + 0.5 - ez;
                int sec = sector((float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90f);
                long ago = age(maid, sec, now);
                double chance = ripeChance(max - a, Math.min(ago, 10_000_000L) / stage);
                for (int d = -1; d <= 1; d++) out[Math.floorMod(sec + d, SECTORS)] += chance;
            }
        }
        return out;
    }

    /** P(N >= m) for N ~ Poisson(x): the chance a crop m stages short of ripe has grown them all. */
    public static double ripeChance(int m, double x) {
        if (m <= 0) return 1;
        double term = Math.exp(-x), sum = term;
        for (int k = 1; k < m; k++) {
            term *= x / k;
            sum += term;
        }
        return Math.max(0, 1 - sum);
    }

    /**
     * For a decision that needs it now (a Work as until her eyes feed): a glance toward each direction not seen within
     * {@code target}, at once, blocks and creatures, the fewest that cover them. How many glances.
     */
    public static int fillIn(EntityMaid maid, long now, int target) {
        int n = 0;
        for (int round = 0; round < 3; round++) {
            int best = -1, bc = 0;
            for (int s = 0; s < SECTORS; s++) {
                int c = 0;
                for (int d = -1; d <= 1; d++) if (age(maid, s + d, now) > target) c++;
                if (c > bc) {
                    bc = c;
                    best = s;
                }
            }
            if (bc == 0) break;
            float yaw = yawOf(best);
            if (BlockSight.enabled()) BlockSight.glance(maid, yaw, 0, true, true, null); // fresh: a decision rests on it
            if (Tracks.glancesOn()) Sight.glance(maid, yaw, 0, true, null);
            saw(maid, yaw, now);
            n++;
        }
        return n;
    }

    /** Tests: forget when she looked which way. */
    public static void reset(EntityMaid maid) {
        STATES.remove(maid);
    }
}
