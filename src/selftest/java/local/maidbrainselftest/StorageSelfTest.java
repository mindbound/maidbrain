package local.maidbrainselftest;

import static local.maidbrainselftest.ErrandSelfTest.level;

import java.util.List;
import local.maidbrain.path.Judge;
import local.maidbrain.path.LiveTerrain;
import local.maidbrain.path.Planner;
import local.maidbrain.path.Speeds;
import local.maidbrain.path.Traits;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Diagnosis (2026-11-24, not part of the regular run; only.txt "storage"): the user's storage room in "New World", a
 * ring of bricks one block high (x 43..47, z 15..19, a gap at (45, 15)) round two double chests facing each other, built
 * here block for block (user x, z map to ox + x - 38, oz + z - 11; user y 66 to the floor level). Plans to each chest
 * from outside and inside, at accuracy 0 (what MoveToTargetSink asks) and 1.
 */
final class StorageSelfTest {
    private StorageSelfTest() {}

    static int ox, oz, y0;

    static BlockPos at(int x, int y, int z) {
        return new BlockPos(ox + x - 38, y0 + y - 66, oz + z - 11);
    }

    static void set(int x, int y, int z, BlockState s) {
        level.setBlock(at(x, y, z), s, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    static BlockState chest(Direction facing, ChestType type) {
        return Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing).setValue(ChestBlock.TYPE, type);
    }

    static void run(int bx, int bz) {
        ox = bx + 1000;
        oz = bz + 1000;
        for (int cx = (ox - 16) >> 4; cx <= (ox + 48) >> 4; cx++)
            for (int cz = (oz - 16) >> 4; cz <= (oz + 48) >> 4; cz++) {
                level.setChunkForced(cx, cz, true);
                level.getChunk(cx, cz);
            }
        y0 = level.getHeight(Heightmap.Types.MOTION_BLOCKING, ox + 7, oz + 7);
        SelfTest.LOG.info("[SELFTEST] storage room: built at {} (user (38, 66, 11)), floor y {}", at(38, 66, 11).toShortString(), y0);
        BlockState bricks = Blocks.BRICKS.defaultBlockState();
        for (int x = 43; x <= 47; x++) {
            set(x, 66, 15, bricks);
            set(x, 66, 19, bricks);
        }
        for (int z = 15; z <= 19; z++) {
            set(43, 66, z, bricks);
            set(47, 66, z, bricks);
        }
        set(45, 66, 15, Blocks.AIR.defaultBlockState());
        set(44, 66, 17, chest(Direction.EAST, ChestType.LEFT));
        set(44, 66, 18, chest(Direction.EAST, ChestType.RIGHT));
        set(46, 66, 17, chest(Direction.WEST, ChestType.RIGHT));
        set(46, 66, 18, chest(Direction.WEST, ChestType.LEFT));
        set(45, 66, 17, Blocks.WHITE_TULIP.defaultBlockState());
        set(45, 66, 18, Blocks.CORNFLOWER.defaultBlockState());
        int[][] starts = {{55, 66, 17}, {45, 66, 8}, {45, 66, 16}, {45, 66, 18}, {47, 67, 16}};
        int[][] chests = {{46, 66, 17}, {46, 66, 18}, {44, 66, 17}, {44, 66, 18}};
        for (int[] s : starts) {
            for (int[] c : chests) {
                for (int acc = 0; acc <= 1; acc++) {
                    for (int budget : new int[]{2000, 40000}) {
                        Judge j = new Judge(new LiveTerrain(level, null), Traits.defaults());
                        Planner.Plan p = new Planner(j).search(new Planner.Request(at(s[0], s[1], s[2]), List.of(at(c[0], c[1], c[2])), acc, Speeds.errand(), budget, 1.0, 2_000_000_000L));
                        Planner.Step last = p.steps().isEmpty() ? null : p.steps().get(p.steps().size() - 1);
                        String end = last == null ? "-" : String.format("user (%d, %d, %d) feet %.3f", last.x() - ox + 38, last.y() - y0 + 66, last.z() - oz + 11, last.feet() - y0 + 66);
                        SelfTest.LOG.info("[SELFTEST] storage room: from ({}, {}, {}) to chest ({}, {}, {}) accuracy {} budget {}: {}, {} steps, {} searched in {} ms, ends at {}",
                                s[0], s[1], s[2], c[0], c[1], c[2], acc, budget, p.reached() ? "reached" : "NOT reached (" + p.why() + ")", p.steps().size(), p.expanded(),
                                String.format("%.1f", p.nanos() / 1e6), end);
                    }
                }
            }
        }
        // the floor rule for each chest cell and the cells beside it
        Judge j = new Judge(new LiveTerrain(level, null), Traits.defaults());
        for (int[] c : new int[][]{{46, 66, 17}, {45, 66, 17}, {45, 66, 18}, {46, 66, 16}, {45, 66, 16}, {45, 66, 15}, {46, 67, 17}, {47, 67, 17}}) {
            BlockPos p = at(c[0], c[1], c[2]);
            SelfTest.LOG.info("[SELFTEST] storage room: floor at user ({}, {}, {}): {}", c[0], c[1], c[2], j.floor(p.getX(), p.getY(), p.getZ()) - y0 + 66);
        }
    }
}
