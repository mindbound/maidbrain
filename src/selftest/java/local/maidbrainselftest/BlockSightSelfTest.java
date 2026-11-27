package local.maidbrainselftest;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import io.netty.buffer.Unpooled;
import local.maidbrain.net.Payloads;
import local.maidbrain.senses.BlockMemory;
import local.maidbrain.senses.BlockSight;
import local.maidbrain.senses.Noticeable;
import local.maidbrain.senses.SightShow;
import local.maidbrain.world.WorldTools;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.List;
import java.util.UUID;

/**
 * 0.18.0, her eyes for blocks (step 8 layer 2, phase 1), on scenes built 150 blocks west of spawn: seen through glass,
 * not through a wall or leaves; nothing behind her until she turns; a torch's shorter range than a chest's; in a dark
 * room a torch yes, a chest no; a chest taken away behind her back still remembered, then seen gone; a door closing in
 * her view updated at once; a cube's cache looked through afresh after a change; look_around naming blocks; the ray
 * visualiser's view; the cap and forgetting; her memory saved and read back; the time a glance takes. Runs after the
 * crank checks, over about 50 ticks (the light settles first).
 */
final class BlockSightSelfTest {
    private BlockSightSelfTest() {}

    private static final UUID OWNER = UUID.nameUUIDFromBytes("MaidBrainSightTester".getBytes(java.nio.charset.StandardCharsets.UTF_8));
    private static EntityMaid m, dark, reimu;
    private static BlockPos o, room, p2;
    private static long dayTime;
    private static boolean wasRaining;
    private static int ready, changesBefore;

    // the outdoor scene, relative to o (her feet), and the dark room's, relative to room
    static final BlockPos A = new BlockPos(6, 0, -4), B = new BlockPos(6, 0, 0), C = new BlockPos(6, 0, 4), D = new BlockPos(-6, 0, 0),
            E = new BlockPos(0, 0, -44), F = new BlockPos(1, 0, -44), G = new BlockPos(-1, 0, -36), DOOR = new BlockPos(9, 0, -8),
            H = new BlockPos(3, 0, -2), TORCH_IN = new BlockPos(8, 0, -8), CHEST_IN = new BlockPos(8, 0, 8);

    static boolean tick(MinecraftServer server, int t) {
        ServerLevel ow = server.overworld();
        if (t == 1) {
            build(ow);
            return false;
        }
        if (ready == 0) {
            if ((ow.isPositionEntityTicking(o) && ow.isPositionEntityTicking(room)) || t > 400) {
                m = SelfTest.maid(ow, o, "Hina", OWNER);
                dark = SelfTest.maid(ow, room, "Kogasa", OWNER);
                face(m, -90);
                face(dark, -90);
                ready = t;
            }
            return false;
        }
        int r = t - ready;
        try {
            if (r == 40) seeing(server, ow);
            if (r == 41) closeDoor(ow);
            if (r == 44) doorSeen(ow);
            if (r == 46) behindHerBack(ow);
            if (r == 48) seenGone(ow);
            if (r == 49) memory(server, ow);
            // 0.19.0, phase 2: areas, recall_seen, the look of a place, hazards
            if (r == 50) build2(ow);
            if (r == 54) areas(server, ow);
            if (r == 55) recall(server, ow);
            if (r == 56) placeLook(server, ow);
            if (r == 57) hazards(server, ow);
            if (r == 58) moreFire(ow);
            if (r == 60) hazardsAgain(server, ow);
            if (r == 61) checkBefore(ow);
            if (r == 63) checkAfter(ow);
            // 0.20.0: seeing creatures
            if (r == 64) creatures(ow);
            if (r == 65) creaturesSeen(server, ow);
            if (r == 66) felt(ow);
            if (r == 67) feltKnown(ow);
            if (r == 68) turned(server, ow);
            if (r == 69) forgetting(ow);
            if (r == 70) cows(ow);
            if (r == 72) cowsCost(ow);
        } catch (RuntimeException e) {
            SelfTest.check("sight: the checks ran (" + r + ")", false, e);
        }
        if (r >= 74) {
            cleanup(ow);
            return true;
        }
        return false;
    }

    static void face(EntityMaid maid, float yaw) {
        maid.setYRot(yaw);
        maid.setYBodyRot(yaw);
        maid.setYHeadRot(yaw);
        maid.setXRot(0);
    }

    static void build(ServerLevel ow) {
        BlockPos spawn = ow.getSharedSpawnPos();
        int x = spawn.getX() - 150, z = spawn.getZ();
        for (int cx = (x - 16) >> 4; cx <= (x + 20) >> 4; cx++) {
            for (int cz = (z - 56) >> 4; cz <= (z + 56) >> 4; cz++) {
                ow.setChunkForced(cx, cz, true);
                ow.getChunk(cx, cz);
            }
        }
        int y = ow.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
        o = new BlockPos(x, y, z);
        room = o.offset(1, 0, 40);
        dayTime = ow.getDayTime();
        ow.setDayTime(6000);
        wasRaining = ow.isRaining();
        if (wasRaining) ow.setWeatherParameters(6000, 0, false, false);
        int flags = Block.UPDATE_CLIENTS;
        BlockState air = Blocks.AIR.defaultBlockState();
        for (int dx = -8; dx <= 14; dx++) for (int dy = 0; dy <= 6; dy++) for (int dz = -48; dz <= 10; dz++) ow.setBlock(o.offset(dx, dy, dz), air, flags);
        BlockState chest = Blocks.CHEST.defaultBlockState();
        for (BlockPos p : List.of(A, B, C, D, E)) ow.setBlock(o.offset(p), chest, flags);
        BlockState leaves = Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        for (int dz = -6; dz <= 6; dz++) {
            BlockState w = dz <= -2 ? Blocks.GLASS.defaultBlockState() : dz <= 1 ? Blocks.STONE.defaultBlockState() : leaves;
            for (int dy = 0; dy <= 2; dy++) ow.setBlock(o.offset(5, dy, dz), w, flags);
        }
        ow.setBlock(o.offset(F), Blocks.TORCH.defaultBlockState(), flags);
        ow.setBlock(o.offset(G), Blocks.TORCH.defaultBlockState(), flags);
        door(ow, true);
        // the dark room: a stone box, the maid at its west end, a torch and a chest 16 blocks apart
        BlockPos r0 = room.offset(-1, 0, 0);
        for (int dx = -1; dx <= 13; dx++) {
            for (int dy = 0; dy <= 4; dy++) {
                for (int dz = -10; dz <= 10; dz++) {
                    boolean shell = dx == -1 || dx == 13 || dz == -10 || dz == 10 || dy == 4;
                    ow.setBlock(r0.offset(dx, dy, dz), shell ? Blocks.STONE.defaultBlockState() : air, flags);
                }
            }
        }
        ow.setBlock(room.offset(TORCH_IN), Blocks.TORCH.defaultBlockState(), flags);
        ow.setBlock(room.offset(CHEST_IN), chest, flags);
    }

    static void door(ServerLevel ow, boolean open) {
        BlockState d = Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.WEST).setValue(DoorBlock.OPEN, open);
        ow.setBlock(o.offset(DOOR), d.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER), Block.UPDATE_CLIENTS);
        ow.setBlock(o.offset(DOOR).above(), d.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), Block.UPDATE_CLIENTS);
    }

    @org.jetbrains.annotations.Nullable
    static BlockSight.Status status(BlockSight.Trace tr, BlockPos p) {
        for (BlockSight.Look l : tr.looks) if (l.pos().equals(p)) return l.status();
        return null;
    }

    static BlockSight.Trace look(EntityMaid maid, float yaw) {
        BlockSight.Trace tr = new BlockSight.Trace();
        BlockSight.glance(maid, yaw, 0, true, true, tr);
        return tr;
    }

    static void seeing(MinecraftServer server, ServerLevel ow) {
        BlockMemory.clear(m);
        BlockMemory.clear(dark);
        String dim = BlockMemory.dim(ow);
        BlockSight.Trace east = look(m, -90);
        BlockSight.Status a = status(east, o.offset(A)), b = status(east, o.offset(B)), c = status(east, o.offset(C)), d = status(east, o.offset(D));
        SelfTest.check("sight (0.18.0): a chest behind glass seen, one behind a stone wall or leaves not", a == BlockSight.Status.SEEN
                && b == BlockSight.Status.HIDDEN && c == BlockSight.Status.HIDDEN, "glass " + a + ", wall " + b + ", leaves " + c + "; " + east.linesUsed + " lines");
        BlockSight.Trace west = look(m, 90);
        BlockSight.Status d2 = status(west, o.offset(D));
        SelfTest.check("sight: nothing behind her until she turns", d == BlockSight.Status.OUT && d2 == BlockSight.Status.SEEN, "facing away " + d + ", turned " + d2);
        BlockSight.Trace north = look(m, 180);
        BlockSight.Status e = status(north, o.offset(E)), f = status(north, o.offset(F)), g = status(north, o.offset(G));
        SelfTest.check("sight: a torch's shorter range (a chest 44 blocks off seen, a torch 44 off too far, one 36 off seen)",
                e == BlockSight.Status.SEEN && f == BlockSight.Status.FAR && g == BlockSight.Status.SEEN, "chest " + e + ", torch at 44 " + f + ", at 36 " + g);
        BlockSight.Trace in = look(dark, -90);
        BlockSight.Status torch = status(in, room.offset(TORCH_IN)), chest = status(in, room.offset(CHEST_IN));
        SelfTest.check("sight: in the dark a torch yes, a chest no", torch == BlockSight.Status.SEEN && chest == BlockSight.Status.DARK,
                "torch " + torch + ", chest " + chest + " (light at the chest " + ow.getMaxLocalRawBrightness(room.offset(CHEST_IN).west()) + ", at her "
                        + ow.getMaxLocalRawBrightness(room.above()) + ")");
        // her memory: the chest behind glass, the open door (one entry for both halves), not the hidden ones
        look(m, -90);
        BlockMemory.Entry ma = BlockMemory.get(m, dim, o.offset(A)), mb = BlockMemory.get(m, dim, o.offset(B)), md = BlockMemory.get(m, dim, o.offset(DOOR)),
                mu = BlockMemory.get(m, dim, o.offset(DOOR).above());
        SelfTest.check("sight: what she saw is in her memory as she saw it (the chest, the door open, one entry for the door), not what she didn't",
                ma != null && mb == null && md != null && "open=true".equals(md.state) && mu == null, ma + " | " + mb + " | " + md + " | " + mu);
        // look_around names blocks
        face(m, -90);
        String words = WorldTools.lookAroundNow(m);
        SelfTest.check("sight: look_around names the blocks she sees, with their state", words.contains("Around you:") && words.contains("Chest")
                && words.contains("open Oak Door"), words);
        // the ray visualiser
        SightShow.watch(m, OWNER, true);
        SightShow.last = null;
        local.maidbrain.senses.SightTuning.set(local.maidbrain.senses.SightTuning.Key.RECHECK, 0); // every block looked at, as when tuning by eye
        BlockSight.passive(m);
        local.maidbrain.senses.SightTuning.reset();
        Payloads.SightView v = SightShow.last;
        SightShow.watch(m, OWNER, false);
        boolean coded = false;
        if (v != null) {
            FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
            Payloads.SightView.CODEC.encode(buf, v);
            Payloads.SightView back = Payloads.SightView.CODEC.decode(buf);
            coded = back.rayOk().length == v.rayOk().length && back.status().length == v.status().length && back.bx()[0] == v.bx()[0];
        }
        int seenInView = 0;
        if (v != null) for (byte s : v.status()) if (s == BlockSight.Status.SEEN.ordinal() || s == BlockSight.Status.RECENT.ordinal()) seenInView++;
        SelfTest.check("sight: the ray visualiser gets her glance (lines, the blocks with what became of them) and it travels intact",
                v != null && v.rayOk().length > 0 && seenInView >= 2 && coded, v == null ? "nothing sent" : v.rayOk().length + " lines, " + v.status().length + " blocks, "
                        + seenInView + " seen");
        // 0.18.1: a passive glance at a scene she has just looked at tries no lines (all seen lately, or hidden from here)
        BlockSight.resetStats();
        BlockSight.glance(m, -90, 0, true, null);
        long again = BlockSight.linesSoFar();
        SelfTest.check("sight (0.18.1): a passive glance at what she has just seen looks again at nothing (seen lately, or hidden from about here)",
                again == 0, again + " lines; " + BlockSight.stats());
        // the time a glance takes, after the cubes are cached: looking afresh, and as her passive glances do
        BlockSight.resetStats();
        long t0 = System.nanoTime();
        for (int i = 0; i < 200; i++) BlockSight.glance(m, -90, 0, true, true, null);
        double ms = (System.nanoTime() - t0) / 1e6 / 200;
        String fresh = BlockSight.stats();
        BlockSight.resetStats();
        t0 = System.nanoTime();
        for (int i = 0; i < 200; i++) BlockSight.glance(m, -90, 0, true, null);
        double passive = (System.nanoTime() - t0) / 1e6 / 200;
        SelfTest.LOG.info("[SELFTEST] CALIBRATE block sight: {} ms a fresh glance facing the scene ({}); {} ms a passive one ({}); {} cubes cached",
                String.format(java.util.Locale.ROOT, "%.4f", ms), fresh, String.format(java.util.Locale.ROOT, "%.4f", passive), BlockSight.stats(), BlockSight.cached(ow));
        // 0.18.2: a full memory far away doesn't slow her glances (she looks only at what she remembers in the chunks in view)
        String dimHere = BlockMemory.dim(ow);
        for (int i = 0; i < 1000; i++) BlockMemory.put(m, dimHere, new BlockPos(500_000 + (i % 40) * 16, 0, (i / 40) * 16), Blocks.TORCH, Noticeable.Kind.LIGHT, 1, ow.getGameTime());
        double full = Double.MAX_VALUE, base = Double.MAX_VALUE; // the best of three runs each (a GC pause in one run doubled it once)
        for (int run = 0; run < 3; run++) {
            long t1 = System.nanoTime();
            for (int i = 0; i < 100; i++) BlockSight.glance(m, -90, 0, true, null);
            full = Math.min(full, (System.nanoTime() - t1) / 1e6 / 100);
        }
        for (int i = 0; i < 1000; i++) BlockMemory.gone(m, dimHere, new BlockPos(500_000 + (i % 40) * 16, 0, (i / 40) * 16));
        for (int run = 0; run < 3; run++) {
            long t1 = System.nanoTime();
            for (int i = 0; i < 100; i++) BlockSight.glance(m, -90, 0, true, null);
            base = Math.min(base, (System.nanoTime() - t1) / 1e6 / 100);
        }
        SelfTest.check("sight (0.18.2): 1,000 blocks remembered far away don't slow her glances", full < base * 1.5 + 0.01,
                String.format(java.util.Locale.ROOT, "%.4f ms against %.4f ms without them", full, base));
        SelfTest.check("sight: a glance takes well under a millisecond, fresh or passive (target 0.1 ms in play)", ms < 1.0 && passive < 1.0,
                String.format(java.util.Locale.ROOT, "%.4f ms fresh, %.4f ms passive", ms, passive));
        BlockMemory.Store back = BlockMemory.roundTrip(m);
        BlockMemory.Store now = BlockMemory.of(m);
        boolean same = back.size() == now.size() && now.size() > 0;
        for (BlockMemory.Entry x : now.all()) {
            BlockMemory.Entry y = null;
            for (BlockMemory.Entry z : back.in(x.dim)) if (z.pos == x.pos) y = z;
            if (y == null || y.block != x.block || !y.state.equals(x.state) || y.kind != x.kind || y.last != x.last) same = false;
        }
        SelfTest.check("sight: her memory of blocks is saved and read back the same", same, now.size() + " → " + back.size());
    }

    static void closeDoor(ServerLevel ow) {
        face(m, -90);
        BlockSight.eyesOpen(m);
        BlockSight.glancesPaused = true; // 0.19.1: a passive glance falling between the change and the hook would see it first
        changesBefore = BlockSight.changesSeen;
        door(ow, false);
    }

    static void doorSeen(ServerLevel ow) {
        BlockSight.glancesPaused = false;
        BlockMemory.Entry md = BlockMemory.get(m, BlockMemory.dim(ow), o.offset(DOOR));
        SelfTest.check("sight: a door closing in her view is in her memory at once (seen as it happened, not at her next glance)",
                md != null && "open=false".equals(md.state) && BlockSight.changesSeen > changesBefore, md + ", changes seen " + (BlockSight.changesSeen - changesBefore));
        // now she turns away, and the chest behind glass is taken while her back is turned
        face(m, 90);
        ow.setBlock(o.offset(A), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
    }

    static void behindHerBack(ServerLevel ow) {
        BlockMemory.Entry ma = BlockMemory.get(m, BlockMemory.dim(ow), o.offset(A));
        SelfTest.check("sight: a chest taken away behind her back is still there in her memory", ma != null, ma);
    }

    static void seenGone(ServerLevel ow) {
        String dim = BlockMemory.dim(ow);
        face(m, -90);
        int cubes = BlockSight.cached(ow);
        ow.setBlock(o.offset(H), Blocks.CHEST.defaultBlockState(), Block.UPDATE_CLIENTS); // in a cube she's looked through before
        BlockSight.Trace tr = look(m, -90);
        BlockSight.Status a = status(tr, o.offset(A)), h = status(tr, o.offset(H));
        SelfTest.check("sight: when she looks again she sees it's gone, and it leaves her memory", a == BlockSight.Status.GONE && BlockMemory.get(m, dim, o.offset(A)) == null,
                "status " + a);
        SelfTest.check("sight: a chest put in a cube already looked through is seen (the cube was looked through afresh)", cubes > 0 && h == BlockSight.Status.SEEN,
                cubes + " cubes cached; new chest " + h);
    }

    static void memory(MinecraftServer server, ServerLevel ow) {
        String dim = BlockMemory.dim(ow);
        long now = ow.getGameTime();
        BlockMemory.clear(dark);
        for (int i = 0; i < 300; i++) BlockMemory.put(dark, dim, new BlockPos(100_000 + i, 0, 0), Blocks.TORCH, Noticeable.Kind.LIGHT, 1, now - i);
        for (int i = 0; i < 900; i++) BlockMemory.put(dark, dim, new BlockPos(200_000 + i, 0, 0), Blocks.CHEST, Noticeable.Kind.CONTAINER, 5, now - i);
        BlockMemory.prune(dark, now, true);
        int heavy = 0;
        for (BlockMemory.Entry e : BlockMemory.of(dark).all()) if (e.weight == 5) heavy++;
        int cap = BlockMemory.cap();
        SelfTest.check("sight: past the cap she forgets the least important and oldest first (" + cap + " kept, all 900 containers among them)",
                BlockMemory.of(dark).size() == cap && heavy == 900, BlockMemory.of(dark).size() + " kept, " + heavy + " containers");
        BlockMemory.clear(dark);
        BlockPos home = room;
        dark.restrictTo(home, 16);
        dark.setHomeModeEnable(true);
        long old = now - BlockMemory.LOW_WEIGHT * 0 - 30_000;
        BlockPos far1 = new BlockPos(300_000, 0, 0), far2 = new BlockPos(300_010, 0, 0), far3 = new BlockPos(300_020, 0, 0);
        BlockMemory.put(dark, dim, far1, Blocks.TORCH, Noticeable.Kind.LIGHT, 1, old);
        BlockMemory.put(dark, dim, home.offset(3, 0, 0), Blocks.TORCH, Noticeable.Kind.LIGHT, 1, old);
        BlockMemory.put(dark, dim, far2, Blocks.CHEST, Noticeable.Kind.CONTAINER, 5, old);
        BlockMemory.put(dark, dim, far3, Blocks.TORCH, Noticeable.Kind.LIGHT, 1, now - 100);
        BlockMemory.prune(dark, now, false);
        boolean ok = BlockMemory.get(dark, dim, far1) == null && BlockMemory.get(dark, dim, home.offset(3, 0, 0)) != null && BlockMemory.get(dark, dim, far2) != null
                && BlockMemory.get(dark, dim, far3) != null;
        SelfTest.check("sight: a torch she hasn't seen for over a day away from home is forgotten; one at home, a chest, a torch seen lately are kept", ok,
                BlockMemory.of(dark).all());
        dark.setHomeModeEnable(false);
    }

    // ---- 0.19.0, phase 2 ----

    /** Her second scene, south of the first: a field (half ripe), a hut with a window, water, a fire and a hearth fire, armed TNT. */
    static final BlockPos FIRE = new BlockPos(4, 0, 5), HEARTH = new BlockPos(6, 0, 5), FIRE2 = new BlockPos(3, 0, 5), TNT = new BlockPos(4, 0, -5),
            HUT = new BlockPos(-6, 0, 0);

    static void build2(ServerLevel ow) {
        p2 = o.offset(2, 0, 20);
        int flags = Block.UPDATE_CLIENTS;
        BlockState air = Blocks.AIR.defaultBlockState(), dirt = Blocks.DIRT.defaultBlockState();
        for (int dx = -10; dx <= 12; dx++) {
            for (int dz = -8; dz <= 8; dz++) {
                ow.setBlock(p2.offset(dx, -1, dz), dirt, flags);
                for (int dy = 0; dy <= 6; dy++) ow.setBlock(p2.offset(dx, dy, dz), air, flags);
            }
        }
        BlockState farmland = Blocks.FARMLAND.defaultBlockState().setValue(net.minecraft.world.level.block.FarmBlock.MOISTURE, 7);
        for (int dx = 3; dx <= 8; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                ow.setBlock(p2.offset(dx, -1, dz), farmland, flags);
                ow.setBlock(p2.offset(dx, 0, dz), Blocks.WHEAT.defaultBlockState().setValue(net.minecraft.world.level.block.CropBlock.AGE, dx <= 5 ? 7 : 2), flags);
            }
        }
        for (int dx = -1; dx <= 1; dx++) for (int dz = 4; dz <= 5; dz++) ow.setBlock(p2.offset(dx, -1, dz), Blocks.WATER.defaultBlockState(), flags);
        // the hut: planks, 5 by 5 inside, ceiling 3 up, a window to the north
        BlockPos hc = p2.offset(HUT);
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                for (int dy = 0; dy <= 3; dy++) {
                    boolean shell = Math.abs(dx) == 3 || Math.abs(dz) == 3 || dy == 3;
                    if (shell) ow.setBlock(hc.offset(dx, dy, dz), Blocks.OAK_PLANKS.defaultBlockState(), flags);
                }
            }
        }
        ow.setBlock(hc.offset(0, 1, -3), Blocks.GLASS.defaultBlockState(), flags);
        ow.setBlock(p2.offset(HEARTH).below(), Blocks.NETHERRACK.defaultBlockState(), flags);
        ow.setBlock(p2.offset(HEARTH), Blocks.FIRE.defaultBlockState(), flags);
        ow.setBlock(p2.offset(FIRE), Blocks.FIRE.defaultBlockState(), flags);
        ow.setBlock(p2.offset(TNT), Blocks.TNT.defaultBlockState().setValue(net.minecraft.world.level.block.TntBlock.UNSTABLE, true), flags);
        // with Spore in the dev server: a patch of biomass, north-west of her
        Block biomass = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getOptional(net.minecraft.resources.ResourceLocation.parse("spore:biomass_block")).orElse(null);
        if (biomass != null) for (int dx = -2; dx <= 0; dx++) ow.setBlock(p2.offset(dx, 0, -6), biomass.defaultBlockState(), flags);
        spore = biomass != null;
        reimu = SelfTest.maid(ow, p2, "Reimu", OWNER);
        reimu.restrictTo(p2, 16);
        reimu.setHomeModeEnable(true);
        face(reimu, -90);
        local.maidbrain.world.Places.get(ow.getServer()).mark(OWNER, new local.maidbrain.world.Places.Place("the yard", BlockMemory.dim(ow), o, "", "test", 1));
    }

    static BlockMemory.Entry field(EntityMaid maid, ServerLevel ow) {
        return BlockMemory.get(maid, BlockMemory.dim(ow), p2.offset(3, 0, 0));
    }

    static void areas(MinecraftServer server, ServerLevel ow) {
        String dim = BlockMemory.dim(ow);
        BlockMemory.clear(reimu);
        look(reimu, -90);
        BlockMemory.Entry f = field(reimu, ow);
        int crops = 0;
        for (BlockMemory.Entry e : BlockMemory.of(reimu).all()) if (e.kind == Noticeable.Kind.CROP) crops++;
        int[] ripe = f == null ? new int[2] : f.ripeness();
        SelfTest.check("sight (0.19.0): a field she sees is one area in her memory (30 wheat crops, 15 of them ripe), counted once",
                f != null && f.isArea() && f.count() == 30 && crops == 1 && ripe[0] == 15 && ripe[1] == 30 && f == BlockMemory.get(reimu, dim, p2.offset(8, 0, 2)),
                f + ", " + crops + " crop entries, ripe " + ripe[0] + "/" + ripe[1] + "; " + local.maidbrain.senses.BlockWords.entry(f));
        // saved and read back: the area whole, each block's own stage kept; saved the 0.18 way (each block alone): gathered again
        BlockMemory.Store back = BlockMemory.roundTrip(reimu), old = BlockMemory.fromVersion1(reimu);
        BlockMemory.Entry fb = null, fo = null;
        for (BlockMemory.Entry e : back.all()) if (e.kind == Noticeable.Kind.CROP) fb = e;
        for (BlockMemory.Entry e : old.all()) if (e.kind == Noticeable.Kind.CROP) fo = e;
        SelfTest.check("sight: an area is saved and read back whole (each block's stage kept), and a 0.18 memory's blocks gather into it on loading",
                fb != null && fb.count() == 30 && fb.ripeness()[0] == 15 && back.size() == BlockMemory.of(reimu).size()
                        && fo != null && fo.count() == 30 && fo.ripeness()[0] == 15 && old.size() == BlockMemory.of(reimu).size(),
                "saved " + fb + " (" + back.size() + " entries), from 0.18 " + fo + " (" + old.size() + " entries, " + BlockMemory.of(reimu).size() + " now)");
        // patches join when a block between them is seen; another crop is its own area; mixed hazards are one patch
        BlockMemory.clear(dark);
        long now = ow.getGameTime();
        BlockPos x = new BlockPos(400_000, 64, 0);
        BlockMemory.put(dark, dim, x, Blocks.CARROTS, Noticeable.Kind.CROP, 4, now);
        BlockMemory.put(dark, dim, x.east(4), Blocks.CARROTS, Noticeable.Kind.CROP, 4, now);
        int two = BlockMemory.of(dark).size();
        BlockMemory.put(dark, dim, x.east(2), Blocks.CARROTS, Noticeable.Kind.CROP, 4, now);
        int one = BlockMemory.of(dark).size();
        BlockMemory.Entry joined = BlockMemory.get(dark, dim, x.east(4));
        int joinedCount = joined == null ? 0 : joined.count();
        BlockMemory.put(dark, dim, x.east(1), Blocks.POTATOES, Noticeable.Kind.CROP, 4, now);
        int potatoes = BlockMemory.of(dark).size();
        BlockMemory.put(dark, dim, x.south(10), Blocks.POWDER_SNOW, Noticeable.Kind.HAZARD, 8, now);
        BlockMemory.put(dark, dim, x.south(11), Blocks.WITHER_ROSE, Noticeable.Kind.HAZARD, 8, now);
        BlockMemory.Entry patch = BlockMemory.get(dark, dim, x.south(10));
        BlockMemory.gone(dark, dim, x.east(2));
        BlockMemory.Entry after = BlockMemory.get(dark, dim, x);
        SelfTest.check("sight: two carrot patches become one when she sees carrots between them; potatoes are their own; powder snow and a wither rose one hazard patch",
                two == 2 && one == 1 && joinedCount == 3 && joined == after && potatoes == 2 && patch != null && patch.count() == 2
                        && after != null && after.count() == 2 && BlockMemory.get(dark, dim, x.east(2)) == null,
                two + " → " + one + " (" + joinedCount + " carrots), with potatoes " + potatoes + ", hazards " + patch + ", one gone: " + after);
        BlockMemory.clear(dark);
        // her age words
        String[] ages = {local.maidbrain.senses.Ages.words(100_000, 6000, 100_000 - 100), local.maidbrain.senses.Ages.words(100_000, 6000, 100_000 - 500),
                local.maidbrain.senses.Ages.words(100_000, 6000, 100_000 - 3000), local.maidbrain.senses.Ages.words(100_000, 26_000, 100_000 - 5000),
                local.maidbrain.senses.Ages.words(100_000, 32_000, 100_000 - 20_000), local.maidbrain.senses.Ages.words(100_000, 32_000, 100_000 - 72_000)};
        SelfTest.check("sight: age words (just now, a little while ago, this morning, last night, yesterday evening, 3 days ago)",
                ages[0].equals("just now") && ages[1].equals("a little while ago") && ages[2].equals("this morning (about 3 hours ago)")
                        && ages[3].equals("last night") && ages[4].equals("yesterday evening") && ages[5].equals("3 days ago"), String.join(" | ", ages));
    }

    static void recall(MinecraftServer server, ServerLevel ow) {
        String wheat = WorldTools.recallSeen(reimu, "wheat", ""), ripe = WorldTools.recallSeen(reimu, "ripe wheat", "");
        SelfTest.check("sight (0.19.0): recall_seen answers from her memory: the field, how ripe, where, when", wheat.contains("a field of 30 Wheat Crops, 15 ripe")
                && wheat.contains("east of you") && wheat.contains("seen just now") && wheat.contains("her home area") && ripe.contains("a field of 30"), wheat + " || " + ripe);
        String door = WorldTools.recallSeen(m, "door", ""), none = WorldTools.recallSeen(m, "unicorn", ""), all = WorldTools.recallSeen(m, "", "");
        SelfTest.check("sight: recall_seen: the door as she last saw it (shut), nothing for what she never saw, a summary by kind",
                door.contains("shut Oak Door") && none.contains("don't remember seeing any \"unicorn\"") && all.contains("by kind") && all.contains("container"),
                door + " || " + none + " || " + all);
        String yard = WorldTools.recallSeen(m, "chests", "the yard");
        int chests = yard.split("a Chest", -1).length - 1;
        SelfTest.check("sight: recall_seen at a household place: only the chests there (2, not the one 44 blocks off)", chests == 2 && yard.contains("at the yard"), yard);
        String contents = WorldTools.contents(m, "the yard");
        SelfTest.check("sight: place_contents names the containers she has seen there but never looked into", contents.contains("You've also seen 2 containers there")
                && contents.contains("2 Chest"), contents);
    }

    static void placeLook(MinecraftServer server, ServerLevel ow) {
        String out = local.maidbrain.senses.PlaceLook.of(reimu).words();
        String yard = local.maidbrain.senses.PlaceLook.of(m).words();
        BlockPos hc = p2.offset(HUT);
        reimu.moveTo(hc.getX() + 0.5, hc.getY(), hc.getZ() + 0.5, 0, 0);
        String hut = local.maidbrain.senses.PlaceLook.of(reimu).words();
        String around = WorldTools.lookAroundNow(reimu);
        reimu.moveTo(p2.getX() + 0.5, p2.getY(), p2.getZ() + 0.5, 0, 0);
        String cave = local.maidbrain.senses.PlaceLook.of(dark).words();
        SelfTest.check("sight (0.19.0): the look of a place: outdoors with water to the south; a small room with a window to the north; "
                        + "the dark stone box a large cave; look_around says it",
                out.startsWith("outdoors") && out.contains("water to the south") && yard.startsWith("outdoors")
                        && hut.startsWith("indoors, a small room (about 5 by 5 blocks, ceiling 3 up)") && hut.contains("a window to the north") && !hut.contains("doorway")
                        && cave.startsWith("a large cave, rock all round") && !cave.contains("open to") && cave.endsWith("; dark")
                        && around.contains("Where you are: indoors, a small room"),
                out + " || " + yard + " || " + hut + " || " + cave + " || " + around);
    }

    static List<local.maidbrain.report.ReportStore.Entry> hazardReports(MinecraftServer server) {
        return local.maidbrain.report.ReportStore.get(server).of(OWNER, reimu.getUUID()).stream().filter(e -> e.kind().equals("hazard")).toList();
    }

    private static int hazardsBefore;
    private static boolean spore;

    static void hazards(MinecraftServer server, ServerLevel ow) {
        BlockMemory.clear(reimu); // her earlier looks saw them already (and reported them)
        local.maidbrain.senses.Hazards.reset();
        hazardsBefore = hazardReports(server).size();
        look(reimu, 0); // south: the fire, the hearth fire
        look(reimu, 180); // north: the armed TNT (and with Spore, the biomass)
        List<local.maidbrain.report.ReportStore.Entry> all = hazardReports(server);
        List<String> rs = all.subList(hazardsBefore, all.size()).stream().map(e -> e.text().getString()).toList();
        boolean fire = rs.stream().anyMatch(t -> t.startsWith("Fire at her home area: 1 block burning")),
                tnt = rs.stream().anyMatch(t -> t.startsWith("Saw an armed explosive at her home area: a TNT")),
                infection = rs.stream().anyMatch(t -> t.startsWith("Infection at her home area: 3 blocks infested"));
        SelfTest.check("sight (0.19.0): she reports a fire at home at once (not the hearth fire on netherrack), armed TNT"
                        + (spore ? ", infection (Spore's biomass)" : " (no Spore here: no infection check)"),
                rs.size() == (spore ? 3 : 2) && fire && tnt && (!spore || infection), rs);
    }

    static void moreFire(ServerLevel ow) {
        ow.setBlock(p2.offset(FIRE2), Blocks.FIRE.defaultBlockState(), Block.UPDATE_CLIENTS);
    }

    static void hazardsAgain(MinecraftServer server, ServerLevel ow) {
        look(reimu, 0);
        int n = hazardReports(server).size() - hazardsBefore;
        String ctx = local.maidbrain.context.MaidContext.valueFor("maidbrain_hazards", reimu);
        String place = local.maidbrain.context.MaidContext.valueFor("maidbrain_place", reimu);
        SelfTest.check("sight: the fire spreading isn't reported again within the cooldown; her context has the hazards and where she is",
                n == (spore ? 3 : 2) && ctx.contains("fire") && ctx.contains("2 blocks burning") && ctx.contains("armed TNT") && (!spore || ctx.contains("infection"))
                        && place.startsWith("outdoors"),
                n + " reports; hazards: " + ctx + "; place: " + place);
    }

    // ---- 0.19.1, check_seen's comparison ----

    private static net.minecraft.nbt.CompoundTag fieldSnap, tntSnap;

    /** How she remembers the field and the TNT now; then some wheat ripens, one crop is trampled and the TNT taken away. */
    static void checkBefore(ServerLevel ow) {
        String dim = BlockMemory.dim(ow);
        BlockMemory.clear(reimu);
        look(reimu, -90); // the field, east
        look(reimu, 180); // the TNT, north
        fieldSnap = local.maidbrain.senses.Recall.snapshot(reimu, "wheat", dim, p2.offset(5, 0, 0), local.maidbrain.senses.Recall.CHECK_RADIUS);
        tntSnap = local.maidbrain.senses.Recall.snapshot(reimu, "tnt", dim, p2.offset(TNT), local.maidbrain.senses.Recall.CHECK_RADIUS);
        for (int dz = -2; dz <= 2; dz++) ow.setBlock(p2.offset(6, 0, dz), Blocks.WHEAT.defaultBlockState().setValue(net.minecraft.world.level.block.CropBlock.AGE, 7), Block.UPDATE_CLIENTS);
        ow.setBlock(p2.offset(8, 0, 2), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        ow.setBlock(p2.offset(TNT), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        face(reimu, 0); // turned south, she doesn't see it happen (nor do her passive glances)
    }

    static void checkAfter(ServerLevel ow) {
        // her old memory first: recall says it's as she saw it
        long from = ow.getGameTime();
        look(reimu, -90);
        look(reimu, 180);
        String field = local.maidbrain.senses.Recall.checked(reimu, fieldSnap, from), tnt = local.maidbrain.senses.Recall.checked(reimu, tntSnap, from);
        SelfTest.check("sight (0.19.1): check_seen's comparison: the field grew riper and lost a crop; the TNT she remembered is gone",
                field.startsWith("a field of 29 Wheat Crops, 20 ripe (it was a field of 30 Wheat Crops, 15 ripe when you saw it ")
                        && tnt.equals("an armed TNT that you remembered: gone now"), field + " || " + tnt);
        String tntMaster = local.maidbrain.senses.Recall.checked(reimu, tntSnap, from, local.maidbrain.senses.Recall.Voice.MASTER),
                tntJournal = local.maidbrain.senses.Recall.checked(reimu, tntSnap, from, local.maidbrain.senses.Recall.Voice.JOURNAL),
                fieldJournal = local.maidbrain.senses.Recall.checked(reimu, fieldSnap, from, local.maidbrain.senses.Recall.Voice.JOURNAL);
        SelfTest.check("sight (0.21.4): the same comparison for her master (\"she remembered\") and her journal (no subject)",
                tntMaster.equals("an armed TNT that she remembered: gone now") && tntJournal.equals("an armed TNT seen there before: gone")
                        && fieldJournal.startsWith("a field of 29 Wheat Crops, 20 ripe (was a field of 30 Wheat Crops, 15 ripe when seen "),
                tntMaster + " || " + tntJournal + " || " + fieldJournal);
        BlockMemory.Entry f = field(reimu, ow);
        String fresh = WorldTools.recallSeen(reimu, "wheat", "");
        long last = f == null ? 0 : f.last;
        if (f != null) f.last = ow.getGameTime() - 7000;
        String old = WorldTools.recallSeen(reimu, "wheat", "");
        if (f != null) f.last = last;
        SelfTest.check("sight: recall_seen says crops seen over a quarter of a day ago may well have changed, and offers check_seen; seen just now, not",
                !fresh.contains("may well have changed") && old.contains("may well have changed") && old.contains("check_seen goes and looks"), fresh + " || " + old);
    }

    // ---- 0.20.0, seeing creatures ----

    static final BlockPos HUSK_FRONT = new BlockPos(5, 0, -1), HUSK_HUT = new BlockPos(-11, 0, 0), HUSK_BEHIND = new BlockPos(-2, 0, 1);
    static final List<net.minecraft.world.entity.Entity> SPAWNED = new java.util.ArrayList<>();
    static net.minecraft.world.entity.monster.Husk front, hut, behind;

    static net.minecraft.world.entity.monster.Husk husk(ServerLevel ow, BlockPos at) {
        var h = net.minecraft.world.entity.EntityType.HUSK.create(ow);
        h.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        h.setNoAi(true);
        h.setSilent(true);
        ow.addFreshEntity(h);
        SPAWNED.add(h);
        return h;
    }

    /** Three Husks: one in front of her (east), one behind the hut (west), one right behind her; she looks east. */
    static void creatures(ServerLevel ow) {
        BlockSight.glancesPaused = true; // the glances below are the test's own, at known moments and directions
        face(reimu, -90);
        local.maidbrain.senses.Tracks.TEST_FROM_SIGHT.put(reimu.getUUID(), true);
        local.maidbrain.senses.Tracks.clear(reimu);
        ow.setBlock(p2.offset(HUSK_HUT).below(), Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        for (int dy = 0; dy <= 2; dy++) ow.setBlock(p2.offset(HUSK_HUT).above(dy), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        front = husk(ow, p2.offset(HUSK_FRONT));
        hut = husk(ow, p2.offset(HUSK_HUT));
        behind = husk(ow, p2.offset(HUSK_BEHIND));
        reimu.setHealth(reimu.getMaxHealth());
    }

    static void creaturesSeen(MinecraftServer server, ServerLevel ow) {
        face(reimu, -90);
        local.maidbrain.senses.Sight.glance(reimu, -90, 0, true, null);
        long now = ow.getGameTime();
        var mem = local.maidbrain.senses.Tracks.snapshot(reimu);
        var tf = mem.get(front.getUUID());
        SelfTest.check("sight (0.20.0): her passive glance takes in the Husk in front of her (made out, a hostile), not the one behind the hut or the one behind her",
                tf != null && tf.madeOut && tf.hostile && "a Husk".equals(tf.what) && !mem.containsKey(hut.getUUID()) && !mem.containsKey(behind.getUUID()),
                mem.values().stream().map(t -> t.what + (t.madeOut ? "" : "?")).toList());
        List<String> mc = List.of("minecraft");
        int before = local.maidbrain.report.ReportStore.get(server).of(OWNER, reimu.getUUID()).size();
        int found = local.maidbrain.report.ReportTriggers.checkThreats(reimu, mc, 16);
        var rs = local.maidbrain.report.ReportStore.get(server).of(OWNER, reimu.getUUID());
        String report = rs.size() > before ? rs.getLast().text().getString() : "";
        String ctx = local.maidbrain.context.MaidContext.threatsSeen(reimu, mc);
        var safety = local.maidbrain.world.Safety.threats(reimu, 16);
        int sensor = local.maidbrain.senses.Tracks.hostilesInSight(reimu, now);
        // only noticed, not made out: "someone" at the side of her view isn't a threat she knows of
        var tb0 = local.maidbrain.senses.Sight.glance(reimu, 0, 0, false, null); // south: the Husk behind her, at the side
        boolean noticedOnly = local.maidbrain.senses.Tracks.snapshot(reimu).get(behind.getUUID()) != null
                && !local.maidbrain.senses.Tracks.snapshot(reimu).get(behind.getUUID()).madeOut;
        boolean safetyStill = local.maidbrain.world.Safety.threats(reimu, 16).size() == 1;
        local.maidbrain.senses.Tracks.of(reimu).all().removeIf(t -> t.id.equals(behind.getUUID()));
        SelfTest.check("sight: a Husk only noticed at the side of her view (\"someone\") isn't a threat she knows of", noticedOnly && safetyStill,
                tb0.stream().map(s -> s.what()).toList() + " | " + safetyStill);
        SelfTest.check("sight: the threat report, her context's threats, getting to safety and the routines' sensor know only the Husk she saw",
                found == 1 && report.equals("Saw a Husk (5 blocks east).") && ctx.startsWith("a Husk, last seen 5 blocks east of her just now")
                        && safety.size() == 1 && safety.getFirst() == front && sensor == 1,
                found + " | " + report + " | " + ctx + " | " + safety.size() + " | " + sensor);
        local.maidbrain.senses.Tracks.TEST_FROM_SIGHT.put(reimu.getUUID(), false);
        int scanned = local.maidbrain.world.Safety.threats(reimu, 16).size();
        local.maidbrain.senses.Tracks.TEST_FROM_SIGHT.put(reimu.getUUID(), true);
        SelfTest.check("sight: switched back (senses.threatsFromSight off), getting to safety scans as before: all three Husks", scanned == 3, scanned);
    }

    /** The Husk behind her hits her. */
    static void felt(ServerLevel ow) {
        reimu.setInvulnerable(false);
        reimu.hurt(ow.damageSources().mobAttack(behind), 1f);
    }

    static void feltKnown(ServerLevel ow) {
        var tb = local.maidbrain.senses.Tracks.snapshot(reimu).get(behind.getUUID());
        var safety = local.maidbrain.world.Safety.threats(reimu, 16);
        String ctx = local.maidbrain.context.MaidContext.threatsSeen(reimu, List.of("minecraft"));
        SelfTest.check("sight: the Husk behind her is known once it hits her (felt, up close: she knows what it is), unseen",
                tb != null && tb.felt > 0 && tb.sightings == 0 && tb.madeOut && safety.contains(behind) && safety.size() == 2 && ctx.contains("a Husk, felt right by her")
                        || tb != null && tb.felt > 0 && tb.sightings == 0 && tb.madeOut && safety.contains(behind) && safety.size() == 2 && ctx.contains("a Husk, felt "),
                (tb == null ? "no track" : tb.what + " felt " + tb.felt + " seen " + tb.sightings) + " | " + safety.size() + " | " + ctx);
        reimu.setHealth(reimu.getMaxHealth());
    }

    /** She turns west: the Husk behind her is seen now; the one behind the hut still isn't; recall, the visualiser. */
    static void turned(MinecraftServer server, ServerLevel ow) {
        face(reimu, 90);
        SightShow.watch(reimu, OWNER, true);
        BlockSight.passive(reimu);
        var view = SightShow.last;
        SightShow.watch(reimu, OWNER, false);
        var mem = local.maidbrain.senses.Tracks.snapshot(reimu);
        var tb = mem.get(behind.getUUID());
        int made = 0, hidden = 0;
        if (view != null) for (byte b : view.cstatus()) {
            if (b == local.maidbrain.senses.Sight.Status.MADE_OUT.ordinal()) made++;
            if (b == local.maidbrain.senses.Sight.Status.HIDDEN.ordinal()) hidden++;
        }
        SelfTest.check("sight: turned west she sees the Husk that hit her; the one behind the hut stays hidden (the visualiser shows both)",
                tb != null && tb.sightings > 0 && !mem.containsKey(hut.getUUID()) && made >= 1 && hidden >= 1,
                (tb == null ? "no track" : tb.what + " seen " + tb.sightings) + " | boxes made out " + made + ", hidden " + hidden);
        String husk = WorldTools.recallSeen(reimu, "husk", ""), hostile = WorldTools.recallSeen(reimu, "hostiles", "");
        SelfTest.check("sight: recall_seen for creatures: where she last saw each Husk and when", husk.contains("Creatures you remember seeing")
                        && husk.contains("a Husk, last seen") && hostile.contains("a Husk, last seen"), husk + " || " + hostile);
        String master = local.maidbrain.senses.Tracks.masterSeen(reimu, ow.getGameTime());
        SelfTest.check("sight: her master line says she hasn't seen her master lately (the test's master is nowhere near)",
                master.equals(" (you haven't seen your master lately)"), master);
    }

    /** Forgetting by kind, habituation: an item on the ground goes sooner than a Husk. */
    static void forgetting(ServerLevel ow) {
        long now = ow.getGameTime();
        double used = local.maidbrain.senses.Tracks.familiarity(reimu, "minecraft:husk", now);
        var item = new net.minecraft.world.entity.item.ItemEntity(ow, p2.getX() - 1.5, p2.getY() + 0.1, p2.getZ() + 0.5,
                new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.WHEAT, 3));
        item.setNoGravity(true);
        item.setDeltaMovement(0, 0, 0);
        item.setPickUpDelay(32767);
        ow.addFreshEntity(item);
        SPAWNED.add(item);
        local.maidbrain.senses.Sight.glance(reimu, 90, 0, false, null);
        var mem = local.maidbrain.senses.Tracks.snapshot(reimu);
        boolean saw = mem.containsKey(item.getUUID());
        local.maidbrain.senses.Tracks.age(reimu, item.getUUID(), 700);
        local.maidbrain.senses.Tracks.age(reimu, behind.getUUID(), 700);
        local.maidbrain.senses.Tracks.age(reimu, front.getUUID(), 7000);
        local.maidbrain.senses.Tracks.prune(reimu, now);
        mem = local.maidbrain.senses.Tracks.snapshot(reimu);
        SelfTest.check("sight: she gets used to a kind (2 Husks seen: familiarity about 2); forgets an item unseen 35 s, keeps a Husk unseen as long, "
                        + "forgets one unseen 6 minutes", used > 1.5 && saw && !mem.containsKey(item.getUUID()) && mem.containsKey(behind.getUUID())
                        && !mem.containsKey(front.getUUID()),
                "familiarity " + used + ", item seen " + saw + ", left: " + mem.values().stream().map(t -> t.what + "/" + (t.id.equals(front.getUUID()) ? "front"
                        : t.id.equals(behind.getUUID()) ? "behind" : t.id.equals(hut.getUUID()) ? "hut" : "other") + "/age " + (now - t.last) + "/felt " + t.felt
                        + "/hostile " + t.hostile).toList());
    }

    static final List<net.minecraft.world.entity.animal.Cow> COWS = new java.util.ArrayList<>();

    /** A pen's worth: 50 cows north of her. */
    static void cows(ServerLevel ow) {
        for (int dx = 2; dx <= 11; dx++) {
            for (int dz = -8; dz <= -4; dz++) {
                var c = net.minecraft.world.entity.EntityType.COW.create(ow);
                c.moveTo(p2.getX() + dx + 0.5, p2.getY(), p2.getZ() + dz + 0.5, 0, 0);
                c.setNoAi(true);
                c.setSilent(true);
                ow.addFreshEntity(c);
                SPAWNED.add(c);
                COWS.add(c);
            }
        }
    }

    static void cowsCost(ServerLevel ow) {
        local.maidbrain.senses.Sight.resetStats();
        face(reimu, 180);
        for (int i = 0; i < 100; i++) local.maidbrain.senses.Sight.glance(reimu, 180, 0, true, null);
        double ms = local.maidbrain.senses.Sight.msEach();
        String stats = local.maidbrain.senses.Sight.stats();
        var mem = local.maidbrain.senses.Tracks.snapshot(reimu);
        int cows = 0;
        for (var c : COWS) if (mem.containsKey(c.getUUID())) cows++;
        SelfTest.LOG.info("[SELFTEST] CALIBRATE creature sight, 50 cows: {}", stats);
        SelfTest.check("sight: 50 cows in view: she takes them all in over her glances (lines capped, cows seen a moment ago not looked at again), "
                + "at a cost a glance can carry", cows >= 45 && ms < 0.5 && stats.contains("not looked at again"), cows + " cows; " + stats);
    }

    static void cleanup(ServerLevel ow) {
        BlockSight.glancesPaused = false;
        for (var e : SPAWNED) e.discard();
        SPAWNED.clear();
        COWS.clear();
        if (reimu != null) local.maidbrain.senses.Tracks.TEST_FROM_SIGHT.remove(reimu.getUUID());
        if (m != null) m.discard();
        if (dark != null) dark.discard();
        if (reimu != null) reimu.discard();
        if (p2 != null) {
            for (BlockPos p : List.of(FIRE, FIRE2, HEARTH, TNT)) ow.setBlock(p2.offset(p), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            for (int dx = -2; dx <= 0; dx++) ow.setBlock(p2.offset(dx, 0, -6), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            local.maidbrain.world.Places.get(ow.getServer()).forget(OWNER, "the yard");
            local.maidbrain.senses.Hazards.reset();
        }
        ow.setDayTime(dayTime);
        if (wasRaining) ow.setWeatherParameters(0, 6000, true, false);
        int x = o.getX(), z = o.getZ();
        for (int cx = (x - 16) >> 4; cx <= (x + 20) >> 4; cx++) for (int cz = (z - 56) >> 4; cz <= (z + 56) >> 4; cz++) ow.setChunkForced(cx, cz, false);
    }
}
