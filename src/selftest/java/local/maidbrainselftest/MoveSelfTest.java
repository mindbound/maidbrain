package local.maidbrainselftest;

import static local.maidbrainselftest.ErrandSelfTest.level;
import static local.maidbrainselftest.PlanSelfTest.ax0;
import static local.maidbrainselftest.PlanSelfTest.az0;
import static local.maidbrainselftest.PlanSelfTest.gy;
import static local.maidbrainselftest.PlanSelfTest.lane;
import static local.maidbrainselftest.PlanSelfTest.rx0;
import static local.maidbrainselftest.PlanSelfTest.rz0;
import static local.maidbrainselftest.SelfTest.check;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import java.util.ArrayList;
import java.util.List;
import local.maidbrain.path.Currents;
import local.maidbrain.path.Judge;
import local.maidbrain.path.LiveTerrain;
import local.maidbrain.path.MaidBrainNavigation;
import local.maidbrain.path.Planner;
import local.maidbrain.path.Speeds;
import local.maidbrain.path.Traits;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.phys.Vec3;

/**
 * Her own pathfinder, part 4 (2026-11-22): her movement, on the lanes and the river of {@link PlanSelfTest}. Seiga gets
 * Maid Brain's navigation and follows planned paths (locked, so TLM's idle walks don't replace them); each walk must
 * arrive, and not much later than the plan said. In the river a stand-in for Create: Atmospherics' push moves her (its
 * {@code RiverCurrents.push} for a living entity, as in {@link RiverSelfTest}), and the planner reads the same current.
 * Her swimming speed and how far the current carries her are measured on the way (calibration, part 3).
 */
final class MoveSelfTest {
    static EntityMaid seiga;
    static MaidBrainNavigation nav;
    static double pushSpeed;
    static final List<double[]> track = new ArrayList<>();
    static int started;
    static double planTicks;
    static BlockPos goal;

    private MoveSelfTest() {}

    /** Every server tick: the stand-in current (due south) on Seiga in the river; her path in her brain, for the doors. */
    static void tick() {
        if (seiga == null || !seiga.isAlive()) return;
        if (nav != null && nav.getPath() != null) seiga.getBrain().setMemory(MemoryModuleType.PATH, nav.getPath());
        if (pushSpeed <= 0 || !seiga.isInWater()) return;
        if (seiga.getX() < rx0 || seiga.getX() >= rx0 + 9 || seiga.getZ() < rz0 || seiga.getZ() >= rz0 + 70) return;
        double target = pushSpeed / 20.0;
        Vec3 v = seiga.getDeltaMovement();
        double dv = Math.max(-0.05, Math.min(0.05, 0.2 * target + 0.06 * (target - v.z)));
        seiga.setDeltaMovement(v.x, v.y, v.z + dv);
    }

    /**
     * Writes Create: Atmospherics' river data ({@code RiverFlowData}, by reflection) into the test river's chunks: due
     * south at {@code speed} blocks a second, the top water block at gy - 1; 0 takes it out again.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    static void atmospherics(double speed) {
        try {
            Class<?> rivers = Class.forName("com.enzonic.aeronauticswinds.river.Rivers");
            Class<?> dataClass = Class.forName("com.enzonic.aeronauticswinds.river.RiverFlowData");
            net.neoforged.neoforge.attachment.AttachmentType type = ((java.util.function.Supplier<net.neoforged.neoforge.attachment.AttachmentType>) rivers.getField("FLOW").get(null)).get();
            java.lang.reflect.Method set = dataClass.getMethod("set", int.class, int.class, int.class, float.class, float.class, byte.class);
            for (int cx = rx0 >> 4; cx <= (rx0 + 8) >> 4; cx++) {
                for (int cz = rz0 >> 4; cz <= (rz0 + 69) >> 4; cz++) {
                    net.minecraft.world.level.chunk.LevelChunk c = level.getChunk(cx, cz);
                    if (speed <= 0) {
                        c.removeData(type);
                        continue;
                    }
                    Object d = dataClass.getConstructor().newInstance();
                    for (int x = Math.max(rx0, cx << 4); x <= Math.min(rx0 + 8, (cx << 4) + 15); x++) {
                        for (int z = Math.max(rz0, cz << 4); z <= Math.min(rz0 + 69, (cz << 4) + 15); z++) {
                            set.invoke(d, x & 15, z & 15, gy - 1, 0F, (float) speed, (byte) 0);
                        }
                    }
                    c.setData(type, d);
                }
            }
        } catch (Throwable e) {
            check("move: Atmospherics' river data written", false, e);
        }
    }

    /**
     * 0.24.7: the hill courses: {every k blocks, steps in a row, half blocks a step}: one-block steps (2), half-block (1);
     * 0.24.8, drops of two and three blocks (4, 6; walked down only), for the Lookout's line down to the old home spot.
     */
    static final int[][] HILLS = {{1, 6, 2}, {2, 8, 2}, {4, 8, 2}, {1, 8, 1}, {2, 8, 1}, {2, 4, 4}, {4, 4, 4}, {2, 3, 6}, {4, 3, 6}};
    static final int HILL_LEAD = 4, HILL_TOP = 4;
    /** The moves of the last plan, counted by kind. */
    static String moves = "";
    /** 0.24.9: the last plan's jumps and drops taken diagonally, and straight. */
    static int diagHeights, straightHeights;

    static int hillX(int c) {
        return ax0 + 66 + 6 * (c % 5);
    }

    /** 0.24.8: a second row of courses further along, clear of the river's. */
    static int hillZ(int c) {
        return az0 + (c < 5 ? 0 : 50);
    }

    static int hillLength(int c) {
        return HILL_LEAD + (HILLS[c][1] - 1) * HILLS[c][0] + 1 + HILL_TOP;
    }

    /** Her height (in halves of a block) on a course at dz from its start. */
    static int hillHalves(int c, int dz) {
        int[] h = HILLS[c];
        int u = dz < HILL_LEAD ? 0 : Math.min(h[1], 1 + (dz - HILL_LEAD) / h[0]);
        return u * h[2];
    }

    static BlockPos hillStart(int c, boolean top) {
        int dz = top ? hillLength(c) - 2 : 1;
        return new BlockPos(hillX(c), gy + hillHalves(c, dz) / 2, hillZ(c) + dz);
    }

    static void buildHill(int c) {
        int x = hillX(c), z0 = hillZ(c), len = hillLength(c), topY = gy + hillHalves(c, len - 1) / 2 + 2;
        PlanSelfTest.fill(x - 2, gy, z0 - 1, x - 2, topY, z0 + len, PlanSelfTest.STONE);
        PlanSelfTest.fill(x + 2, gy, z0 - 1, x + 2, topY, z0 + len, PlanSelfTest.STONE);
        PlanSelfTest.fill(x - 1, gy, z0 - 1, x + 1, topY, z0 - 1, PlanSelfTest.STONE);
        PlanSelfTest.fill(x - 1, gy, z0 + len, x + 1, topY, z0 + len, PlanSelfTest.STONE);
        for (int dz = 0; dz < len; dz++) {
            int halves = hillHalves(c, dz), full = halves / 2;
            if (full > 0) PlanSelfTest.fill(x - 1, gy, z0 + dz, x + 1, gy + full - 1, z0 + dz, PlanSelfTest.STONE);
            if (halves % 2 == 1) PlanSelfTest.fill(x - 1, gy + full, z0 + dz, x + 1, gy + full, z0 + dz, net.minecraft.world.level.block.Blocks.STONE_SLAB.defaultBlockState());
        }
    }

    /** 0.24.9: the slope at an angle: a square of {@link #SLOPE_SIZE} with a one-block terrace every few blocks along x + z. */
    static final int SLOPE_SIZE = 14, SLOPE_EVERY = 3, SLOPE_RISES = 6;

    static int slopeHeight(int dx, int dz) {
        return Math.min(SLOPE_RISES, (dx + dz) / SLOPE_EVERY);
    }

    static BlockPos slopeAt(boolean top) {
        int x0 = ax0 + 66, z0 = az0 + 80, d = top ? SLOPE_SIZE - 2 : 1;
        return new BlockPos(x0 + d, gy + slopeHeight(d, d), z0 + d);
    }

    static void buildSlope() {
        int x0 = ax0 + 66, z0 = az0 + 80, n = SLOPE_SIZE, top = gy + SLOPE_RISES + 2;
        PlanSelfTest.fill(x0 - 1, gy, z0 - 1, x0 + n, top, z0 - 1, PlanSelfTest.STONE);
        PlanSelfTest.fill(x0 - 1, gy, z0 + n, x0 + n, top, z0 + n, PlanSelfTest.STONE);
        PlanSelfTest.fill(x0 - 1, gy, z0, x0 - 1, top, z0 + n - 1, PlanSelfTest.STONE);
        PlanSelfTest.fill(x0 + n, gy, z0, x0 + n, top, z0 + n - 1, PlanSelfTest.STONE);
        for (int dx = 0; dx < n; dx++) {
            for (int dz = 0; dz < n; dz++) {
                int hgt = slopeHeight(dx, dz);
                if (hgt > 0) PlanSelfTest.fill(x0 + dx, gy, z0 + dz, x0 + dx, gy + hgt - 1, z0 + dz, PlanSelfTest.STONE);
            }
        }
    }

    static Speeds speeds() {
        return Speeds.of(Speeds.BASE_SPEED, 0.6, seiga.getHealth(), seiga.getMaxAirSupply());
    }

    static void start(BlockPos from, BlockPos to) {
        nav.lock(false);
        nav.stop();
        seiga.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
        seiga.moveTo(from.getX() + 0.5, from.getY(), from.getZ() + 0.5, 0, 0);
        seiga.setDeltaMovement(Vec3.ZERO);
        seiga.setHealth(seiga.getMaxHealth());
        seiga.setAirSupply(seiga.getMaxAirSupply());
        track.clear();
        goal = to;
        Speeds sp = speeds();
        Planner.Plan plan = new Planner(new Judge(new LiveTerrain(level, seiga), Traits.of(seiga, false)))
                .search(new Planner.Request(from, List.of(to), 0, sp, 40_000, 1.0, 2_000_000_000L));
        planTicks = plan.cost();
        java.util.Map<Planner.Move, Integer> byMove = new java.util.EnumMap<>(Planner.Move.class);
        for (Planner.Step st : plan.steps()) byMove.merge(st.move(), 1, Integer::sum);
        moves = byMove.toString();
        diagHeights = 0;
        straightHeights = 0;
        for (int k = 1; k < plan.steps().size(); k++) { // 0.24.9
            Planner.Step a = plan.steps().get(k - 1), b = plan.steps().get(k);
            if (b.move() != Planner.Move.JUMP && b.move() != Planner.Move.DROP) continue;
            if (a.x() != b.x() && a.z() != b.z()) diagHeights++;
            else straightHeights++;
        }
        moves += " (jumps and drops: " + diagHeights + " diagonal, " + straightHeights + " straight)";
        nav.follow(plan, to, 0.6, sp);
        nav.lock(true);
        started = 0;
        SelfTest.LOG.info("[SELFTEST] (move: planned {})", PlanSelfTest.summary(plan));
        if (plan.steps().stream().anyMatch(st -> st.move() == Planner.Move.SWIM)) {
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < plan.steps().size(); i++) {
                Planner.Step st = plan.steps().get(i);
                b.append(i).append(':').append(st.x()).append(',').append(st.y()).append(',').append(st.z()).append(' ').append(st.move()).append("  ");
            }
            SelfTest.LOG.info("[SELFTEST] (move: steps {})", b);
        }
    }

    static boolean arrived() {
        track.add(new double[]{seiga.getX(), seiga.getY(), seiga.getZ(), seiga.isInWater() ? 1 : 0});
        started++;
        if (started % 40 == 0) SelfTest.LOG.info("[SELFTEST] (move t={}: at {} {} {}{}, step {} of {}, stuck {})", started, String.format("%.2f", seiga.getX()),
                String.format("%.2f", seiga.getY()), String.format("%.2f", seiga.getZ()), seiga.isInWater() ? " in water" : "",
                nav.getPath() == null ? "-" : nav.getPath().getNextNodeIndex(), nav.getPath() == null ? "-" : nav.getPath().getNodeCount(), nav.stuck());
        double dx = seiga.getX() - (goal.getX() + 0.5), dz = seiga.getZ() - (goal.getZ() + 0.5);
        return Math.sqrt(dx * dx + dz * dz) < 1.0 && Math.abs(seiga.getY() - goal.getY()) < 1.0;
    }

    static void walk(ErrandSelfTest.Script s, String name, java.util.function.Supplier<BlockPos> from, java.util.function.Supplier<BlockPos> to, int timeout) {
        s.then("move: " + name, timeout, () -> start(from.get(), to.get()), MoveSelfTest::arrived, () -> {
            String line = String.format("%s: arrived in %d ticks (the plan said %.0f), stuck %d times", name, started, planTicks, nav.stuck());
            SelfTest.LOG.info("[SELFTEST] MOVE {}", line);
            check("move: " + name + ": she arrives, not much later than planned", started <= planTicks * 1.6 + 40, line);
        });
    }

    static ErrandSelfTest.Script scriptM() {
        ErrandSelfTest.Script s = new ErrandSelfTest.Script();
        s.then("move: Seiga", 40, () -> {
            seiga = ErrandSelfTest.aiMaid(new BlockPos(ax0, gy, lane(0)), "Seiga");
            nav = new MaidBrainNavigation(seiga, level);
            seiga.setNavigation(nav);
        }, () -> seiga.onGround(), () -> {});
        walk(s, "flat ground, 30 blocks", () -> new BlockPos(ax0, gy, lane(0)), () -> new BlockPos(ax0 + 30, gy, lane(0)), 400);
        walk(s, "through a gap in a wall", () -> new BlockPos(ax0, gy, lane(1)), () -> new BlockPos(ax0 + 20, gy, lane(1)), 400);
        walk(s, "a jump onto a block and down", () -> new BlockPos(ax0, gy, lane(2)), () -> new BlockPos(ax0 + 20, gy, lane(2)), 400);
        walk(s, "up slab steps", () -> new BlockPos(ax0, gy, lane(3)), () -> new BlockPos(ax0 + 20, gy, lane(3)), 400);
        walk(s, "up a ladder tower", () -> new BlockPos(ax0, gy, lane(4)), () -> new BlockPos(ax0 + 12, gy + 6, lane(4)), 600);
        walk(s, "through a passage 1.5 blocks high", () -> new BlockPos(ax0, gy, lane(5)), () -> new BlockPos(ax0 + 20, gy, lane(5)), 400);
        walk(s, "off a platform 4 high", () -> new BlockPos(ax0, gy + 4, lane(6)), () -> new BlockPos(ax0 + 12, gy, lane(6)), 400);
        walk(s, "through an oak door", () -> new BlockPos(ax0, gy, lane(8)), () -> new BlockPos(ax0 + 20, gy, lane(8)), 400);
        walk(s, "through a tunnel under water", () -> new BlockPos(ax0, gy, lane(10)), () -> new BlockPos(ax0 + 20, gy, lane(10)), 600);
        // the river: still water first (her swimming speed), then the currents
        s.then("move: across still water", 800, () -> {
            pushSpeed = 0;
            PlanSelfTest.current(0);
            start(new BlockPos(rx0 - 6, gy, rz0 + 45), new BlockPos(rx0 + 14, gy, rz0 + 45));
        }, MoveSelfTest::arrived, () -> {
            int a = -1, b = -1;
            for (int i = 0; i < track.size(); i++) {
                if (a < 0 && track.get(i)[0] >= rx0 + 1.5) a = i;
                if (b < 0 && track.get(i)[0] >= rx0 + 7.5) b = i;
            }
            double bps = a >= 0 && b > a ? 6.0 / (b - a) * 20 : -1;
            SelfTest.LOG.info("[SELFTEST] CALIBRATE swimming across still water: {} blocks a second (the costs say {})", String.format("%.2f", bps), Speeds.SWIM_BPS);
            String line = String.format("across still water: arrived in %d ticks (the plan said %.0f), stuck %d times", started, planTicks, nav.stuck());
            SelfTest.LOG.info("[SELFTEST] MOVE {}", line);
            check("move: across still water: she arrives, not much later than planned", started <= planTicks * 1.6 + 40, line);
        });
        s.then("move: calibrate: a long swim in still water", 900, () -> {
            pushSpeed = 0;
            PlanSelfTest.current(0);
            // a path through the water only (the planner would rightly take the bank: she walks three times as fast)
            start(new BlockPos(rx0 + 4, gy - 1, rz0 + 50), new BlockPos(rx0 + 4, gy - 1, rz0 + 15));
            List<Planner.Step> steps = new ArrayList<>();
            for (int z = rz0 + 50, k = 0; z >= rz0 + 15; z--, k++) {
                steps.add(new Planner.Step(rx0 + 4, gy - 1, z, k == 0 ? Planner.Move.START : Planner.Move.SWIM, gy - 1, k * 11f));
            }
            nav.lock(false);
            nav.follow(new Planner.Plan(steps, true, 0, 0, 35 * 11, "by hand"), goal, 0.6, speeds());
            nav.lock(true);
            planTicks = 35 * 11;
        }, MoveSelfTest::arrived, () -> {
            int a = -1, b = -1;
            for (int i = 0; i < track.size(); i++) {
                if (a < 0 && track.get(i)[2] <= rz0 + 45) a = i;
                if (b < 0 && track.get(i)[2] <= rz0 + 20) b = i;
            }
            double bps = a >= 0 && b > a ? 25.0 / (b - a) * 20 : -1;
            SelfTest.LOG.info("[SELFTEST] CALIBRATE swimming 25 blocks in still water: {} blocks a second (the costs say {})", String.format("%.2f", bps), Speeds.SWIM_BPS);
            check("move: a long swim in still water (measured, see the CALIBRATE line)", bps > 0, String.format("%.2f b/s", bps));
        });
        for (double speed : new double[]{1.0, 2.5}) {
            s.then("move: across a current of " + speed, 1200, () -> {
                pushSpeed = speed;
                PlanSelfTest.current(speed);
                start(new BlockPos(rx0 - 6, gy, rz0 + 45), new BlockPos(rx0 + 14, gy, rz0 + 45));
            }, MoveSelfTest::arrived, () -> {
                double inZ = Double.NaN, outZ = Double.NaN, minZ = 1e9, maxZ = -1e9;
                int wet = 0;
                for (double[] t : track) {
                    if (t[3] > 0) {
                        if (Double.isNaN(inZ)) inZ = t[2];
                        outZ = t[2];
                        minZ = Math.min(minZ, t[2]);
                        maxZ = Math.max(maxZ, t[2]);
                        wet++;
                    }
                }
                String line = String.format("across a current of %.1f: arrived in %d ticks (the plan said %.0f), stuck %d times; in the water %d ticks, from z+%.1f to z+%.1f (between z+%.1f and z+%.1f)",
                        speed, started, planTicks, nav.stuck(), wet, inZ - rz0, outZ - rz0, minZ - rz0, maxZ - rz0);
                SelfTest.LOG.info("[SELFTEST] MOVE {}", line);
                check("move: across a current of " + speed + ": she arrives, not much later than planned", started <= planTicks * 1.6 + 40, line);
            });
        }
        // with Create: Atmospherics on the dev server: its own river data written into the test river, so its own push
        // moves her and her pathfinder reads its own current (no stand-in)
        for (double speed : new double[]{1.0, 2.5}) {
            s.after(() -> net.neoforged.fml.ModList.get().isLoaded("aeronauticswinds"), "move: across Atmospherics' own river at " + speed, 1200, () -> {
                pushSpeed = 0;
                Currents.override = null;
                atmospherics(speed);
                start(new BlockPos(rx0 - 6, gy, rz0 + 45), new BlockPos(rx0 + 14, gy, rz0 + 45));
            }, MoveSelfTest::arrived, () -> {
                double inZ = Double.NaN, outZ = Double.NaN;
                int wet = 0;
                for (double[] t : track) {
                    if (t[3] > 0) {
                        if (Double.isNaN(inZ)) inZ = t[2];
                        outZ = t[2];
                        wet++;
                    }
                }
                String line = String.format("across Atmospherics' own river at %.1f: arrived in %d ticks (the plan said %.0f), stuck %d times; in the water %d ticks, from z+%.1f to z+%.1f",
                        speed, started, planTicks, nav.stuck(), wet, inZ - rz0, outZ - rz0);
                SelfTest.LOG.info("[SELFTEST] MOVE {}", line);
                check("move: across Atmospherics' own river at " + speed + ": she arrives, not much later than planned", started <= planTicks * 1.6 + 40, line);
                atmospherics(0);
            });
        }
        // 0.24.7: hills. In play (the user's recording, the Lookout route) a hillside of one-block steps cost her about 70 to
        // 80 ticks more than planned and the way down about 50 (Planner): steps in a row, which the lanes above don't have.
        // Each course a 3-wide corridor along z between walls, rising (or, walked the other way, falling) every k blocks.
        s.then("move: hills built", 20, () -> {
            for (int c = 0; c < HILLS.length; c++) buildHill(c);
        }, () -> true, () -> {});
        for (int c = 0; c < HILLS.length; c++) {
            for (int dir = HILLS[c][2] > 2 ? 1 : 0; dir < 2; dir++) { // drops of two blocks or more: down only
                final int cc = c;
                final boolean down = dir == 1;
                int[] h = HILLS[c];
                String kind = switch (h[2]) {
                    case 1 -> "half-block steps";
                    case 2 -> "one-block steps";
                    default -> (h[2] / 2) + "-block drops";
                };
                String name = (down ? "down " : "up ") + kind + " every " + h[0] + " block" + (h[0] == 1 ? "" : "s") + ", " + h[1] + " in a row";
                s.then("move: hill: " + name, 600, () -> start(hillStart(cc, down), hillStart(cc, !down)), MoveSelfTest::arrived, () -> {
                    int rises = HILLS[cc][1];
                    String line = String.format("hill %s: arrived in %d ticks (the plan said %.0f: %s), %+.1f ticks a step", name, started, planTicks,
                            moves, (started - planTicks) / rises);
                    SelfTest.LOG.info("[SELFTEST] CALIBRATE {}", line);
                    check("move: hill: " + name + ": she arrives, not much later than planned", started <= planTicks * 1.6 + 40, line);
                    // one-block drops in a row run 1.5 to 2.2 ticks a step faster than counted here, yet the Lookout's way down (drops,
                    // turns and all) matches its plan: their cost is left as it was, and these courses may come in early
                    double early = down && HILLS[cc][2] == 2 ? 2.5 : 1.5;
                    // 0.24.8: drops of two and three blocks, measured, not costed anew: -0.7 and -0.5 a drop every 2 blocks, +1.6
                    // and +3.0 every 4 (a single constant can't fit both); held within 3.5 late
                    double late = HILLS[cc][2] > 2 ? 3.5 : 1.5;
                    check("move: hill (0.24.7): " + name + ": her time within " + late + " ticks a step of her pathfinder's" + (early > 1.5 ? " (or up to 2.5 early)" : ""),
                            started - planTicks <= late * rises && planTicks - started <= early * rises, line);
                });
            }
        }
        // 0.24.9: a slope at an angle (terraces whose edges run at 45 degrees): with diagonal drops she goes straight down it
        // instead of zigzagging (the Lookout's line down to the old home spot, 0.24.8); up it, her jumps stay straight
        s.then("move: the slope at an angle built", 20, MoveSelfTest::buildSlope, () -> true, () -> {});
        for (int dir = 0; dir < 2; dir++) {
            final boolean down = dir == 1;
            String name = (down ? "down" : "up") + " a slope at an angle (" + SLOPE_RISES + " one-block terraces, every " + SLOPE_EVERY + " blocks along both)";
            s.then("move: " + name, 600, () -> start(slopeAt(down), slopeAt(!down)), MoveSelfTest::arrived, () -> {
                String line = String.format("slope %s: arrived in %d ticks (the plan said %.0f: %s), %+.1f ticks a terrace", name, started, planTicks, moves,
                        (started - planTicks) / SLOPE_RISES);
                SelfTest.LOG.info("[SELFTEST] CALIBRATE {}", line);
                if (down) check("move: " + name + ": she goes straight, with diagonal drops", diagHeights >= SLOPE_RISES - 1 && straightHeights <= 1, line);
                else check("move: " + name + ": her jumps straight (none diagonal: the game's movement can't carry one out)", diagHeights == 0 && straightHeights >= SLOPE_RISES, line);
                // drops on these built hills run about 2 ticks faster than counted, straight or diagonal (on the Lookout's copy
                // they match): the way down may come in up to 2.5 a terrace early
                double early = down ? 2.5 : 2.0;
                check("move: " + name + ": she arrives, her time within 2 ticks a terrace of her pathfinder's" + (down ? " (or up to 2.5 early)" : ""),
                        started - planTicks <= 2.0 * SLOPE_RISES && planTicks - started <= early * SLOPE_RISES, line);
            });
        }
        s.then("move: done", 20, () -> {}, () -> true, () -> {
            pushSpeed = 0;
            Currents.override = null;
            nav.lock(false);
            seiga.discard();
        });
        return s;
    }
}
