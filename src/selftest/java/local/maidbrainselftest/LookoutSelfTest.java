package local.maidbrainselftest;

import static local.maidbrainselftest.ErrandSelfTest.level;
import static local.maidbrainselftest.ErrandSelfTest.owner;
import static local.maidbrainselftest.ErrandSelfTest.server;
import static local.maidbrainselftest.SelfTest.check;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.GZIPInputStream;
import local.maidbrain.path.BrainPath;
import local.maidbrain.world.Errand;
import local.maidbrain.world.Errands;
import local.maidbrain.world.Places;
import local.maidbrain.world.WorldTools;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * 0.24.7: the Lookout routine's hillside in the user's own world. In play (the user's recording of 0.24.5, Planner's
 * reading) the walk up from home to Lookout Point took 391 ticks against her pathfinder's 311, and 69 to 80 more than
 * planned from four starts; the walk down to her master 45 to 51 more. This script pastes that stretch ("New World",
 * x -48..48, z -12..32, from y 58; other mods' blocks as vanilla stand-ins, made by {@code tools/world_export/
 * export_lookout.py}) beside {@link RouteSelfTest}'s and sends a maid up and down on errands, as in play, logging her
 * time against her pathfinder's whole plan (CALIBRATE lines). Runs at the end of script R ("route" and "path").
 */
final class LookoutSelfTest {
    static final int X0 = -48, Z0 = -12, Y0 = 58;
    /** In play, the walk up (Planner's reading of the recording, 2026-12-01): ticks, and her pathfinder's estimate. */
    static final int PLAY_UP = 391, PLAY_UP_PLANNED = 311;
    static int lx, lz, yb, w, d, pasted, ticks;
    static double planned;
    static List<BlockState> palette;
    static List<String> columns;
    static EntityMaid maid;
    /** 0.24.8: her first whole plan's steps and where she was each tick, to see where a walk loses time. */
    static List<local.maidbrain.path.Planner.Step> planSteps = List.of();
    static final List<Vec3> track = new ArrayList<>();

    private LookoutSelfTest() {}

    static void forceChunks(int bx, int bz) {
        lx = bx + 456;
        lz = bz - 168;
        for (int cx = lx >> 4; cx <= (lx + 100) >> 4; cx++) {
            for (int cz = lz >> 4; cz <= (lz + 48) >> 4; cz++) level.setChunkForced(cx, cz, true);
        }
    }

    static int tx(int x) {
        return x - X0 + lx;
    }

    static int tz(int z) {
        return z - Z0 + lz;
    }

    static int ty(int y) {
        return y - Y0 + yb;
    }

    static void load() throws Exception {
        try (var in = LookoutSelfTest.class.getResourceAsStream("/maidbrainselftest/lookout-new-world.txt.gz");
             BufferedReader r = new BufferedReader(new InputStreamReader(new GZIPInputStream(in), StandardCharsets.UTF_8))) {
            String[] head = r.readLine().split(" ");
            w = Integer.parseInt(head[5]);
            d = Integer.parseInt(head[6]);
            int n = Integer.parseInt(r.readLine().trim());
            palette = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                palette.add(BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), r.readLine().trim(), false).blockState());
            }
            columns = new ArrayList<>(w * d);
            String line;
            while ((line = r.readLine()) != null && !line.startsWith("FLOWS")) columns.add(line);
        }
    }

    /** Pastes the next columns; true when all are in. */
    static boolean paste(int perTick) {
        int end = Math.min(columns.size(), pasted + perTick);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int c = pasted; c < end; c++) {
            int x = X0 + c / d, z = Z0 + c % d;
            int y = Y0;
            String col = columns.get(c);
            if (!col.isEmpty()) {
                for (String run : col.split(",")) {
                    int star = run.indexOf('*');
                    int idx = Integer.parseInt(star < 0 ? run : run.substring(0, star));
                    int count = star < 0 ? 1 : Integer.parseInt(run.substring(star + 1));
                    BlockState s = palette.get(idx);
                    for (int k = 0; k < count; k++, y++) {
                        p.set(tx(x), ty(y), tz(z));
                        if (level.getBlockState(p) != s) level.setBlock(p, s, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                    }
                }
            }
            for (; y <= 95; y++) {
                p.set(tx(x), ty(y), tz(z));
                if (!level.getBlockState(p).isAir()) level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }
        pasted = end;
        return pasted >= columns.size();
    }

    /** The test world's block her feet are in on the ground of the user's world's column x, z. */
    static BlockPos at(int x, int z) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(tx(x), ty(95), tz(z));
        while (p.getY() > yb && level.getBlockState(p).getCollisionShape(level, p).isEmpty()) p.move(0, -1, 0);
        return new BlockPos(tx(x), p.getY() + 1, tz(z));
    }

    static void mark(String name, int x, int y, int z) {
        Places.get(server).mark(owner, new Places.Place(name, "minecraft:overworld", new BlockPos(tx(x), ty(y), tz(z)), "", "test", 1));
    }

    /**
     * A walk on an errand (Go to, as the routine's step), from the user's world's x, z to a place: her ticks to arrival
     * (within the errand's 2.5 blocks) against the first whole plan of her pathfinder.
     */
    static void walk(ErrandSelfTest.Script s, String name, int x, int z, String place, int play) {
        walk(s, name, x, z, place, play, true);
    }

    /** ... {@code held}: whether her time is held to her pathfinder's (8 %) or only logged. */
    static void walk(ErrandSelfTest.Script s, String name, int x, int z, String place, int play, boolean held) {
        s.then("lookout: " + name, 1200, () -> {
            if (maid == null || !maid.isAlive()) maid = ErrandSelfTest.aiMaid(at(x, z), "Kasen");
            Errands.cancel(maid, true);
            maid.getNavigation().stop();
            BlockPos at = at(x, z);
            maid.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
            maid.setDeltaMovement(Vec3.ZERO);
            ticks = 0;
            planned = -1;
            planSteps = List.of();
            track.clear();
            String r = WorldTools.goTo(maid, place, "", 1);
            check("lookout: the walk " + name + " starts", r.startsWith("You're on your way"), r);
        }, () -> {
            ticks++;
            track.add(maid.position());
            if (planned < 0 && maid.getNavigation().getPath() instanceof BrainPath bp && bp.plan.reached()) {
                planned = bp.plan.cost();
                planSteps = bp.plan.steps();
            }
            Errand e = Errands.get(maid);
            return e == null || e.step() == null || e.step().type() != Errand.Type.GO_TO;
        }, () -> {
            Errand e = Errands.get(maid);
            boolean arrived = e != null && e.step() != null && e.step().type() == Errand.Type.WAIT;
            Errands.cancel(maid, true);
            String line = String.format("lookout %s: arrived in %d ticks, her pathfinder said %.0f (%+.0f)%s", name, ticks, planned, ticks - planned,
                    play > 0 ? String.format("; in play %d, said %d (%+d)", play, PLAY_UP_PLANNED, play - PLAY_UP_PLANNED) : "");
            SelfTest.LOG.info("[SELFTEST] CALIBRATE {}", line);
            where(name);
            check("lookout: " + name + ": she arrives, with a whole plan", arrived && planned > 0, line);
            if (held) {
                check("lookout: " + name + ": her time within 8 % of her pathfinder's (play's walk up was 26 % over before 0.24.7)",
                        planned > 0 && Math.abs(ticks - planned) <= Math.max(20, 0.08 * planned), line);
            }
        });
    }

    /**
     * 0.24.8: where along her first whole plan the walk lost time: the tick she first came within 0.8 blocks (sideways,
     * 1.2 in height) of each step, after the step before, against the plan's own ticks, in stretches of six steps.
     */
    static void where(String name) {
        if (planSteps.isEmpty()) return;
        int n = planSteps.size();
        int[] at = new int[n];
        int from = 0;
        for (int i = 0; i < n; i++) {
            var st = planSteps.get(i);
            double cx = st.x() + 0.5, cz = st.z() + 0.5, fy = st.feet();
            at[i] = -1;
            for (int t = from; t < track.size(); t++) {
                Vec3 p = track.get(t);
                if (Math.hypot(p.x - cx, p.z - cz) <= 0.8 && Math.abs(p.y - fy) <= 1.2) {
                    at[i] = t;
                    from = t;
                    break;
                }
            }
        }
        StringBuilder sb = new StringBuilder("lookout " + name + ", by stretch (user's world x z y, planned ticks, actual, moves):");
        int prev = 0;
        for (int i = 6; i < n + 5; i += 6) {
            int k = Math.min(i, n - 1);
            if (at[k] < 0 || at[prev] < 0) continue;
            var a = planSteps.get(prev);
            java.util.Map<String, Integer> mv = new java.util.TreeMap<>();
            double drop = 0;
            for (int j = prev + 1; j <= k; j++) {
                mv.merge(planSteps.get(j).move().name(), 1, Integer::sum);
                drop = Math.max(drop, planSteps.get(j - 1).feet() - planSteps.get(j).feet());
            }
            sb.append(String.format("%n  %d %d %d: %.0f, %d%s %s (largest drop %.1f)", a.x() - lx + X0, a.z() - lz + Z0, a.y() - yb + Y0,
                    planSteps.get(k).ticks() - a.ticks(), at[k] - at[prev], at[k] - at[prev] - (planSteps.get(k).ticks() - a.ticks()) > 6 ? " <--" : "", mv, drop));
            prev = k;
            if (k == n - 1) break;
        }
        SelfTest.LOG.info("[SELFTEST] CALIBRATE {}", sb);
    }

    /** Adds the paste and the walks to script R. */
    static void add(ErrandSelfTest.Script s) {
        s.then("lookout: the Lookout stretch of the user's world pasted", 400, () -> {
            yb = ErrandSelfTest.y(lx - 8, lz - 8) - 1; // the flat world's grass
            try {
                load();
            } catch (Exception e) {
                check("lookout: the terrain file loads", false, e);
                columns = List.of();
            }
            pasted = 0;
        }, () -> paste(1500), () -> {
            mark("lookout point", -39, 80, 24);
            mark("lookout home", 39, 65, 0);
            mark("lookout old home", 24, 66, -8);
            check("lookout: the stretch is pasted (" + columns.size() + " columns)", columns.size() == w * d && w > 0,
                    "the ground at Lookout Point: " + at(-39, 24).toShortString() + " (expected y " + ty(80) + ")");
        });
        walk(s, "up from home to Lookout Point", 39, 0, "lookout point", PLAY_UP);
        walk(s, "down from Lookout Point to home", -37, 23, "lookout home", 0);
        // 0.24.8: Planner's open one: in play the walks down to the master at the old home spot were 45 to 51 ticks over;
        // here about 38 (264 planned, 302 taken), lost where the line down mixed diagonal steps with drops (the stretch
        // log). 0.24.9: with diagonal drops 255 against 257, held as the others
        walk(s, "down from Lookout Point to the old home spot", -37, 23, "lookout old home", 0);
        s.then("lookout: done", 1, () -> {}, () -> true, () -> {
            if (maid != null) maid.discard();
            maid = null;
        });
    }
}
