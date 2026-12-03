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
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * 0.25.3: the walk out of the bunker in the user's own world. In play (the user's recording of 2026-12-03, three Harvest
 * Time runs) her walk from the bunker's chests to the storage room took 162 ticks against her pathfinder's 146, four
 * times out of four from the same block, the time lost in her first 40 ticks, at the bunker's glass keycard door. This
 * script pastes that stretch ("New World", x 10..52, z -20..22, from y 58; other mods' blocks as vanilla stand-ins, the
 * keycard door kept; made by {@code tools/world_export/export_bunker.py}) south of {@link LookoutSelfTest}'s, gives the
 * maid a card for the door and walks her out, with the door and with the doorway empty, and in, logging her time
 * against her pathfinder's whole plan, the plan and her track (CALIBRATE lines). Then play's case: in through the door,
 * a stay at the chests until the door has been open 86 ticks, out again: planned through the open door (the old way:
 * 161 against 145 here, 162 against 146 in play), and planned shut, as 0.25.3 does (162 against 155), and after a
 * longer stay, the door shut (153 against 155). Needs Create: Lights &amp; Controls in {@code run-selftest/mods};
 * without it the door's walks are skipped. Runs at the end of script R ("route" and "path").
 */
final class BunkerSelfTest {
    static final int X0 = 10, Z0 = -20, Y0 = 58;
    /** The keycard door's lower half in the user's world. */
    static final int DX = 20, DY = 66, DZ = -14;
    /** In play: the walk out, ticks and her pathfinder's estimate (lines 71, 91, 98, 108 of her outcome log). */
    static final int PLAY_OUT = 162, PLAY_OUT_PLANNED = 146;
    /** A stay after which the door shuts as she gets to it on the way out (ticks since it opened; it shuts at 100). */
    static final int SHORT = 86;
    /** 0.25.3: her walks with the doorway empty held within this many ticks of her pathfinder's. */
    static final int HELD = 10;
    /**
     * ... and through the keycard door: she swipes when it's the next block of her way, and it opens 10 ticks later, so
     * she often bumps into it once or twice first. Over the plan's 10 ticks for it, a walk out took 0 to 10 more (runs of
     * 2026-12-03: +1, +7, +7, +1, +1 with the door shut as she set out; +6, +7, +10, +6 as it shut in front of her; -2,
     * -2, +10 after a longer stay); in, +1 or +2.
     */
    static final int HELD_DOOR = 14;
    static int lx, lz, yb, w, d, pasted, ticks;
    static double planned;
    static List<BlockState> palette;
    static List<String> columns;
    static EntityMaid maid;
    static List<local.maidbrain.path.Planner.Step> planSteps = List.of();
    static final List<Vec3> track = new ArrayList<>();
    static BlockState door, doorTop;
    /** The game tick the keycard door was first seen open on the last walk with it (-1: not yet). */
    static long openedAt = -1;
    /** The walks' results: name, ticks, planned. */
    static final java.util.Map<String, double[]> results = new java.util.LinkedHashMap<>();

    private BunkerSelfTest() {}

    static void forceChunks(int bx, int bz) {
        lx = bx + 456;
        lz = bz - 100;
        for (int cx = lx >> 4; cx <= (lx + 44) >> 4; cx++) {
            for (int cz = lz >> 4; cz <= (lz + 44) >> 4; cz++) level.setChunkForced(cx, cz, true);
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

    static BlockPos doorAt() {
        return new BlockPos(tx(DX), ty(DY), tz(DZ));
    }

    static void load() throws Exception {
        try (var in = BunkerSelfTest.class.getResourceAsStream("/maidbrainselftest/bunker-new-world.txt.gz");
             BufferedReader r = new BufferedReader(new InputStreamReader(new GZIPInputStream(in), StandardCharsets.UTF_8))) {
            String[] head = r.readLine().split(" ");
            w = Integer.parseInt(head[5]);
            d = Integer.parseInt(head[6]);
            int n = Integer.parseInt(r.readLine().trim());
            palette = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                String s = r.readLine().trim();
                BlockState st;
                try {
                    st = BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), s, false).blockState();
                } catch (Exception e) { // the keycard door without Create: Lights & Controls
                    st = Blocks.AIR.defaultBlockState();
                }
                palette.add(st);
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
            for (; y <= 80; y++) {
                p.set(tx(x), ty(y), tz(z));
                if (!level.getBlockState(p).isAir()) level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }
        pasted = end;
        return pasted >= columns.size();
    }

    /** The test world's block her feet are in on the ground of the user's world's column x, z (from y 67 down: under the bunker's roof). */
    static BlockPos at(int x, int z) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(tx(x), ty(67), tz(z));
        while (p.getY() > yb && level.getBlockState(p).getCollisionShape(level, p).isEmpty()) p.move(0, -1, 0);
        return new BlockPos(tx(x), p.getY() + 1, tz(z));
    }

    static void mark(String name, int x, int y, int z) {
        Places.get(server).mark(owner, new Places.Place(name, "minecraft:overworld", new BlockPos(tx(x), ty(y), tz(z)), "", "test", 1));
    }

    static boolean keycards() {
        return BuiltInRegistries.BLOCK.containsKey(ResourceLocation.parse("create_lac:glass_keycard_door"));
    }

    /** The doorway as in play (the door, shut) or empty. */
    static void doorway(boolean withDoor) {
        BlockPos at = doorAt();
        if (withDoor) {
            level.setBlock(at, door.setValue(com.mouba.create_lac.block.KeycardDoorBlock.OPEN, false), Block.UPDATE_ALL);
            level.setBlock(at.above(), doorTop.setValue(com.mouba.create_lac.block.KeycardDoorBlock.OPEN, false), Block.UPDATE_ALL);
            if (level.getBlockEntity(at) instanceof com.mouba.create_lac.block.KeycardDoorBlockEntity be) be.configure(4242, 0x00AAFF, SelfTest.p);
        } else {
            level.setBlock(at.above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
    }

    /**
     * A walk on an errand (Go to), from the user's world's x, z to a place, the doorway with its door or empty: her ticks
     * to arrival against the first whole plan of her pathfinder, logged with where along the plan the time went.
     */
    static void walk(ErrandSelfTest.Script s, String name, int x, int z, String place, boolean withDoor) {
        walk(s, name, x, z, place, withDoor, true, -1);
    }

    /**
     * ... {@code from}: false to walk on from where she is, the doorway as it is (a walk out after a stay at the chests);
     * {@code held}: her time held within this many ticks of her pathfinder's (-1: logged only).
     */
    static void walk(ErrandSelfTest.Script s, String name, int x, int z, String place, boolean withDoor, boolean from, int held) {
        s.then("bunker: " + name, 900, () -> {
            if (from) doorway(withDoor);
            openedAt = -1;
            if (maid == null || !maid.isAlive()) {
                maid = ErrandSelfTest.aiMaid(at(x, z), "Nazrin");
                ItemStack blank = new ItemStack(com.mouba.create_lac.register.ModItems.CARD.get());
                ItemHandlerHelper.insertItem(maid.getMaidInv(), com.mouba.create_lac.item.CardHelper.encode(blank, 4242, 0x00AAFF), false);
            }
            Errands.cancel(maid, true);
            maid.getNavigation().stop();
            if (from) {
                BlockPos at = at(x, z);
                maid.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
                maid.setDeltaMovement(Vec3.ZERO);
            }
            ticks = 0;
            planned = -1;
            planSteps = List.of();
            track.clear();
            String r = WorldTools.goTo(maid, place, "", 1);
            check("bunker: the walk " + name + " starts", r.startsWith("You're on your way"), r);
        }, () -> {
            ticks++;
            track.add(maid.position());
            if (openedAt < 0 && withDoor && level.getBlockState(doorAt()).getValue(com.mouba.create_lac.block.KeycardDoorBlock.OPEN)) openedAt = level.getGameTime();
            if (planned < 0 && maid.getNavigation().getPath() instanceof BrainPath bp && bp.plan.reached()) {
                planned = bp.plan.cost();
                planSteps = bp.plan.steps();
            }
            Errand e = Errands.get(maid);
            return e == null || e.step() == null || e.step().type() != Errand.Type.GO_TO || ticks >= 700;
        }, () -> {
            dump(name);
            Errand e = Errands.get(maid);
            boolean arrived = e != null && e.step() != null && e.step().type() == Errand.Type.WAIT;
            Errands.cancel(maid, true);
            results.put(name, new double[]{ticks, planned});
            String line = String.format("bunker %s: arrived in %d ticks, her pathfinder said %.0f (%+.0f)%s", name, ticks, planned, ticks - planned,
                    name.startsWith("out") && withDoor ? String.format("; in play %d, said %d (%+d)", PLAY_OUT, PLAY_OUT_PLANNED, PLAY_OUT - PLAY_OUT_PLANNED) : "");
            SelfTest.LOG.info("[SELFTEST] CALIBRATE {}", line);
            check("bunker: " + name + ": she arrives, with a whole plan", arrived && planned > 0, line);
            if (held >= 0) check("bunker: " + name + ": her time within " + held + " ticks of her pathfinder's", planned > 0 && Math.abs(ticks - planned) <= held, line);
        });
    }

    /**
     * She stays where she is until the keycard door has been open {@code after} ticks (it shuts itself 100 after it
     * opened), at the block her walks out started from in play: there she was done at the bunker's chests 83 ticks after
     * she arrived, and her walk out was planned while the door she had come in by was still open; it shut as she got to
     * it, about 17 ticks later.
     */
    static void stay(ErrandSelfTest.Script s, int after) {
        s.then("bunker: she stays at the chests until the door has been open " + after + " ticks", 300, () -> {
                    Errands.cancel(maid, true);
                    maid.getNavigation().stop();
                },
                () -> openedAt >= 0 && level.getGameTime() >= openedAt + after, () -> {
                    BlockPos at = at(16, -13); // where she was at the chests in play (her walks out started there)
                    maid.getNavigation().stop();
                    maid.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, maid.getYRot(), 0);
                    maid.setDeltaMovement(Vec3.ZERO);
                    boolean open = level.getBlockState(doorAt()).getValue(com.mouba.create_lac.block.KeycardDoorBlock.OPEN);
                    SelfTest.LOG.info("[SELFTEST] CALIBRATE bunker: the door opened {} ticks ago, open now: {}", level.getGameTime() - openedAt, open);
                });
    }

    /** Her first whole plan, step by step, and her track every 5 ticks, in the user's world's coordinates. */
    static void dump(String name) {
        StringBuilder sb = new StringBuilder("bunker " + name + ": plan (x z feet ticks move):");
        for (var st : planSteps) sb.append(String.format(" | %d %d %.2f %.0f %s", st.x() - lx + X0, st.z() - lz + Z0, st.feet() - yb + Y0, st.ticks(), st.move()));
        sb.append("\n  track (tick: x z y):");
        for (int t = 0; t < track.size(); t += 5) {
            Vec3 p = track.get(t);
            sb.append(String.format(" | %d: %.2f %.2f %.2f", t, p.x - lx + X0, p.z - lz + Z0, p.y - yb + Y0));
        }
        Errand e = Errands.get(maid);
        sb.append("\n  errand: ").append(e == null ? "none" : e.step() == null ? "no step" : e.step().type()).append(", path: ")
                .append(maid.getNavigation().getPath() == null ? "none" : maid.getNavigation().getPath().getClass().getSimpleName() + " done "
                        + maid.getNavigation().getPath().isDone() + " reach " + maid.getNavigation().getPath().canReach());
        SelfTest.LOG.info("[SELFTEST] CALIBRATE {}", sb);
    }

    /** Adds the paste and the walks to script R. */
    static void add(ErrandSelfTest.Script s) {
        s.then("bunker: the bunker stretch of the user's world pasted", 200, () -> {
            yb = ErrandSelfTest.y(lx - 8, lz - 8) - 1; // the flat world's grass
            try {
                load();
            } catch (Exception e) {
                check("bunker: the terrain file loads", false, e);
                columns = List.of();
            }
            pasted = 0;
        }, () -> paste(1000), () -> {
            mark("bunker test storage", 45, 66, 18);
            mark("bunker test chests", 16, 66, -13);
            door = level.getBlockState(doorAt());
            doorTop = level.getBlockState(doorAt().above());
            check("bunker: the stretch is pasted (" + columns.size() + " columns), the keycard door in its doorway", columns.size() == w * d && w > 0
                    && (!keycards() || door.getBlock() instanceof com.mouba.create_lac.block.KeycardDoorBlock), "the door: " + door + "; the storage room's floor: " + at(45, 18).toShortString()
                    + " (expected y " + ty(66) + ")");
        });
        if (keycards()) {
            walk(s, "out of the bunker to the storage room, through the keycard door", 16, -13, "bunker test storage", true, true, HELD_DOOR);
            walk(s, "out of the bunker to the storage room, the doorway empty", 16, -13, "bunker test storage", false, true, HELD);
            walk(s, "in from the Field to the bunker's chests, through the keycard door", 50, 5, "bunker test chests", true, true, HELD_DOOR);
            walk(s, "in from the Field to the bunker's chests, the doorway empty", 50, 5, "bunker test chests", false, true, HELD);
            // as in play: in through the door, a stay at the chests, out again: planned while the door is still open, it
            // shuts as she gets to it (play: 162 against 146); planned after it shut (play, before: 5 or 6 over)
            // (with the old way, an open keycard door planned open, to show play's miss; then 0.25.3's, held)
            s.then("bunker: the old way: an open keycard door planned open", 1, () -> local.maidbrain.doors.Doors.openKeycardPlannedShut = false, () -> true, () -> {});
            walk(s, "in again, for the walk out (old way)", 50, 5, "bunker test chests", true);
            stay(s, SHORT);
            walk(s, "out after a short stay, the old way: planned through the open door, it shuts as she comes", 0, 0, "bunker test storage", true, false, -1);
            s.then("bunker: 0.25.3's way: an open keycard door she can open planned shut", 1, () -> local.maidbrain.doors.Doors.openKeycardPlannedShut = true, () -> true, () -> {});
            walk(s, "in again, for the walk out", 50, 5, "bunker test chests", true, true, HELD_DOOR);
            stay(s, SHORT);
            walk(s, "out after a short stay: planned with the door's cost, it shuts as she comes", 0, 0, "bunker test storage", true, false, HELD_DOOR);
            walk(s, "in again, for the walk out after a longer stay", 50, 5, "bunker test chests", true, true, HELD_DOOR);
            stay(s, 104);
            walk(s, "out after a longer stay: planned after the door shut", 0, 0, "bunker test storage", true, false, HELD_DOOR);
        }
        if (keycards()) {
            s.then("bunker: play's case, the old way against 0.25.3's", 1, () -> {}, () -> true, () -> {
                double[] old = results.get("out after a short stay, the old way: planned through the open door, it shuts as she comes");
                double[] now = results.get("out after a short stay: planned with the door's cost, it shuts as she comes");
                check("bunker (0.25.3): from the same block, with the door open as she sets out, her plan now has the door's cost (10 ticks more than the old way's)",
                        old != null && now != null && old[1] > 0 && now[1] - old[1] >= 9 && now[1] - old[1] <= 11,
                        old == null || now == null ? "-" : String.format("old way planned %.0f, took %.0f; now planned %.0f, took %.0f", old[1], old[0], now[1], now[0]));
            });
        }
        s.then("bunker: done", 1, () -> {}, () -> true, () -> {
            local.maidbrain.doors.Doors.openKeycardPlannedShut = true;
            if (maid != null) maid.discard();
            maid = null;
            if (keycards() && door != null) doorway(true);
        });
    }
}
