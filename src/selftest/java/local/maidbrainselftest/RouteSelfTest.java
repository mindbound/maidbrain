package local.maidbrainselftest;

import static local.maidbrainselftest.ErrandSelfTest.level;
import static local.maidbrainselftest.ErrandSelfTest.owner;
import static local.maidbrainselftest.ErrandSelfTest.server;
import static local.maidbrainselftest.SelfTest.check;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.GZIPInputStream;
import local.maidbrain.path.BrainPath;
import local.maidbrain.world.Errands;
import local.maidbrain.world.Places;
import local.maidbrain.world.WorldTools;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/**
 * Her own pathfinder in the user's own world (0.16.1, 2026-11-22): the first walk in play (an errand to the bunker,
 * across the river on the user's log crossing) had her run in tight circles at the crossing and, once, on a bumpy bit of
 * ground. This script pastes that stretch of the user's world ("New World", x -48..95, z -160..5, from y 58; other mods'
 * blocks as vanilla stand-ins: ores as stone, plants as air, Dynamic Trees as oak, the bunker's steel as iron, its
 * keycard door left open) and sends a maid from north of the river to the bunker, recording every tick
 * ({@code run-selftest/route-*.csv}). Checks: she arrives, and nowhere on the way does she stay within 1.5 blocks of a
 * spot for long (circling).
 */
final class RouteSelfTest {
    static final int X0 = -48, Z0 = -160, Y0 = 58;
    static int rx, rz, yb, w, d;
    static List<BlockState> palette;
    static List<String> columns;
    /** Atmospherics' river data per chunk of the user's world: chunk x, chunk z, 256 ints (top water << 16 | bits). */
    static final List<int[]> flows = new ArrayList<>();
    static int pasted;
    static EntityMaid skadi;
    static final List<double[]> track = new ArrayList<>();
    static PrintWriter out;
    static int ticks;

    private RouteSelfTest() {}

    /** The test world's x, z and y for the user's world's. */
    static int tx(int x) {
        return x - X0 + rx;
    }

    static int tz(int z) {
        return z - Z0 + rz;
    }

    static int ty(int y) {
        return y - Y0 + yb;
    }

    static void forceChunks(int bx, int bz) {
        rx = bx + 296; // chunk-aligned with the user's world (bx is 8 into a chunk), so its river data fits chunk for chunk
        rz = bz - 168;
        for (int cx = rx >> 4; cx <= (rx + 144) >> 4; cx++) {
            for (int cz = rz >> 4; cz <= (rz + 166) >> 4; cz++) level.setChunkForced(cx, cz, true);
        }
    }

    static void load() throws Exception {
        try (var in = RouteSelfTest.class.getResourceAsStream("/maidbrainselftest/route-new-world.txt.gz");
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
            flows.clear();
            while ((line = r.readLine()) != null) {
                if (line.startsWith("FLOWS")) break;
                columns.add(line);
            }
            while ((line = r.readLine()) != null) {
                String[] f = line.split(" ");
                if (f.length < 3) continue;
                String[] v = f[2].split(",");
                int[] a = new int[258];
                a[0] = Integer.parseInt(f[0]);
                a[1] = Integer.parseInt(f[1]);
                for (int i = 0; i < 256; i++) a[2 + i] = Integer.parseInt(v[i]);
                flows.add(a);
            }
        }
    }

    /** Pastes the next columns (a few thousand a tick); true when all are in. */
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
            // above the column: air up to y 95 (an earlier run's leftovers)
            for (; y <= 95; y++) {
                p.set(tx(x), ty(y), tz(z));
                if (!level.getBlockState(p).isAir()) level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }
        pasted = end;
        return pasted >= columns.size();
    }

    /** Writes the user's world's river currents into the pasted chunks (by reflection; nothing without Atmospherics). */
    @SuppressWarnings({"unchecked", "rawtypes"})
    static int rivers() {
        try {
            Class<?> riversClass = Class.forName("com.enzonic.aeronauticswinds.river.Rivers");
            Class<?> dataClass = Class.forName("com.enzonic.aeronauticswinds.river.RiverFlowData");
            net.neoforged.neoforge.attachment.AttachmentType type = ((java.util.function.Supplier<net.neoforged.neoforge.attachment.AttachmentType>) riversClass.getField("FLOW").get(null)).get();
            java.lang.reflect.Method set = dataClass.getMethod("set", int.class, int.class, int.class, float.class, float.class, byte.class);
            int n = 0;
            for (int[] f : flows) {
                Object d = dataClass.getConstructor().newInstance();
                for (int i = 0; i < 256; i++) {
                    int v = f[2 + i];
                    if (v == Integer.MIN_VALUE) continue;
                    int top = v >> 16, bits = v & 0xFFFF;
                    double h = (bits & 0xFF) / 256.0 * 2 * Math.PI, sp = ((bits >> 8) & 63) * 0.05;
                    byte flags = (byte) (((bits & 16384) != 0 ? 1 : 0) | ((bits & 32768) != 0 ? 2 : 0));
                    set.invoke(d, i & 15, i >> 4, ty(top), (float) (sp * Math.cos(h)), (float) (sp * Math.sin(h)), flags);
                    n++;
                }
                level.getChunk((tx(f[0] << 4)) >> 4, (tz(f[1] << 4)) >> 4).setData(type, d);
            }
            return n;
        } catch (ClassNotFoundException e) {
            return 0;
        } catch (Throwable e) {
            check("route: Atmospherics' river data written", false, e);
            return 0;
        }
    }

    /** The feet height on the ground of the user's world's column x, z (the test world's y). */
    static int feet(int x, int z) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(tx(x), ty(95), tz(z));
        while (p.getY() > yb && (level.getBlockState(p).getCollisionShape(level, p).isEmpty())) p.move(0, -1, 0);
        return p.getY() + 1;
    }

    static BlockPos at(int x, int z) {
        return new BlockPos(tx(x), feet(x, z), tz(z));
    }

    static void record(EntityMaid m) {
        ticks++;
        Path p = m.getNavigation().getPath();
        Vec3 v = m.getDeltaMovement();
        int idx = p == null ? -1 : p.getNextNodeIndex();
        Node n = p != null && !p.isDone() ? p.getNextNode() : null;
        String move = p instanceof BrainPath bp && n != null ? bp.move(idx).name() : (p == null ? "none" : p instanceof BrainPath ? "done" : "tlm");
        track.add(new double[] {m.getX(), m.getY(), m.getZ()});
        if (out != null) {
            out.printf(java.util.Locale.ROOT, "%d,%.3f,%.3f,%.3f,%.3f,%.3f,%.3f,%b,%b,%d,%d,%d,%s,%s,%s,%s,%.3f,%.3f,%.3f%n", ticks, m.getX() - rx + X0, m.getY() - yb + Y0,
                    m.getZ() - rz + Z0, v.x, v.y, v.z, m.onGround(), m.isInWater(), idx, p == null ? 0 : p.getNodeCount(), p == null ? 0 : System.identityHashCode(p),
                    n == null ? "" : String.valueOf(n.x - rx + X0), n == null ? "" : String.valueOf(n.y - yb + Y0), n == null ? "" : String.valueOf(n.z - rz + Z0), move,
                    m.getMoveControl().getWantedX() - rx + X0, m.getMoveControl().getWantedZ() - rz + Z0, m.getYRot());
        }
    }

    /** The longest she stayed within {@code r} blocks of one spot (ticks), and where (the user's world's x, z), leaving out the first and last ticks (starting, arriving). */
    static double[] longestStay(double r, int skipEnd) {
        int best = 0, at = 0;
        int n = track.size() - skipEnd;
        for (int t = 30; t < n; t++) {
            int s = t;
            while (s > 30) {
                double[] a = track.get(t), b = track.get(s - 1);
                double dx = a[0] - b[0], dz = a[2] - b[2];
                if (dx * dx + dz * dz > r * r) break;
                s--;
            }
            if (t - s > best) {
                best = t - s;
                at = t;
            }
        }
        double[] a = track.isEmpty() ? new double[3] : track.get(at);
        return new double[] {best, a[0] - rx + X0, a[2] - rz + Z0};
    }

    static void start(String name, int x, int z) {
        if (skadi == null || !skadi.isAlive()) skadi = ErrandSelfTest.aiMaid(at(x, z), "Skadi");
        Errands.cancel(skadi, true);
        skadi.getNavigation().stop();
        BlockPos s = at(x, z);
        skadi.moveTo(s.getX() + 0.5, s.getY(), s.getZ() + 0.5, 0, 0);
        skadi.setDeltaMovement(Vec3.ZERO);
        track.clear();
        ticks = 0;
        try {
            out = new PrintWriter(java.nio.file.Files.newBufferedWriter(java.nio.file.Path.of("route-" + name + ".csv")));
            out.println("tick,x,y,z,vx,vy,vz,ground,water,next,nodes,path,nx,ny,nz,move,wx,wz,yaw");
        } catch (java.io.IOException e) {
            out = null;
        }
    }

    static net.minecraft.world.entity.animal.Cow cow;

    static void walk(ErrandSelfTest.Script s, String name, int x, int z) {
        walk(s, name, x, z, null);
    }

    /** With {@code obstacle} (the user's world's x, z): a cow standing there, without AI (an animal in her way). */
    static void walk(ErrandSelfTest.Script s, String name, int x, int z, @javax.annotation.Nullable int[] obstacle) {
        java.util.function.Supplier<BlockPos> bunkerAt = () -> new BlockPos(tx(18), ty(66), tz(-15)); // read when the step runs (yb is set by the paste)
        s.then("route: from " + name + " (" + x + ", " + z + ") to the bunker", 2400, () -> {
            start(name, x, z);
            if (obstacle != null) {
                cow = net.minecraft.world.entity.EntityType.COW.create(level);
                BlockPos c = at(obstacle[0], obstacle[1]);
                cow.moveTo(c.getX() + 0.5, c.getY(), c.getZ() + 0.5, 90, 0);
                cow.setNoAi(true);
                level.addFreshEntity(cow);
            }
            String r = WorldTools.goTo(skadi, "route bunker", "", 1);
            check("route: the errand from " + name + " starts", r.startsWith("You're on your way"), r);
        }, () -> {
            record(skadi);
            BlockPos bunker = bunkerAt.get();
            double ax = skadi.getX() - (bunker.getX() + 0.5), az = skadi.getZ() - (bunker.getZ() + 0.5);
            return Errands.get(skadi) == null || (ax * ax + az * az < 9 && Math.abs(skadi.getY() - bunker.getY()) < 2);
        }, () -> {
            Errands.cancel(skadi, true);
            if (cow != null) {
                SelfTest.LOG.info("[SELFTEST] (route {}: the cow ended at {})", name, String.format("%.1f %.1f %.1f", cow.getX() - rx + X0, cow.getY() - yb + Y0, cow.getZ() - rz + Z0));
                cow.discard();
                cow = null;
            }
            if (out != null) out.close();
            out = null;
            BlockPos bunker = bunkerAt.get();
            double dx = skadi.getX() - (bunker.getX() + 0.5), dz = skadi.getZ() - (bunker.getZ() + 0.5);
            double left = Math.sqrt(dx * dx + dz * dz);
            double[] stay = longestStay(1.5, 30);
            SelfTest.LOG.info("[SELFTEST] (route {}: {} ticks, ends {} blocks from the bunker; longest stay within 1.5 blocks: {} ticks at {}, {})", name, ticks,
                    String.format("%.1f", left), (int) stay[0], String.format("%.1f", stay[1]), String.format("%.1f", stay[2]));
            check("route: from " + name + " she gets to the bunker", left < 4, String.format("%.1f blocks left after %d ticks", left, ticks));
            check("route: from " + name + " she never circles (at most 30 ticks within 1.5 blocks of a spot)", stay[0] <= 30,
                    String.format("%d ticks at %.1f, %.1f", (int) stay[0], stay[1], stay[2]));
        });
    }

    static long circlingBefore;

    static ErrandSelfTest.Script scriptR() {
        ErrandSelfTest.Script s = new ErrandSelfTest.Script();
        s.then("route: the user's world pasted", 400, () -> {
            yb = ErrandSelfTest.y(rx - 8, rz - 8) - 1; // the flat world's grass
            try {
                load();
            } catch (Exception e) {
                check("route: the terrain file loads", false, e);
                columns = List.of();
            }
            pasted = 0;
        }, () -> paste(1500), () -> {
            Places.get(server).mark(owner, new Places.Place("route bunker", "minecraft:overworld", new BlockPos(tx(18), ty(66), tz(-15)), "", "test", 1));
            SelfTest.LOG.info("[SELFTEST] (route: {} columns of river currents written)", rivers());
            circlingBefore = TakeoverSelfTest.counter("CIRCLING");
            check("route: the user's world is pasted (" + columns.size() + " columns)", columns.size() == w * d && w > 0,
                    "the crossing's log at " + level.getBlockState(new BlockPos(tx(25), ty(63), tz(-89))));
        });
        walk(s, "north", 20, -118);
        walk(s, "north-east", 60, -125);
        walk(s, "north-west", -10, -112);
        walk(s, "east", 75, -108);
        walk(s, "north-near", 35, -112);
        walk(s, "north-cow", 20, -118, new int[] {25, -89}); // a cow on the crossing
        s.then("route: the watch for circling stayed quiet", 1, () -> {}, () -> true, () -> {
            long n = TakeoverSelfTest.counter("CIRCLING") - circlingBefore;
            check("route: the watch for circling noted nothing on these walks (no false alarms)", n == 0, n + " noted");
        });
        LookoutSelfTest.add(s); // 0.24.7: the Lookout routine's hillside
        BunkerSelfTest.add(s); // 0.25.3: the walk out of the bunker, through its keycard door
        return s;
    }
}
