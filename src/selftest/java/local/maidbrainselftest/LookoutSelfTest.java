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
        s.then("lookout: " + name, 1200, () -> {
            if (maid == null || !maid.isAlive()) maid = ErrandSelfTest.aiMaid(at(x, z), "Kasen");
            Errands.cancel(maid, true);
            maid.getNavigation().stop();
            BlockPos at = at(x, z);
            maid.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
            maid.setDeltaMovement(Vec3.ZERO);
            ticks = 0;
            planned = -1;
            String r = WorldTools.goTo(maid, place, "", 1);
            check("lookout: the walk " + name + " starts", r.startsWith("You're on your way"), r);
        }, () -> {
            ticks++;
            if (planned < 0 && maid.getNavigation().getPath() instanceof BrainPath bp && bp.plan.reached()) planned = bp.plan.cost();
            Errand e = Errands.get(maid);
            return e == null || e.step() == null || e.step().type() != Errand.Type.GO_TO;
        }, () -> {
            Errand e = Errands.get(maid);
            boolean arrived = e != null && e.step() != null && e.step().type() == Errand.Type.WAIT;
            Errands.cancel(maid, true);
            String line = String.format("lookout %s: arrived in %d ticks, her pathfinder said %.0f (%+.0f)%s", name, ticks, planned, ticks - planned,
                    play > 0 ? String.format("; in play %d, said %d (%+d)", play, PLAY_UP_PLANNED, play - PLAY_UP_PLANNED) : "");
            SelfTest.LOG.info("[SELFTEST] CALIBRATE {}", line);
            check("lookout: " + name + ": she arrives, with a whole plan", arrived && planned > 0, line);
            check("lookout: " + name + ": her time within 8 % of her pathfinder's (play's walk up was 26 % over before 0.24.7)",
                    planned > 0 && Math.abs(ticks - planned) <= Math.max(20, 0.08 * planned), line);
        });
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
            check("lookout: the stretch is pasted (" + columns.size() + " columns)", columns.size() == w * d && w > 0,
                    "the ground at Lookout Point: " + at(-39, 24).toShortString() + " (expected y " + ty(80) + ")");
        });
        walk(s, "up from home to Lookout Point", 39, 0, "lookout point", PLAY_UP);
        walk(s, "down from Lookout Point to home", -37, 23, "lookout home", 0);
        s.then("lookout: done", 1, () -> {}, () -> true, () -> {
            if (maid != null) maid.discard();
            maid = null;
        });
    }
}
