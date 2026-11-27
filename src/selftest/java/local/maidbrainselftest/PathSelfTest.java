package local.maidbrainselftest;

import static local.maidbrainselftest.ErrandSelfTest.aiMaid;
import static local.maidbrainselftest.ErrandSelfTest.level;
import static local.maidbrainselftest.SelfTest.check;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import local.maidbrain.path.JudgeProbe;
import local.maidbrain.path.LiveTerrain;
import local.maidbrain.path.SnapshotTerrain;
import local.maidbrain.path.Traits;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.pathfinder.NodeEvaluator;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;

/**
 * Her own pathfinder, part 1 (2026-11-22): what the search reads. A row of stations north-west of the errand base, each
 * a block or two on the flat world's grass, with what she should make of it: whether she can stand with her feet at a
 * height and how high her feet are ({@code floor}), whether she can swim or climb there, whether she can pass a door's
 * panel. TLM's own pathfinder's verdict for the same spot is logged beside it (it rounds her height up to 2 blocks, so it
 * differs on purpose under a slab ceiling). Then the copy: the same blocks read from a {@link SnapshotTerrain} must look
 * the same as from the world itself, and the cost of copying a busy section is measured.
 */
final class PathSelfTest {
    static int zx0, zz0, gy;
    static EntityMaid sanae2;

    /** One station: what's built at its spot (feet at gy), and what's expected. */
    record Station(String name, BiConsumer<BlockPos, Boolean> build, List<Expect> expects) {}

    /** At {@code dy} from the feet height: the floor (relative to gy; NaN for none), and anything else to check. */
    record Expect(int dy, double floor, String extra) {}

    private PathSelfTest() {}

    static void forceChunks(int bx, int bz) {
        for (int cx = (bx - 72) >> 4; cx <= (bx - 28) >> 4; cx++) {
            for (int cz = (bz - 48) >> 4; cz <= (bz - 34) >> 4; cz++) level.setChunkForced(cx, cz, true);
        }
    }

    static void set(BlockPos p, BlockState s) {
        level.setBlock(p, s, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    static Expect e(int dy, double floor) {
        return new Expect(dy, floor, "");
    }

    static Expect e(int dy, double floor, String extra) {
        return new Expect(dy, floor, extra);
    }

    static final double NO = Double.NaN;

    static List<Station> stations() {
        List<Station> l = new ArrayList<>();
        l.add(new Station("ground", (p, b) -> {}, List.of(e(0, 0))));
        l.add(new Station("carpet", (p, b) -> set(p, Blocks.WHITE_CARPET.defaultBlockState()), List.of(e(0, 1 / 16.0))));
        l.add(new Station("bottom slab", (p, b) -> set(p, Blocks.STONE_SLAB.defaultBlockState()), List.of(e(0, 0.5))));
        l.add(new Station("three snow layers", (p, b) -> set(p, Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 3)), List.of(e(0, 0.25))));
        l.add(new Station("soul sand ground", (p, b) -> set(p.below(), Blocks.SOUL_SAND.defaultBlockState()), List.of(e(-1, -0.125, "slow"), e(0, NO))));
        l.add(new Station("fence", (p, b) -> set(p, Blocks.OAK_FENCE.defaultBlockState()), List.of(e(0, NO), e(1, NO))));
        l.add(new Station("slab ceiling, 1.5 high", (p, b) -> set(p.above(), Blocks.STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP)), List.of(e(0, 0))));
        l.add(new Station("full ceiling, 1 high", (p, b) -> set(p.above(), Blocks.STONE.defaultBlockState()), List.of(e(0, NO))));
        l.add(new Station("ladder on a wall", (p, b) -> {
            set(p.east(), Blocks.STONE.defaultBlockState());
            set(p.east().above(), Blocks.STONE.defaultBlockState());
            set(p, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.WEST));
            set(p.above(), Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.WEST));
        }, List.of(e(0, 0, "ladder"), e(1, NO, "ladder"))));
        l.add(new Station("water", (p, b) -> set(p.below(), Blocks.WATER.defaultBlockState()), List.of(e(0, NO), e(-1, NO, "water"))));
        l.add(new Station("lava", (p, b) -> set(p.below(), Blocks.LAVA.defaultBlockState()), List.of(e(0, NO), e(-1, NO, "nowater"))));
        l.add(new Station("cactus", (p, b) -> set(p, Blocks.CACTUS.defaultBlockState()), List.of(e(0, NO))));
        l.add(new Station("magma ground", (p, b) -> set(p.below(), Blocks.MAGMA_BLOCK.defaultBlockState()), List.of(e(0, NO))));
        l.add(new Station("honey ground", (p, b) -> set(p.below(), Blocks.HONEY_BLOCK.defaultBlockState()), List.of(e(-1, -1 / 16.0, "slow"))));
        l.add(new Station("closed oak door", (p, b) -> door(p, Blocks.OAK_DOOR), List.of(e(0, 0, "crossnorth"))));
        l.add(new Station("closed iron door", (p, b) -> door(p, Blocks.IRON_DOOR), List.of(e(0, 0, "nocrossnorth"))));
        l.add(new Station("closed oak gate", (p, b) -> set(p, Blocks.OAK_FENCE_GATE.defaultBlockState().setValue(FenceGateBlock.FACING, Direction.NORTH)), List.of(e(0, 0, "crossnorth"))));
        l.add(new Station("open trapdoor", (p, b) -> set(p, Blocks.OAK_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.OPEN, true).setValue(TrapDoorBlock.FACING, Direction.NORTH)), List.of(e(0, 0))));
        l.add(new Station("closed trapdoor", (p, b) -> set(p, Blocks.OAK_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.HALF, Half.BOTTOM)), List.of(e(0, 3 / 16.0))));
        l.add(new Station("glass pane", (p, b) -> set(p, Blocks.GLASS_PANE.defaultBlockState()), List.of(e(0, NO))));
        l.add(new Station("cobweb", (p, b) -> set(p, Blocks.COBWEB.defaultBlockState()), List.of(e(0, 0, "slow"))));
        l.add(new Station("powder snow", (p, b) -> set(p, Blocks.POWDER_SNOW.defaultBlockState()), List.of(e(0, NO))));
        l.add(new Station("stairs", (p, b) -> set(p, Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST)), List.of(e(0, NO), e(1, 1))));
        l.add(new Station("scaffolding", (p, b) -> {
            set(p, Blocks.SCAFFOLDING.defaultBlockState());
            set(p.above(), Blocks.SCAFFOLDING.defaultBlockState().setValue(net.minecraft.world.level.block.ScaffoldingBlock.DISTANCE, 0));
        }, List.of(e(0, 0, "ladder"), e(1, 1, "ladder"), e(2, 2))));
        l.add(new Station("chain", (p, b) -> set(p, Blocks.CHAIN.defaultBlockState()), List.of(e(0, NO))));
        l.add(new Station("deep water", (p, b) -> {
            set(p.below(), Blocks.WATER.defaultBlockState());
            set(p.below(2), Blocks.WATER.defaultBlockState());
        }, List.of(e(-1, NO, "water"), e(-2, NO, "under"))));
        return l;
    }

    static void door(BlockPos p, Block b) {
        BlockState s = b.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH).setValue(DoorBlock.OPEN, false);
        set(p, s.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        set(p.above(), s.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
    }

    static BlockPos spot(int i) {
        return new BlockPos(zx0 + 3 * (i % 13), gy, zz0 + 5 * (i / 13));
    }

    static ErrandSelfTest.Script scriptP(int bx, int bz) {
        ErrandSelfTest.Script s = new ErrandSelfTest.Script();
        List<Station> st = stations();
        s.then("path: the stations", 20, () -> {
            zx0 = bx - 70;
            zz0 = bz - 45;
            gy = ErrandSelfTest.y(zx0, zz0);
            for (int i = 0; i < st.size(); i++) st.get(i).build().accept(spot(i), true);
            sanae2 = aiMaid(new BlockPos(zx0, gy, zz0 - 2), "Kanako");
        }, () -> true, () -> {});
        s.then("path: what she makes of each station", 40, () -> {}, () -> sanae2.onGround(), () -> {
            JudgeProbe live = new JudgeProbe(new LiveTerrain(level, sanae2), Traits.defaults());
            for (int i = 0; i < st.size(); i++) {
                Station station = st.get(i);
                BlockPos p = spot(i);
                for (Expect x : station.expects()) {
                    int y = gy + x.dy();
                    double f = live.floor(p.getX(), y, p.getZ());
                    double want = Double.isNaN(x.floor()) ? Double.NaN : gy + x.floor();
                    boolean ok = Double.isNaN(want) ? Double.isNaN(f) : Math.abs(f - want) < 1e-3;
                    String tlm = tlmVerdict(p.getX(), y, p.getZ());
                    String got = Double.isNaN(f) ? "no floor" : "floor " + fmt(f - gy);
                    String wanted = Double.isNaN(want) ? "no floor" : "floor " + fmt(x.floor());
                    check("path: " + station.name() + " at " + signed(x.dy()) + ": " + wanted, ok, got + "; " + live.describe(p.getX(), y, p.getZ()) + "; TLM: " + tlm);
                    switch (x.extra()) {
                        case "slow" -> check("path: " + station.name() + " slows her", live.slow(p.getX(), y, p.getZ()) < 0.99, live.describe(p.getX(), y, p.getZ()));
                        case "ladder" -> check("path: " + station.name() + " at " + signed(x.dy()) + ": she can climb it", live.ladder(p.getX(), y, p.getZ()), live.describe(p.getX(), y, p.getZ()));
                        case "water" -> check("path: " + station.name() + " at " + signed(x.dy()) + ": she can swim there", live.water(p.getX(), y, p.getZ()), live.describe(p.getX(), y, p.getZ()));
                        case "nowater" -> check("path: " + station.name() + " at " + signed(x.dy()) + ": not water to swim in", !live.water(p.getX(), y, p.getZ()), live.describe(p.getX(), y, p.getZ()));
                        case "under" -> check("path: " + station.name() + " at " + signed(x.dy()) + ": she can swim there, head under", live.water(p.getX(), y, p.getZ()) && live.under(p.getX(), y, p.getZ()), live.describe(p.getX(), y, p.getZ()));
                        case "crossnorth" -> check("path: " + station.name() + ": she can pass it going north", live.crossClear(p.getX(), p.getZ() + 1, 0, gy, gy + 1.5), live.describe(p.getX(), y, p.getZ()));
                        case "nocrossnorth" -> check("path: " + station.name() + ": she can't pass its panel going north", !live.crossClear(p.getX(), p.getZ() + 1, 0, gy, gy + 1.5), live.describe(p.getX(), y, p.getZ()));
                        default -> {
                        }
                    }
                }
            }
        });
        s.then("path: a copy of the world looks the same", 20, () -> {}, () -> true, () -> {
            SnapshotTerrain copy = SnapshotTerrain.copy(level, sanae2, zx0 - 4, gy - 6, zz0 - 4, zx0 + 44, gy + 6, zz0 + 14);
            JudgeProbe live = new JudgeProbe(new LiveTerrain(level, sanae2), Traits.defaults());
            JudgeProbe copied = new JudgeProbe(copy, Traits.defaults());
            int same = 0, differ = 0;
            String first = "-";
            for (int x = zx0 - 2; x <= zx0 + 40; x++) {
                for (int z = zz0 - 2; z <= zz0 + 12; z++) {
                    for (int y = gy - 3; y <= gy + 3; y++) {
                        if (live.cell(x, y, z) == copied.cell(x, y, z)) same++;
                        else {
                            if (differ++ == 0) first = x + " " + y + " " + z + ": " + live.describe(x, y, z) + " / " + copied.describe(x, y, z);
                        }
                    }
                }
            }
            check("path: every block in the copy is judged as in the world", differ == 0, same + " same, " + differ + " differ (first: " + first + ")");
            check("path: outside the copy is unknown", copied.unknown(zx0 + 60, gy, zz0), copied.describe(zx0 + 60, gy, zz0));
            SelfTest.LOG.info("[SELFTEST] (path: copied {} sections in {} µs)", copy.sectionCount, copy.copyNanos / 1000);
        });
        s.then("path: what copying costs", 20, () -> {}, () -> true, () -> {
            // a busy section: every block in it one of 24 kinds, so its palette is as big as real terrain's gets
            BlockState[] kinds = {Blocks.STONE.defaultBlockState(), Blocks.DIRT.defaultBlockState(), Blocks.GRASS_BLOCK.defaultBlockState(), Blocks.ANDESITE.defaultBlockState(),
                    Blocks.GRANITE.defaultBlockState(), Blocks.DIORITE.defaultBlockState(), Blocks.GRAVEL.defaultBlockState(), Blocks.SAND.defaultBlockState(), Blocks.COAL_ORE.defaultBlockState(),
                    Blocks.IRON_ORE.defaultBlockState(), Blocks.OAK_LOG.defaultBlockState(), Blocks.OAK_LEAVES.defaultBlockState(), Blocks.WATER.defaultBlockState(), Blocks.AIR.defaultBlockState(),
                    Blocks.TUFF.defaultBlockState(), Blocks.DEEPSLATE.defaultBlockState(), Blocks.CLAY.defaultBlockState(), Blocks.MOSS_BLOCK.defaultBlockState(), Blocks.SHORT_GRASS.defaultBlockState(),
                    Blocks.COPPER_ORE.defaultBlockState(), Blocks.CALCITE.defaultBlockState(), Blocks.MUD.defaultBlockState(), Blocks.BIRCH_LOG.defaultBlockState(), Blocks.SPRUCE_LEAVES.defaultBlockState()};
            int sx = ((zx0 >> 4) << 4), sz = ((zz0 >> 4) << 4) + 16, sy = ((gy + 32) >> 4) << 4;
            java.util.Random r = new java.util.Random(7);
            for (int i = 0; i < 4096; i++) {
                level.setBlock(new BlockPos(sx + (i & 15), sy + (i >> 8), sz + ((i >> 4) & 15)), kinds[r.nextInt(kinds.length)], Block.UPDATE_CLIENTS);
            }
            LevelChunkSection section = level.getChunk(sx >> 4, sz >> 4).getSection(level.getSectionIndex(sy));
            for (int i = 0; i < 2000; i++) section.getStates().copy(); // warm up
            double us = Double.MAX_VALUE; // the best of five rounds: this machine is shared, so single rounds are noisy
            for (int round = 0; round < 5; round++) {
                long t0 = System.nanoTime();
                for (int i = 0; i < 1000; i++) section.getStates().copy();
                us = Math.min(us, (System.nanoTime() - t0) / 1000.0 / 1000.0);
            }
            // a search 128 blocks around her, 48 blocks high: 17 x 17 chunks, 3 to 4 sections each
            double ms = us * 17 * 17 * 3.5 / 1000.0;
            SelfTest.LOG.info("[SELFTEST] (path: copying a busy section takes {} µs; 128 blocks around her, 48 high: about {} ms)", String.format("%.2f", us), String.format("%.1f", ms));
            check("path: copying 128 blocks around her takes under 5 ms (measured, see the line above)", ms < 5, String.format("%.2f µs a section, about %.1f ms", us, ms));
            for (int i = 0; i < 4096; i++) level.setBlock(new BlockPos(sx + (i & 15), sy + (i >> 8), sz + ((i >> 4) & 15)), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        });
        s.then("path: done", 20, () -> {}, () -> true, () -> sanae2.discard());
        return s;
    }

    /** TLM's own pathfinder's verdict for a spot (the game's check for her whole body, rounded up to 2 blocks high). */
    static String tlmVerdict(int x, int y, int z) {
        try {
            NodeEvaluator ev = sanae2.getNavigation().getNodeEvaluator();
            ev.prepare(new PathNavigationRegion(level, new BlockPos(x - 4, y - 4, z - 4), new BlockPos(x + 4, y + 4, z + 4)), sanae2);
            PathType t = ev instanceof WalkNodeEvaluator w ? w.getPathTypeOfMob(new PathfindingContext(level, sanae2), x, y, z, sanae2) : ev.getPathType(new PathfindingContext(level, sanae2), x, y, z);
            ev.done();
            float malus = sanae2.getPathfindingMalus(t);
            return t + (malus < 0 ? " (impassable)" : malus > 0 ? " (cost " + malus + ")" : "");
        } catch (Throwable e) {
            return "? (" + e + ")";
        }
    }

    static String fmt(double d) {
        return String.format("%.3f", d);
    }

    static String signed(int dy) {
        return dy == 0 ? "her feet's height" : (dy > 0 ? "+" + dy : String.valueOf(dy));
    }
}
