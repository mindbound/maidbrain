package local.maidbrainselftest;

import static local.maidbrainselftest.ErrandSelfTest.level;
import static local.maidbrainselftest.SelfTest.check;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import local.maidbrain.path.Currents;
import local.maidbrain.path.Judge;
import local.maidbrain.path.LiveTerrain;
import local.maidbrain.path.Planner;
import local.maidbrain.path.Planner.Move;
import local.maidbrain.path.Planner.Plan;
import local.maidbrain.path.Planner.Step;
import local.maidbrain.path.Speeds;
import local.maidbrain.path.Traits;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * Her own pathfinder, part 2 (2026-11-22): the search, planned on built terrain without moving her. Land lanes east of the
 * errand area (flat, a wall with a gap, a step and a jump, slab steps, a ladder tower, a 1.5-block passage, a drop her
 * health allows or not, doors, her home area, the step budget, an underwater tunnel within her breath and beyond it), a
 * river with a stand-in current (flush banks at 1 and 2.5 blocks a second, high banks with a ford, a near and a far
 * bridge), and a field of pillars 150 blocks long for speed.
 */
final class PlanSelfTest {
    static int ax0, az0, gy, rx0, rz0, fx0, fz0;
    static final int LANE = 12;

    private PlanSelfTest() {}

    static void forceChunks(int bx, int bz) {
        for (int cx = (bx + 96) >> 4; cx <= (bx + 280) >> 4; cx++) {
            for (int cz = (bz - 176) >> 4; cz <= (bz - 8) >> 4; cz++) level.setChunkForced(cx, cz, true);
        }
    }

    static void set(int x, int y, int z, BlockState s) {
        level.setBlock(new BlockPos(x, y, z), s, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    static void fill(int x0, int y0, int z0, int x1, int y1, int z1, BlockState s) {
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++)
            for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++)
                for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) set(x, y, z, s);
    }

    static final BlockState STONE = Blocks.STONE.defaultBlockState(), AIR = Blocks.AIR.defaultBlockState(), WATER = Blocks.WATER.defaultBlockState();

    static Plan plan(BlockPos from, BlockPos to, Traits tr, Speeds sp, int maxNodes) {
        Judge j = new Judge(new LiveTerrain(level, null), tr);
        return new Planner(j).search(new Planner.Request(from, List.of(to), 0, sp, maxNodes, 1.0, 2_000_000_000L));
    }

    static Plan plan(BlockPos from, BlockPos to) {
        return plan(from, to, Traits.defaults(), Speeds.errand(), 40_000);
    }

    static String summary(Plan p) {
        Map<Move, Integer> moves = new EnumMap<>(Move.class);
        for (Step s : p.steps()) moves.merge(s.move(), 1, Integer::sum);
        Step last = p.steps().isEmpty() ? null : p.steps().get(p.steps().size() - 1);
        return String.format("%s, %d steps, %.1f s, %d searched in %.1f ms, ends at %s; %s", p.reached() ? "reached" : "NOT reached (" + p.why() + ")",
                p.steps().size(), p.cost() / 20.0, p.expanded(), p.nanos() / 1e6, last == null ? "-" : last.pos().toShortString(), moves);
    }

    static boolean has(Plan p, Move m) {
        return p.steps().stream().anyMatch(s -> s.move() == m);
    }

    static boolean passes(Plan p, int x, int z) {
        return p.steps().stream().anyMatch(s -> s.x() == x && s.z() == z);
    }

    static int lane(int k) {
        return az0 + LANE * k;
    }

    static ErrandSelfTest.Script scriptQ(int bx, int bz) {
        ErrandSelfTest.Script s = new ErrandSelfTest.Script();
        s.then("plan: the land lanes", 20, () -> {
            ax0 = bx + 100;
            az0 = bz - 140;
            gy = ErrandSelfTest.y(ax0, az0);
            int x = ax0;
            // each lane a closed corridor, 11 wide (z - 5 to z + 5), 4 high walls between lanes and at both ends
            for (int m = 0; m <= 12; m++) fill(x - 3, gy, az0 - 6 + LANE * m, x + 60, gy + 3, az0 - 6 + LANE * m, STONE);
            fill(x - 3, gy, az0 - 6, x - 3, gy + 3, az0 + 138, STONE);
            fill(x + 60, gy, az0 - 6, x + 60, gy + 3, az0 + 138, STONE);
            // 1: wall with a gap (lane 1)
            int z = lane(1);
            fill(x + 10, gy, z - 5, x + 10, gy + 2, z + 5, STONE);
            fill(x + 10, gy, z + 4, x + 10, gy + 2, z + 4, AIR);
            // 2: a block to jump onto, then down again
            z = lane(2);
            fill(x + 10, gy, z - 5, x + 12, gy, z + 5, STONE);
            // 3: slab steps (half a block, then another half)
            z = lane(3);
            fill(x + 10, gy, z - 5, x + 10, gy, z + 5, Blocks.STONE_SLAB.defaultBlockState());
            fill(x + 11, gy, z - 5, x + 14, gy, z + 5, STONE);
            // 4: a tower with a ladder, the goal on top (walled in on three sides by its own height)
            z = lane(4);
            fill(x + 10, gy, z - 5, x + 14, gy + 5, z + 5, STONE);
            for (int y = gy; y <= gy + 5; y++) set(x + 9, y, z, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.WEST));
            // 5: a passage 1.5 blocks high through a wall
            z = lane(5);
            fill(x + 10, gy, z - 5, x + 15, gy + 2, z + 5, STONE);
            fill(x + 10, gy, z, x + 15, gy, z, AIR);
            fill(x + 10, gy + 1, z, x + 15, gy + 1, z, Blocks.STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
            // 6: a platform 4 high, the goal below it
            z = lane(6);
            fill(x - 2, gy, z - 3, x + 5, gy + 3, z + 3, STONE);
            // 7 and 8: a wall with an iron door, and with an oak door
            for (int k = 7; k <= 8; k++) {
                z = lane(k);
                fill(x + 10, gy, z - 5, x + 10, gy + 2, z + 5, STONE);
                Block door = k == 7 ? Blocks.IRON_DOOR : Blocks.OAK_DOOR;
                BlockState d = door.defaultBlockState().setValue(DoorBlock.FACING, Direction.EAST);
                set(x + 10, gy, z, d.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
                set(x + 10, gy + 1, z, d.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
            }
            // 10 and 11: a wall over a trench of water: a tunnel she must dive through, 4 and 40 blocks long
            for (int k = 10; k <= 11; k++) {
                z = lane(k);
                int len = k == 10 ? 4 : 40;
                fill(x + 8, gy - 2, z, x + 11 + len, gy - 1, z, WATER);
                fill(x + 10, gy, z - 5, x + 9 + len, gy + 2, z + 5, STONE);
                fill(x + 8, gy - 3, z, x + 11 + len, gy - 3, z, STONE);
            }
        }, () -> true, () -> {});
        s.then("plan: on land", 20, () -> {}, () -> true, () -> {
            int x = ax0;
            Plan p = plan(new BlockPos(x, gy, lane(0)), new BlockPos(x + 30, gy, lane(0)));
            check("plan: flat ground, 30 blocks", p.reached() && p.steps().size() == 31, summary(p));
            p = plan(new BlockPos(x, gy, lane(1)), new BlockPos(x + 20, gy, lane(1)));
            check("plan: a wall with a gap: through the gap", p.reached() && passes(p, x + 10, lane(1) + 4), summary(p));
            p = plan(new BlockPos(x, gy, lane(2)), new BlockPos(x + 20, gy, lane(2)));
            check("plan: a block in the way: she jumps onto it and steps off", p.reached() && has(p, Move.JUMP) && has(p, Move.DROP), summary(p));
            p = plan(new BlockPos(x, gy, lane(3)), new BlockPos(x + 20, gy, lane(3)));
            check("plan: slab steps: up without jumping", p.reached() && has(p, Move.STEP_UP) && !has(p, Move.JUMP), summary(p));
            p = plan(new BlockPos(x, gy, lane(4)), new BlockPos(x + 12, gy + 6, lane(4)));
            check("plan: a tower: she climbs the ladder", p.reached() && has(p, Move.CLIMB_UP), summary(p));
            p = plan(new BlockPos(x, gy, lane(5)), new BlockPos(x + 20, gy, lane(5)));
            check("plan: a passage 1.5 blocks high: through it", p.reached() && passes(p, x + 12, lane(5)), summary(p));
            p = plan(new BlockPos(x, gy + 4, lane(6)), new BlockPos(x + 12, gy, lane(6)));
            check("plan: a drop of 4 at full health: she takes it", p.reached() && has(p, Move.DROP), summary(p));
            p = plan(new BlockPos(x, gy + 4, lane(6)), new BlockPos(x + 12, gy, lane(6)), Traits.defaults(), Speeds.of(Speeds.BASE_SPEED, 0.6, 8, 300), 40_000);
            check("plan: a drop of 4 at 8 health: she doesn't", !p.reached(), summary(p));
            p = plan(new BlockPos(x, gy, lane(7)), new BlockPos(x + 20, gy, lane(7)));
            check("plan: an iron door: not through it", !p.reached(), summary(p));
            p = plan(new BlockPos(x, gy, lane(8)), new BlockPos(x + 20, gy, lane(8)));
            check("plan: an oak door: through it", p.reached() && passes(p, x + 10, lane(8)), summary(p));
            Traits area = new Traits(true, true, true, true, true, new BlockPos(x, gy, lane(9)).asLong(), 6, new LongOpenHashSet(), Traits.HEIGHT);
            p = plan(new BlockPos(x, gy, lane(9)), new BlockPos(x + 20, gy, lane(9)), area, Speeds.errand(), 40_000);
            check("plan: her home area keeps her in", !p.reached() && p.steps().stream().allMatch(st -> Math.abs(st.x() - x) < 6), summary(p));
            p = plan(new BlockPos(x, gy, lane(0)), new BlockPos(x + 30, gy, lane(0)), Traits.defaults(), Speeds.errand(), 12);
            check("plan: a tiny step budget: a partial path", !p.reached() && p.steps().size() > 1 && p.why().startsWith("step budget"), summary(p));
            p = plan(new BlockPos(x, gy, lane(10)), new BlockPos(x + 20, gy, lane(10)));
            check("plan: a tunnel under water, 4 blocks: she dives through", p.reached() && has(p, Move.SWIM), summary(p));
            p = plan(new BlockPos(x, gy, lane(11)), new BlockPos(x + 56, gy, lane(11)));
            check("plan: a tunnel under water, 40 blocks: beyond her breath", !p.reached(), summary(p));
        });
        s.then("plan: the river", 20, () -> {
            rx0 = bx + 215;
            rz0 = bz - 140;
            // 9 wide, 2 deep, 70 long, flowing south; the far (east) bank 2 blocks high from z+0 to z+34, a ford (flush) after
            fill(rx0, gy - 2, rz0, rx0 + 8, gy - 1, rz0 + 69, WATER);
            fill(rx0, gy - 3, rz0, rx0 + 8, gy - 3, rz0 + 69, Blocks.GRAVEL.defaultBlockState());
            fill(rx0 + 9, gy, rz0, rx0 + 9, gy, rz0 + 34, STONE);
            fill(rx0 + 9, gy + 1, rz0, rx0 + 9, gy + 1, rz0 + 34, STONE);
            // walls at both ends so nobody walks around
            fill(rx0 - 40, gy, rz0 - 1, rx0 + 50, gy + 3, rz0 - 1, STONE);
            fill(rx0 - 40, gy, rz0 + 70, rx0 + 50, gy + 3, rz0 + 70, STONE);
        }, () -> true, () -> {});
        s.then("plan: across the river", 20, () -> {}, () -> true, () -> {
            try {
                current(1.0);
                // the high bank's stretch: she can't climb out there, only at the ford (z + 35 on)
                Plan p = plan(new BlockPos(rx0 - 6, gy, rz0 + 10), new BlockPos(rx0 + 14, gy, rz0 + 10));
                int out = outAt(p);
                check("plan: high banks, a ford downstream: out at the ford", p.reached() && out >= rz0 + 35, summary(p) + "; out at z+" + (out - rz0));
                // the ford's stretch: flush banks
                p = plan(new BlockPos(rx0 - 6, gy, rz0 + 45), new BlockPos(rx0 + 14, gy, rz0 + 45));
                out = outAt(p);
                check("plan: flush banks at 1 block a second: across", p.reached(), summary(p) + "; out at z+" + (out - rz0));
                int in = inAt(p);
                // walking is quick next to swimming, so she may walk upstream first and let the current help: what matters is where she lands
                check("plan: ... and lands near the goal", Math.abs(out - (rz0 + 45)) <= 4, "in at z+" + (in - rz0) + ", out at z+" + (out - rz0));
                current(2.5);
                p = plan(new BlockPos(rx0 - 6, gy, rz0 + 40), new BlockPos(rx0 + 14, gy, rz0 + 40));
                out = outAt(p);
                in = inAt(p);
                // she can't hold a course straight across: she lets the current carry her, and walks upstream first to land near the goal
                final int entered = in;
                boolean withIt = p.steps().stream().noneMatch(st -> st.move() == Move.SWIM && st.z() < entered);
                check("plan: flush banks at 2.5 blocks a second: across, carried downstream, never against it", p.reached() && out - in >= 6 && withIt,
                        summary(p) + "; in at z+" + (in - rz0) + ", out at z+" + (out - rz0));
                current(0);
                fill(rx0, gy - 1, rz0 + 50, rx0 + 8, gy - 1, rz0 + 50, Blocks.OAK_PLANKS.defaultBlockState()); // a bridge
                p = plan(new BlockPos(rx0 - 6, gy, rz0 + 46), new BlockPos(rx0 + 14, gy, rz0 + 46));
                check("plan: a bridge 4 blocks away: she takes it, no swimming", p.reached() && !has(p, Move.SWIM) && !has(p, Move.INTO_WATER), summary(p));
                p = plan(new BlockPos(rx0 - 6, gy, rz0 + 38), new BlockPos(rx0 + 14, gy, rz0 + 38));
                fill(rx0, gy - 1, rz0 + 50, rx0 + 8, gy - 1, rz0 + 50, WATER);
                fill(rx0, gy - 1, rz0 + 68, rx0 + 8, gy - 1, rz0 + 68, Blocks.OAK_PLANKS.defaultBlockState());
                Plan far = plan(new BlockPos(rx0 - 6, gy, rz0 + 38), new BlockPos(rx0 + 14, gy, rz0 + 38));
                check("plan: a bridge 30 blocks away: she swims instead", far.reached() && has(far, Move.SWIM), summary(far));
                fill(rx0, gy - 1, rz0 + 68, rx0 + 8, gy - 1, rz0 + 68, WATER); // the river as it was, for her movement's checks
            } finally {
                Currents.override = null;
            }
        });
        s.then("plan: a field of pillars, 150 blocks", 20, () -> {
            fx0 = bx + 100;
            fz0 = bz - 172;
            java.util.Random r = new java.util.Random(11);
            for (int i = 0; i < 900; i++) {
                int px = fx0 + 5 + r.nextInt(140), pz = fz0 + r.nextInt(20), hgt = 1 + r.nextInt(3);
                fill(px, gy, pz, px, gy + hgt - 1, pz, STONE);
            }
        }, () -> true, () -> {
            Plan p = plan(new BlockPos(fx0, gy, fz0 + 10), new BlockPos(fx0 + 150, gy, fz0 + 10));
            check("plan: 150 blocks through a field of pillars", p.reached(), summary(p));
            SelfTest.LOG.info("[SELFTEST] (plan: pillars: {} searched in {} ms)", p.expanded(), String.format("%.1f", p.nanos() / 1e6));
            // speed once warmed up (the first searches include the JIT): the best of five, per step searched
            double best = Double.MAX_VALUE;
            for (int i = 0; i < 5; i++) {
                Plan q = plan(new BlockPos(fx0, gy, fz0 + 10), new BlockPos(fx0 + 150, gy, fz0 + 10));
                best = Math.min(best, q.nanos() / 1000.0 / Math.max(1, q.expanded()));
            }
            SelfTest.LOG.info("[SELFTEST] CALIBRATE search speed: {} µs a step searched (warm)", String.format("%.2f", best));
            check("plan: a step searched takes under 6 µs once warm (measured, see the CALIBRATE line; about 2.5 on a quiet machine)", best < 6, String.format("%.2f µs", best));
            // 0.17.6: a time limit of a few ms holds (checked every 64 steps): a sealed goal, a budget it can't use up
            BlockPos sealed = new BlockPos(fx0 + 75, gy + 40, fz0 + 10);
            Judge j = new Judge(new LiveTerrain(level, null), Traits.defaults());
            Plan t = new Planner(j).search(new Planner.Request(new BlockPos(fx0, gy, fz0 + 10), List.of(sealed), 0, Speeds.errand(), 1_000_000, 1.0, 2_000_000L));
            check("plan (0.17.6): a 2 ms time limit stops the search within about 2 ms", !t.reached() && t.why().equals("time limit") && t.nanos() < 3_000_000L,
                    summary(t));
        });
        calibrate(s);
        return s;
    }

    // --- calibration (part 3): her real speeds, with TLM's own movement ----------------------------------------------

    static com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid suwako;
    static final java.util.List<double[]> track = new java.util.ArrayList<>();

    static BlockPos walkTarget;
    static float walkSpeed;

    static void walkTo(double x, double y, double z, float speed) {
        walkTarget = new BlockPos((int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z));
        walkSpeed = speed;
        net.minecraft.world.entity.ai.behavior.BehaviorUtils.setWalkAndLookTargetMemories(suwako, walkTarget, speed, 0);
    }

    static void place(double x, double y, double z) {
        suwako.getBrain().eraseMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.WALK_TARGET);
        suwako.getNavigation().stop();
        suwako.moveTo(x + 0.5, y, z + 0.5, 0, 0);
        suwako.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        track.clear();
        walkTarget = null;
    }

    static boolean record(java.util.function.BooleanSupplier done) {
        track.add(new double[]{suwako.getX(), suwako.getY(), suwako.getZ()});
        if (walkTarget != null && !suwako.getBrain().hasMemoryValue(net.minecraft.world.entity.ai.memory.MemoryModuleType.WALK_TARGET)) {
            net.minecraft.world.entity.ai.behavior.BehaviorUtils.setWalkAndLookTargetMemories(suwako, walkTarget, walkSpeed, 0); // as errands do
        }
        if (track.size() % 40 == 0) SelfTest.LOG.info("[SELFTEST] (calibrate t={}: at {} {} {}, walk target {}, path {})", track.size(),
                String.format("%.2f", suwako.getX()), String.format("%.2f", suwako.getY()), String.format("%.2f", suwako.getZ()),
                suwako.getBrain().getMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.WALK_TARGET).map(w -> w.getTarget().currentBlockPosition().toShortString()).orElse("-"),
                suwako.getNavigation().getPath() == null ? "none" : suwako.getNavigation().getPath().getNodeCount() + " nodes, done " + suwako.getNavigation().isDone());
        return done.getAsBoolean();
    }

    /** Ticks between the first time {@code axis} (0 x, 1 y) passes {@code from} and the first time it passes {@code to}. */
    static int ticksBetween(int axis, double from, double to) {
        int a = -1, b = -1;
        boolean up = to > from;
        for (int i = 0; i < track.size(); i++) {
            double v = track.get(i)[axis];
            if (a < 0 && (up ? v >= from : v <= from)) a = i;
            if (b < 0 && (up ? v >= to : v <= to)) b = i;
        }
        return a < 0 || b < 0 ? -1 : b - a;
    }

    static void calibrate(ErrandSelfTest.Script s) {
        double[] walk = new double[2];
        s.then("calibrate: a maid for it", 40, () -> {
            suwako = ErrandSelfTest.aiMaid(new BlockPos(ax0, gy, lane(0)), "Suwako");
        }, () -> suwako.onGround(), () -> {});
        float[] speeds = {0.6F, 0.8F};
        for (int k = 0; k < 2; k++) {
            final int kk = k;
            s.then("calibrate: walking at " + speeds[k], 400, () -> {
                place(ax0, gy, lane(0));
                walkTo(ax0 + 52, gy, lane(0), speeds[kk]);
            }, () -> record(() -> suwako.getX() >= ax0 + 48), () -> {
                int t = ticksBetween(0, ax0 + 8, ax0 + 44);
                walk[kk] = t > 0 ? 36.0 / t : -1;
                double predicted = 1.0 / Speeds.walkTicks(Speeds.BASE_SPEED, speeds[kk]); // now the calibrated model
                SelfTest.LOG.info("[SELFTEST] CALIBRATE walking at {}: {} blocks a tick ({} a second); the costs say {}", speeds[kk],
                        String.format("%.4f", walk[kk]), String.format("%.2f", walk[kk] * 20), String.format("%.4f", predicted));
                check("calibrate: walking at " + speeds[kk] + " (measured, see the CALIBRATE line)", walk[kk] > 0, String.format("%.4f b/t", walk[kk]));
            });
        }
        s.then("calibrate: a jump onto a block and down", 400, () -> {
            place(ax0, gy, lane(2));
            walkTo(ax0 + 22, gy, lane(2), 0.6F);
        }, () -> record(() -> suwako.getX() >= ax0 + 20), () -> {
            int t = ticksBetween(0, ax0 + 5, ax0 + 17);
            double extra = t - 12 / walk[0];
            SelfTest.LOG.info("[SELFTEST] CALIBRATE jumping onto a block and stepping off: {} ticks for 12 blocks, {} more than walking them", t, String.format("%.1f", extra));
            check("calibrate: a jump (measured, see the CALIBRATE line)", t > 0, t + " ticks");
        });
        s.then("calibrate: up a ladder", 600, () -> {
            place(ax0 + 6, gy, lane(4));
            walkTo(ax0 + 12, gy + 6, lane(4), 0.6F);
        }, () -> record(() -> suwako.getY() >= gy + 6 && suwako.getX() >= ax0 + 10), () -> {
            int t = ticksBetween(1, gy + 0.5, gy + 5.5);
            SelfTest.LOG.info("[SELFTEST] CALIBRATE up a ladder: {} ticks for 5 blocks ({} a block)", t, t > 0 ? String.format("%.1f", t / 5.0) : "-");
            check("calibrate: up a ladder (measured, see the CALIBRATE line)", t > 0, t + " ticks");
        });
        s.then("calibrate: down a ladder", 600, () -> {
            place(ax0 + 11, gy + 6, lane(4));
            walkTo(ax0 + 5, gy, lane(4), 0.6F);
        }, () -> record(() -> suwako.getY() <= gy + 0.1 && suwako.getX() <= ax0 + 8), () -> {
            int t = ticksBetween(1, gy + 5.5, gy + 0.5);
            SelfTest.LOG.info("[SELFTEST] CALIBRATE down a ladder: {} ticks for 5 blocks ({} a block)", t, t > 0 ? String.format("%.1f", t / 5.0) : "-");
            check("calibrate: down a ladder (measured, see the CALIBRATE line)", t > 0, t + " ticks");
        });
        s.then("calibrate: done", 20, () -> {}, () -> true, () -> suwako.discard());
    }

    /** The stand-in current: due south at this speed, in the river's water. */
    static void current(double speed) {
        Currents.override = speed <= 0 ? null : (x, y, z, out) -> {
            if (x < rx0 || x > rx0 + 8 || z < rz0 || z > rz0 + 69) return false;
            out[0] = 0;
            out[1] = speed;
            return true;
        };
    }

    /** Where she gets into the water (z), or -1. */
    static int inAt(Plan p) {
        for (Step s : p.steps()) if (s.move() == Move.INTO_WATER) return s.z();
        return -1;
    }

    /** Where she climbs out of the water (z), or -1. */
    static int outAt(Plan p) {
        for (Step s : p.steps()) if (s.move() == Move.OUT_OF_WATER) return s.z();
        return -1;
    }
}
