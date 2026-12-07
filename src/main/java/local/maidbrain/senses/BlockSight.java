package local.maidbrain.senses;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import local.maidbrain.MaidBrainConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Her eyes for blocks (0.18.0, roadmap step 8 layer 2, phase 1): in one glance, the blocks that matter (the
 * noticeable-blocks data map and rules, {@link BlockKinds}) that she can actually see, and her memory of them
 * ({@link BlockMemory}) brought up to date.
 * <ul>
 * <li><b>Candidates without scanning:</b> each 16-block cube of a loaded chunk near enough and roughly in view answers
 * from its palette whether it might hold such a block ({@code LevelChunkSection.maybeHas}); only those are scanned, and
 * the exposed ones found (a face not against a solid block) are kept until a block in the cube or on its border
 * changes ({@link #changed}, from a small mixin on {@code LevelChunk.setBlockState}).</li>
 * <li><b>In view:</b> within her field of view (layer 1's angles: a centre where she tells what it is, a side where
 * she only notices something nearer), near enough for its size, the light at the face she'd see (unless it gives
 * off light) and the weather.</li>
 * <li><b>Seen:</b> lines from her eyes to the faces turned towards her (then its middle), through the game's visual
 * shapes as in layer 1 (glass, panes and bars see-through; walls and leaves not); one that ends on the block, or gets
 * there unhindered, counts. A budget of lines per glance, nearest and most central first.</li>
 * <li><b>When:</b> a passive glance every {@code senses.glanceTicks} wherever her head points; look_around's four
 * quarter turns; and the glances on errand arrivals. A change to a block in her view while she watches is seen at
 * once.</li>
 * </ul>
 * Only the centre of her view puts things in her memory; something at the side is only noticed.
 */
public final class BlockSight {
    /** What became of one block in a glance. */
    public enum Status {
        /** Seen and told apart (in her memory now). */
        SEEN,
        /** Something there at the side of her view; not told apart. */
        SIDE,
        /** Too far for its size. */
        FAR,
        /** Near enough in good light, too far in this light. */
        DARK,
        /** Outside her field of view. */
        OUT,
        /** No clear line to it. */
        HIDDEN,
        /** Left for her next glance (the budget of lines ran out). */
        BUDGET,
        /** Seen to be gone (a block she remembered isn't there any more). */
        GONE,
        /** 0.18.1: seen lately just as she remembers it; not looked at again until {@code recheckTicks} have passed. */
        RECENT
    }

    /** One block she looked at. {@code kind} is null for a remembered block that's gone. */
    public record Look(BlockPos pos, BlockState state, @Nullable BlockKinds.Result kind, double distance, Status status) {}

    /** What one glance did, for the ray visualiser: every line (its end, and whether it got through), every block. */
    public static final class Trace {
        public final List<double[]> rays = new ArrayList<>();
        public final List<Look> looks = new ArrayList<>();
        public int linesUsed, candidates;
        public long nanos;
        static final int MAX_LOOKS = 1024, MAX_RAYS = 512;

        void ray(Vec3 end, boolean ok) {
            if (rays.size() < MAX_RAYS) rays.add(new double[]{end.x, end.y, end.z, ok ? 1 : 0});
        }

        void look(Look l) {
            if (looks.size() < MAX_LOOKS) looks.add(l);
        }
    }

    /** The bounding sphere of a 16-block cube. */
    static final double CUBE_RADIUS = Math.sqrt(3) * 8;

    /**
     * 0.18.2: what a cube holds, worked out once when it's looked through (it's looked through afresh when any block in
     * it changes): each exposed block that matters, its state, kind, outline, size, whether it gives off light, and its
     * state as her memory keeps it.
     */
    static final class Cube {
        final long[] pos;
        final BlockState[] st;
        final BlockKinds.Result[] kind;
        final AABB[] box;
        final double[] size;
        final boolean[] emits;
        final String[] state;

        Cube(int n) {
            pos = new long[n];
            st = new BlockState[n];
            kind = new BlockKinds.Result[n];
            box = new AABB[n];
            size = new double[n];
            emits = new boolean[n];
            state = new String[n];
        }
    }

    private static final Cube NONE = new Cube(0);
    private static final AABB FULL = new AABB(0, 0, 0, 1, 1, 1);
    /** Most cached cubes per level before the cache starts over. */
    static final int MAX_CUBES = 200_000;
    /** Most changed blocks looked at per tick, and lines per maid per tick for them. */
    static final int CHANGES_PER_TICK = 2048, CHANGE_LINES = 32;
    /** 0.18.1: a hidden block isn't tried again from within this distance of where she tried it (squared, blocks). */
    static final double HIDDEN_MOVE_SQ = 4;

    /** Per level, per cube (SectionPos key): the exposed blocks that matter in it, packed. */
    private static final Map<ServerLevel, Long2ObjectOpenHashMap<Cube>> CUBES = new WeakHashMap<>();
    /** Per level, the blocks changed since the last tick (only while some maid has her eyes open). */
    private static final Map<ServerLevel, LongOpenHashSet> CHANGED = new WeakHashMap<>();
    private record OffThread(ServerLevel level, long pos) {}
    private static final ConcurrentLinkedQueue<OffThread> OFF_THREAD = new ConcurrentLinkedQueue<>();
    /** Maids with their eyes open: passive glances on, seen lately. */
    private static final Set<EntityMaid> EYES_OPEN = Collections.newSetFromMap(new WeakHashMap<>());
    /**
     * 0.18.1: per maid, the blocks her lines lately failed to reach, and (0.18.3) those seen only at the side of her view:
     * when, from where her eyes were, and which (tick, x, y, z, 0 hidden / 1 side).
     */
    private static final Map<EntityMaid, Long2ObjectOpenHashMap<double[]>> HIDDEN_FROM = new WeakHashMap<>();

    /** Changes seen as they happened, since the server started (tests). */
    public static int changesSeen;
    // timing, for the tuning command and the self-test's calibration (0.18.1: lines and cube scans apart)
    private static long glances, glanceNanos, linesTotal, lineNanos, scanNanos, scans, skipped, candTotal;

    private BlockSight() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(BlockSight::onEntityTick);
        NeoForge.EVENT_BUS.addListener(BlockSight::onServerTick);
        NeoForge.EVENT_BUS.addListener((ChunkEvent.Unload e) -> {
            if (e.getLevel() instanceof ServerLevel sl) forgetChunk(sl, e.getChunk().getPos().x, e.getChunk().getPos().z);
        });
        NeoForge.EVENT_BUS.addListener((LevelEvent.Unload e) -> {
            if (e.getLevel() instanceof ServerLevel sl) {
                CUBES.remove(sl);
                CHANGED.remove(sl);
            }
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> {
            CUBES.clear();
            CHANGED.clear();
            OFF_THREAD.clear();
            EYES_OPEN.clear();
            SightTuning.reset();
        });
    }

    public static boolean enabled() {
        try {
            return MaidBrainConfig.BLOCK_SIGHT.get();
        } catch (IllegalStateException e) {
            return true;
        }
    }

    static boolean glancesOn() {
        try {
            return MaidBrainConfig.GLANCES.get();
        } catch (IllegalStateException e) {
            return true;
        }
    }

    /**
     * 0.24.6: a block she changed, broke, placed, opened or closed herself (a game event that names her as its cause): she
     * knows how it is now without looking, as she knows her own chest and door aren't news. Planner's reading of a
     * half-hour Harvest: she cut a crop outside the middle of her view and still remembered it ripe, and her memory of a
     * field is where the next run's expectation starts. Only for a maid who remembers blocks at all; not news to her.
     */
    public static void ownHand(EntityMaid maid, ServerLevel level, BlockPos pos) {
        if (!enabled() || !maid.hasData(BlockMemory.DATA.get()) || !level.isLoaded(pos)) return;
        BlockState st = level.getBlockState(pos);
        if (st.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) && st.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER) {
            pos = pos.below(); // a door's or tall plant's entry is its lower half
            st = level.getBlockState(pos);
        }
        String dim = BlockMemory.dim(level);
        BlockKinds.Result kind = noticeable(st) ? BlockKinds.of(st.getBlock()) : null;
        if (kind != null) BlockMemory.seen(maid, dim, pos, st, kind, level.getGameTime());
        else BlockMemory.gone(maid, dim, pos);
    }

    /** A block she'd notice at all (the data map or the rules give it a kind and some weight). */
    public static boolean noticeable(BlockState st) {
        if (st.isAir()) return false;
        // one entry per door, tall plant or bed: a door's lower half (its lines go to both halves), a bed's foot
        if (st.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) && st.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER) return false;
        if (st.hasProperty(BlockStateProperties.BED_PART) && st.getValue(BlockStateProperties.BED_PART) == BedPart.HEAD) return false;
        BlockKinds.Result r = BlockKinds.of(st.getBlock());
        return r != null && r.weight() > 0;
    }

    // ---- one glance ----

    /** Where she is, for this glance: the weather's visibility, water, blindness. */
    record Eyes(EntityMaid maid, ServerLevel level, Vec3 eye, double visibility, boolean underWater, boolean blind, boolean nightVision) {
        static Eyes of(EntityMaid maid, ServerLevel level) {
            double vis = 1;
            try {
                vis = Weather.visibility(maid); // 0.18.3: the visibility alone, kept 100 ticks
            } catch (RuntimeException ignored) {
            }
            return new Eyes(maid, level, maid.getEyePosition(), vis, maid.isUnderWater(),
                    maid.hasEffect(MobEffects.BLINDNESS) || maid.hasEffect(MobEffects.DARKNESS), maid.hasEffect(MobEffects.NIGHT_VISION));
        }
    }

    /** A block worth lines in this glance. */
    record Cand(BlockPos pos, BlockState state, @Nullable BlockKinds.Result kind, AABB box, double dist, double angle, boolean centre, boolean recent) {
        /** Lines go to the nearest and most central first; blocks of little weight count as twice as far. */
        double priority() {
            return dist * (1 + angle) * (kind != null && kind.weight() <= BlockMemory.LOW_WEIGHT ? 2 : 1);
        }
    }

    /**
     * One glance along {@code yaw}/{@code pitch} (degrees, the game's own). {@code remember}: what she sees goes into
     * her memory (and what she sees gone comes out). Returns what she saw (SEEN, SIDE, GONE); {@code trace} gets it all.
     */
    public static List<Look> glance(EntityMaid maid, float yaw, float pitch, boolean remember, @Nullable Trace trace) {
        return glance(maid, yaw, pitch, remember, false, trace);
    }

    /**
     * {@code fresh}: every block in view is looked at now (look_around, errand arrivals, tests); otherwise (passive
     * glances) a block seen lately as she remembers it, or hidden from about the same spot lately, isn't looked at
     * again for {@code recheckTicks} (0.18.1: most of a passive glance's lines went to the same blocks every time).
     */
    public static List<Look> glance(EntityMaid maid, float yaw, float pitch, boolean remember, boolean fresh, @Nullable Trace trace) {
        if (!(maid.level() instanceof ServerLevel level) || maid.isSleeping() || !enabled()) return List.of();
        int recheck = fresh ? 0 : SightTuning.recheckTicks();
        long t0 = System.nanoTime();
        Eyes eyes = Eyes.of(maid, level);
        Vec3 eye = eyes.eye();
        Vec3 look = Vec3.directionFromRotation(pitch, yaw);
        double range = SightTuning.range(), centre = SightTuning.centre(), side = SightTuning.side();
        String dim = BlockMemory.dim(level);
        long now = level.getGameTime();
        List<Cand> cands = new ArrayList<>();
        BlockMemory.Store mem = maid.hasData(BlockMemory.DATA.get()) ? BlockMemory.of(maid) : null;
        Long2ObjectOpenHashMap<Cube> cache = CUBES.computeIfAbsent(level, l -> new Long2ObjectOpenHashMap<>());
        double angle = SightTuning.angle();
        int r = (int) Math.ceil(range);
        int minS = level.getMinSection(), maxS = level.getMaxSection() - 1;
        for (int sx = ((int) Math.floor(eye.x) - r) >> 4; sx <= ((int) Math.floor(eye.x) + r) >> 4; sx++) {
            for (int sz = ((int) Math.floor(eye.z) - r) >> 4; sz <= ((int) Math.floor(eye.z) + r) >> 4; sz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(sx, sz);
                if (chunk == null) continue;
                for (int sy = Math.max(minS, ((int) Math.floor(eye.y) - r) >> 4); sy <= Math.min(maxS, ((int) Math.floor(eye.y) + r) >> 4); sy++) {
                    long key = SectionPos.asLong(sx, sy, sz);
                    Cube cu = cache.get(key);
                    if (cu == NONE) continue; // nothing there: no maths (0.18.2)
                    double cx = sx * 16 + 8 - eye.x, cy = sy * 16 + 8 - eye.y, cz = sz * 16 + 8 - eye.z;
                    double d = Math.sqrt(cx * cx + cy * cy + cz * cz);
                    if (d - CUBE_RADIUS > range) continue;
                    if (d > CUBE_RADIUS) {
                        double a = Math.acos(clamp((look.x * cx + look.y * cy + look.z * cz) / d));
                        if (a - Math.asin(CUBE_RADIUS / d) > side) continue;
                    }
                    if (cu == null) cu = cube(cache, level, chunk, sy, key);
                    for (int i = 0; i < cu.pos.length; i++) {
                        Cand c = consider(eyes, look, cu, i, range, centre, side, angle, dim, mem, now, recheck, trace);
                        if (c != null) cands.add(c);
                    }
                }
                // blocks she remembers in this chunk that aren't anything that matters now: she sees them gone if she looks
                it.unimi.dsi.fastutil.longs.LongArrayList remembered = mem == null ? null : mem.inChunk(dim, net.minecraft.world.level.ChunkPos.asLong(sx, sz));
                if (remembered != null) {
                    for (int i = 0; i < remembered.size(); i++) {
                        long p = remembered.getLong(i);
                        double dx = BlockPos.getX(p) + 0.5 - eye.x, dy = BlockPos.getY(p) + 0.5 - eye.y, dz = BlockPos.getZ(p) + 0.5 - eye.z;
                        double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
                        if (d > range || d < 0.01) continue;
                        double a = Math.acos(clamp((look.x * dx + look.y * dy + look.z * dz) / d));
                        if (a > centre) continue;
                        BlockPos pos = BlockPos.of(p);
                        BlockState st = chunk.getBlockState(pos);
                        if (noticeable(st)) continue; // still something that matters: hidden from her, or seen above
                        double reach = Math.min(range, 1 / angle) * weather(eyes, pos) * Sight.lightFactor(lightAt(level, pos, eye));
                        reach = limits(eyes, level, pos, reach);
                        if (d > reach) continue;
                        cands.add(new Cand(pos, st, null, FULL, d, a, true, false));
                    }
                }
            }
        }
        cands.sort(Comparator.comparingDouble(Cand::priority));
        int budget = SightTuning.raysPerGlance(), perBlock = SightTuning.raysPerBlock(), lines = 0;
        List<Look> out = new ArrayList<>();
        Long2ObjectOpenHashMap<double[]> hiddenFrom = HIDDEN_FROM.computeIfAbsent(maid, k -> new Long2ObjectOpenHashMap<>());
        if (hiddenFrom.size() > 4096) hiddenFrom.clear();
        long tl = 0;
        for (Cand c : cands) {
            if (c.recent()) {
                skipped++;
                Look l = new Look(c.pos(), c.state(), c.kind(), c.dist(), Status.RECENT);
                if (trace != null) trace.look(l);
                out.add(l);
                continue;
            }
            double[] hid = recheck > 0 ? hiddenFrom.get(c.pos().asLong()) : null;
            if (hid != null && now - (long) hid[0] < recheck && eye.distanceToSqr(hid[1], hid[2], hid[3]) < HIDDEN_MOVE_SQ
                    && (hid[4] == 0 || !c.centre())) {
                skipped++;
                Look l = new Look(c.pos(), c.state(), c.kind(), c.dist(), hid[4] == 0 ? Status.HIDDEN : Status.SIDE);
                if (trace != null) trace.look(l);
                if (hid[4] != 0) out.add(l);
                continue;
            }
            if (lines >= budget) {
                if (trace != null) trace.look(new Look(c.pos(), c.state(), c.kind(), c.dist(), Status.BUDGET));
                continue;
            }
            boolean ok = false;
            for (Vec3 to : targets(c.box().move(c.pos()), eye, perBlock)) {
                if (lines >= budget) break;
                lines++;
                long l0 = System.nanoTime();
                BlockHitResult hit = level.clip(new ClipContext(eye, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, maid));
                tl += System.nanoTime() - l0;
                boolean through = reached(hit, c.pos(), c.state());
                if (trace != null) trace.ray(through ? to : hit.getLocation(), through);
                if (through) {
                    ok = true;
                    break;
                }
            }
            Status s = !ok ? Status.HIDDEN : c.kind() == null ? Status.GONE : c.centre() ? Status.SEEN : Status.SIDE;
            if (!ok) hiddenFrom.put(c.pos().asLong(), new double[]{now, eye.x, eye.y, eye.z, 0});
            else if (s == Status.SIDE) hiddenFrom.put(c.pos().asLong(), new double[]{now, eye.x, eye.y, eye.z, 1});
            else hiddenFrom.remove(c.pos().asLong());
            Look l = new Look(c.pos(), c.state(), c.kind(), c.dist(), s);
            if (trace != null) trace.look(l);
            if (s == Status.HIDDEN) continue;
            out.add(l);
            if (remember) {
                if (s == Status.SEEN) {
                    if (BlockMemory.seen(maid, dim, c.pos(), c.state(), c.kind(), now) != null) Hazards.noticed(maid, c.pos().asLong(), c.kind().kind());
                } else if (s == Status.GONE) BlockMemory.gone(maid, dim, c.pos());
            }
        }
        if (remember) Hazards.flush(maid); // 0.19.0: fire or infection at home, an armed explosive: told at once
        if (remember) Coverage.saw(maid, yaw, level.getGameTime()); // 0.26.7: which ways she has looked, and when
        long ns = System.nanoTime() - t0;
        glances++;
        glanceNanos += ns;
        linesTotal += lines;
        lineNanos += tl;
        candTotal += cands.size();
        if (trace != null) {
            trace.linesUsed = lines;
            trace.candidates = cands.size();
            trace.nanos = ns;
        }
        return out;
    }

    /**
     * One block from a cube: where in her view, whether she saw it lately as she remembers it (then no more work), and
     * whether it's near enough to try lines to it (0.18.2: the light is read only when distance alone doesn't settle it).
     */
    @Nullable
    private static Cand consider(Eyes eyes, Vec3 look, Cube cu, int i, double range, double centre, double side, double angle, String dim,
                                 @Nullable BlockMemory.Store mem, long now, int recheck, @Nullable Trace trace) {
        Vec3 eye = eyes.eye();
        long p = cu.pos[i];
        double dx = BlockPos.getX(p) + 0.5 - eye.x, dy = BlockPos.getY(p) + 0.5 - eye.y, dz = BlockPos.getZ(p) + 0.5 - eye.z;
        double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (d > range + 1) return null;
        double a = d < 0.01 ? 0 : Math.acos(clamp((look.x * dx + look.y * dy + look.z * dz) / d));
        BlockState st = cu.st[i];
        BlockKinds.Result kind = cu.kind[i];
        if (a > side) {
            if (trace != null && d <= range) trace.look(new Look(BlockPos.of(p), st, kind, d, Status.OUT));
            return null;
        }
        boolean inCentre = a <= centre;
        if (recheck > 0 && inCentre && mem != null && d <= range) {
            BlockMemory.Entry e = mem.get(dim, p);
            if (e != null && e.blockAt(p) == st.getBlock() && now - e.last < recheck && e.stateAt(p).equals(cu.state[i])) {
                return new Cand(BlockPos.of(p), st, kind, cu.box[i], d, a, true, true);
            }
        }
        BlockPos pos = BlockPos.of(p);
        double bright = Math.min(range, cu.size[i] / angle) * weather(eyes, pos);
        if (eyes.underWater() || st.getFluidState().is(FluidTags.WATER)) bright = Math.min(bright, Sight.WATER);
        if (eyes.blind()) bright = Math.min(bright, 3);
        double side2 = inCentre ? 1 : 0.5;
        if (d > bright * side2) {
            if (trace != null) trace.look(new Look(pos, st, kind, d, Status.FAR));
            return null;
        }
        // the dark shortens her sight to a tenth at most: nearer than that, or a block that gives off light, needs no light read
        if (!cu.emits[i] && !eyes.nightVision() && d > bright * 0.1 * side2) {
            double reach = bright * Sight.lightFactor(lightAt(eyes.level(), pos, eye));
            if (d > reach * side2) {
                if (trace != null) trace.look(new Look(pos, st, kind, d, Status.DARK));
                return null;
            }
        }
        return new Cand(pos, st, kind, cu.box[i], d, a, inCentre, false);
    }

    /** A line got to the block: nothing in the way, or it ended on the block (a door's upper half counts for the door). */
    static boolean reached(BlockHitResult hit, BlockPos pos, BlockState st) {
        if (hit.getType() == HitResult.Type.MISS || hit.getBlockPos().equals(pos)) return true;
        return st.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) && hit.getBlockPos().equals(pos.above());
    }

    /** The block's outline (a full block when it has none); a door's lower half with its upper half. */
    static AABB box(ServerLevel level, BlockPos pos, BlockState st) {
        VoxelShape shape = st.getShape(level, pos);
        AABB box = shape.isEmpty() ? FULL : shape.bounds();
        if (st.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) box = box.expandTowards(0, 1, 0);
        return box;
    }

    /** Weather's toll under the open sky. */
    static double weather(Eyes eyes, BlockPos pos) {
        return eyes.visibility() < 1 && eyes.level().canSeeSky(pos.above()) ? eyes.visibility() : 1;
    }

    /** Water, blindness. */
    static double limits(Eyes eyes, Level level, BlockPos pos, double reach) {
        if (eyes.underWater() || level.getFluidState(pos).is(FluidTags.WATER)) reach = Math.min(reach, Sight.WATER);
        if (eyes.blind()) reach = Math.min(reach, 3);
        return reach;
    }

    /** 1 for a block that gives off light or in good light; less in the dark (the light at the face she'd see). */
    static double lightFactor(Eyes eyes, ServerLevel level, BlockPos pos, BlockState st) {
        if (eyes.nightVision() || st.getLightEmission(level, pos) > 0) return 1;
        return Sight.lightFactor(lightAt(level, pos, eyes.eye()));
    }

    /** The light at the block, or at the face turned most towards her (a solid block's own spot is dark). */
    static int lightAt(Level level, BlockPos pos, Vec3 eye) {
        double dx = eye.x - (pos.getX() + 0.5), dy = eye.y - (pos.getY() + 0.5), dz = eye.z - (pos.getZ() + 0.5);
        Direction toward = Direction.getNearest(dx, dy, dz);
        return Math.max(Sight.light(level, pos), Sight.light(level, pos.relative(toward)));
    }

    /**
     * Where the lines go: the middles of the faces turned towards her (most squarely first), just inside, then the
     * block's middle; at most {@code n}.
     */
    static List<Vec3> targets(AABB box, Vec3 eye, int n) {
        record Face(Vec3 at, double facing) {}
        List<Face> faces = new ArrayList<>(3);
        Vec3 c = box.getCenter();
        double e = 0.02;
        if (eye.x < box.minX) faces.add(new Face(new Vec3(box.minX + e, c.y, c.z), box.minX - eye.x));
        else if (eye.x > box.maxX) faces.add(new Face(new Vec3(box.maxX - e, c.y, c.z), eye.x - box.maxX));
        if (eye.y < box.minY) faces.add(new Face(new Vec3(c.x, box.minY + e, c.z), box.minY - eye.y));
        else if (eye.y > box.maxY) faces.add(new Face(new Vec3(c.x, box.maxY - e, c.z), eye.y - box.maxY));
        if (eye.z < box.minZ) faces.add(new Face(new Vec3(c.x, c.y, box.minZ + e), box.minZ - eye.z));
        else if (eye.z > box.maxZ) faces.add(new Face(new Vec3(c.x, c.y, box.maxZ - e), eye.z - box.maxZ));
        faces.sort(Comparator.comparingDouble((Face f) -> -f.facing()));
        List<Vec3> out = new ArrayList<>(n);
        for (Face f : faces) {
            if (out.size() >= n) break;
            out.add(f.at());
        }
        if (out.size() < n || out.isEmpty()) out.add(c);
        return out;
    }

    static double clamp(double v) {
        return Math.max(-1, Math.min(1, v));
    }

    /** A look all round: four glances a quarter turn apart from where she faces; each block once (the nearest look). */
    public static List<Look> lookAround(EntityMaid maid, boolean remember) {
        Map<Long, Look> best = new LinkedHashMap<>();
        float start = maid.getYHeadRot();
        for (int k = 0; k < 4; k++) {
            for (Look l : glance(maid, start + 90 * k, 0, remember, true, null)) {
                if (l.status() != Status.SEEN) continue;
                Look old = best.get(l.pos().asLong());
                if (old == null || l.distance() < old.distance()) best.put(l.pos().asLong(), l);
            }
        }
        return new ArrayList<>(best.values());
    }

    // ---- the cube cache ----

    /** The exposed blocks that matter in one 16-block cube of a loaded chunk (cached until a block in it changes). */
    static Cube cube(Long2ObjectOpenHashMap<Cube> cache, ServerLevel level, LevelChunk chunk, int sy, long key) {
        long t0 = System.nanoTime();
        Cube v = scan(level, chunk, sy);
        scanNanos += System.nanoTime() - t0;
        scans++;
        if (cache.size() >= MAX_CUBES) cache.clear();
        cache.put(key, v);
        return v;
    }

    static Cube scan(ServerLevel level, LevelChunk chunk, int sy) {
        int idx = chunk.getSectionIndexFromSectionY(sy);
        LevelChunkSection[] sections = chunk.getSections();
        if (idx < 0 || idx >= sections.length) return NONE;
        LevelChunkSection sec = sections[idx];
        if (sec.hasOnlyAir() || !sec.maybeHas(BlockSight::noticeable)) return NONE;
        LongArrayList out = new LongArrayList();
        int bx = chunk.getPos().getMinBlockX(), by = SectionPos.sectionToBlockCoord(sy), bz = chunk.getPos().getMinBlockZ();
        BlockPos.MutableBlockPos n = new BlockPos.MutableBlockPos();
        for (int y = 0; y < 16; y++) {
            for (int z = 0; z < 16; z++) {
                for (int x = 0; x < 16; x++) {
                    if (!noticeable(sec.getBlockState(x, y, z))) continue;
                    if (!exposed(level, chunk, sec, bx, by, bz, x, y, z, n)) continue;
                    out.add(BlockPos.asLong(bx + x, by + y, bz + z));
                }
            }
        }
        if (out.isEmpty()) return NONE;
        Cube cu = new Cube(out.size());
        BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();
        for (int i = 0; i < out.size(); i++) {
            long p = out.getLong(i);
            mp.set(BlockPos.getX(p), BlockPos.getY(p), BlockPos.getZ(p));
            BlockState st = sec.getBlockState(mp.getX() & 15, mp.getY() & 15, mp.getZ() & 15);
            BlockKinds.Result kind = BlockKinds.of(st.getBlock());
            AABB box = box(level, mp, st);
            cu.pos[i] = p;
            cu.st[i] = st;
            cu.kind[i] = kind;
            cu.box[i] = box;
            cu.size[i] = Math.max(0.05, Math.max(box.getXsize(), Math.max(box.getYsize(), box.getZsize())));
            cu.emits[i] = st.getLightEmission(level, mp) > 0;
            cu.state[i] = BlockMemory.stateOf(st, kind);
        }
        return cu;
    }

    /** A face not against a solid block (glass, leaves, air, a slab: the lines decide). Unloaded neighbours count as open. */
    static boolean exposed(ServerLevel level, LevelChunk chunk, LevelChunkSection sec, int bx, int by, int bz, int x, int y, int z,
                           BlockPos.MutableBlockPos n) {
        for (Direction d : Direction.values()) {
            int nx = x + d.getStepX(), ny = y + d.getStepY(), nz = z + d.getStepZ();
            BlockState ns;
            n.set(bx + nx, by + ny, bz + nz);
            if (nx >= 0 && nx < 16 && ny >= 0 && ny < 16 && nz >= 0 && nz < 16) {
                ns = sec.getBlockState(nx, ny, nz);
            } else if (nx >= 0 && nx < 16 && nz >= 0 && nz < 16) {
                if (level.isOutsideBuildHeight(n)) return true;
                ns = chunk.getBlockState(n);
            } else {
                LevelChunk other = level.getChunkSource().getChunkNow(n.getX() >> 4, n.getZ() >> 4);
                if (other == null) return true;
                ns = other.getBlockState(n);
            }
            if (!ns.isSolidRender(level, n)) return true;
        }
        return false;
    }

    static void forgetChunk(ServerLevel level, int cx, int cz) {
        Long2ObjectOpenHashMap<Cube> cache = CUBES.get(level);
        if (cache == null || cache.isEmpty()) return;
        for (int sy = level.getMinSection(); sy < level.getMaxSection(); sy++) cache.remove(SectionPos.asLong(cx, sy, cz));
    }

    /** Cubes cached now (tests). */
    public static int cached(ServerLevel level) {
        Long2ObjectOpenHashMap<Cube> cache = CUBES.get(level);
        return cache == null ? 0 : cache.size();
    }

    // ---- changes ----

    /**
     * A block changed (from the mixin on {@code LevelChunk.setBlockState}): its cube, and a bordering cube, are scanned
     * afresh when next looked at; and while some maid has her eyes open, the change is looked at on the next tick.
     */
    public static void changed(Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel sl)) return;
        if (!sl.getServer().isSameThread()) {
            OFF_THREAD.add(new OffThread(sl, pos.asLong()));
            return;
        }
        apply(sl, pos.asLong());
    }

    private static void apply(ServerLevel sl, long p) {
        Long2ObjectOpenHashMap<Cube> cache = CUBES.get(sl);
        int x = BlockPos.getX(p), y = BlockPos.getY(p), z = BlockPos.getZ(p);
        if (cache != null && !cache.isEmpty()) {
            int cx = x >> 4, cy = y >> 4, cz = z >> 4;
            cache.remove(SectionPos.asLong(cx, cy, cz));
            if ((x & 15) == 0) cache.remove(SectionPos.asLong(cx - 1, cy, cz));
            if ((x & 15) == 15) cache.remove(SectionPos.asLong(cx + 1, cy, cz));
            if ((y & 15) == 0) cache.remove(SectionPos.asLong(cx, cy - 1, cz));
            if ((y & 15) == 15) cache.remove(SectionPos.asLong(cx, cy + 1, cz));
            if ((z & 15) == 0) cache.remove(SectionPos.asLong(cx, cy, cz - 1));
            if ((z & 15) == 15) cache.remove(SectionPos.asLong(cx, cy, cz + 1));
        }
        if (!EYES_OPEN.isEmpty()) {
            LongOpenHashSet set = CHANGED.computeIfAbsent(sl, l -> new LongOpenHashSet());
            if (set.size() < CHANGES_PER_TICK * 4) set.add(p);
        }
    }

    static void onServerTick(ServerTickEvent.Post event) {
        OffThread o;
        while ((o = OFF_THREAD.poll()) != null) apply(o.level(), o.pos());
        if (CHANGED.isEmpty()) return;
        EYES_OPEN.removeIf(m -> m.isRemoved() || !m.isAlive());
        for (Map.Entry<ServerLevel, LongOpenHashSet> en : CHANGED.entrySet()) {
            LongOpenHashSet set = en.getValue();
            if (set.isEmpty()) continue;
            ServerLevel level = en.getKey();
            List<EntityMaid> maids = new ArrayList<>();
            for (EntityMaid m : EYES_OPEN) if (m.level() == level && !m.isSleeping()) maids.add(m);
            if (!maids.isEmpty()) {
                Map<EntityMaid, int[]> lines = new IdentityHashMap<>();
                int n = 0;
                for (LongIterator it = set.iterator(); it.hasNext() && n < CHANGES_PER_TICK; n++) {
                    long p = it.nextLong();
                    for (EntityMaid m : maids) noticeChange(m, level, p, lines.computeIfAbsent(m, k -> new int[]{CHANGE_LINES}));
                }
                for (EntityMaid m : maids) Hazards.flush(m);
            }
            set.clear();
        }
    }

    /** A change in her view while she watches: seen at once (her memory updated, as by a glance at that one block). */
    static void noticeChange(EntityMaid maid, ServerLevel level, long p, int[] linesLeft) {
        if (linesLeft[0] <= 0) return;
        BlockPos pos = BlockPos.of(p);
        Vec3 eye = maid.getEyePosition();
        double range = SightTuning.range();
        double dx = pos.getX() + 0.5 - eye.x, dy = pos.getY() + 0.5 - eye.y, dz = pos.getZ() + 0.5 - eye.z;
        double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (d > range || d < 0.01) return;
        Vec3 look = Vec3.directionFromRotation(maid.getXRot(), maid.getYHeadRot());
        if (Math.acos(clamp((look.x * dx + look.y * dy + look.z * dz) / d)) > SightTuning.centre()) return;
        String dim = BlockMemory.dim(level);
        BlockMemory.Entry e = BlockMemory.get(maid, dim, pos);
        BlockState st = level.getBlockState(pos);
        BlockKinds.Result kind = noticeable(st) ? BlockKinds.of(st.getBlock()) : null;
        if (kind == null && e == null) return;
        if (kind != null && e != null && e.blockAt(p) == st.getBlock() && e.stateAt(p).equals(BlockMemory.stateOf(st, kind))) return; // as she knows it
        Eyes eyes = Eyes.of(maid, level);
        AABB box = FULL;
        double reach;
        if (kind != null) {
            box = box(level, pos, st);
            double size = Math.max(0.05, Math.max(box.getXsize(), Math.max(box.getYsize(), box.getZsize())));
            reach = limits(eyes, level, pos, Math.min(range, size / SightTuning.angle()) * weather(eyes, pos)) * lightFactor(eyes, level, pos, st);
        } else {
            reach = limits(eyes, level, pos, Math.min(range, 1 / SightTuning.angle()) * weather(eyes, pos)) * Sight.lightFactor(lightAt(level, pos, eye));
        }
        if (d > reach) return;
        for (Vec3 to : targets(box.move(pos), eye, SightTuning.raysPerBlock())) {
            if (linesLeft[0]-- <= 0) return;
            BlockHitResult hit = level.clip(new ClipContext(eye, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, maid));
            if (reached(hit, pos, st)) {
                if (kind != null) {
                    if (BlockMemory.seen(maid, dim, pos, st, kind, level.getGameTime()) != null) Hazards.noticed(maid, p, kind.kind());
                } else BlockMemory.gone(maid, dim, pos);
                changesSeen++;
                return;
            }
        }
    }

    // ---- passive glances ----

    /** Tests: no passive glances for a while (so a change is seen by the change hook, not by a glance that happens first). */
    public static volatile boolean glancesPaused;

    static void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof EntityMaid maid) || maid.level().isClientSide() || !maid.isAlive()) return;
        if (!enabled() || !glancesOn() || glancesPaused) return;
        long t = maid.level().getGameTime();
        int every = Math.max(1, SightTuning.glanceTicks());
        if (Math.floorMod(t + maid.getId(), every) != 0) return;
        passive(maid);
        if (Math.floorMod(t + maid.getId(), 1200) < every && maid.hasData(BlockMemory.DATA.get())) BlockMemory.prune(maid, t, false);
    }

    /**
     * One passive glance wherever her head points, or (0.26.7) where her attention aims it: the way she has looked at
     * least lately, or where something that matters to her work has likely changed ({@link Coverage}). The visualiser
     * told, if someone watches her.
     */
    public static List<Look> passive(EntityMaid maid) {
        EYES_OPEN.add(maid);
        float yaw = maid.getYHeadRot(), pitch = maid.getXRot();
        Float aimed = Coverage.aim(maid, maid.level().getGameTime());
        if (aimed != null) {
            yaw = aimed;
            pitch = 0;
            if (MaidBrainConfig.AIM_TURNS_HEAD.get()) { // 0.26.8, the user's temporary switch: her head turns that way too
                double r = Math.toRadians(aimed);
                maid.getLookControl().setLookAt(maid.getX() - Math.sin(r) * 8, maid.getEyeY(), maid.getZ() + Math.cos(r) * 8);
            }
        }
        Trace trace = SightShow.watched(maid) ? new Trace() : null;
        List<Look> seen = glance(maid, yaw, pitch, true, trace);
        // 0.20.0: and the creatures in the same glance (her creature memory)
        List<Sight.Look> creatures = trace != null ? new ArrayList<>() : null;
        if (Tracks.glancesOn()) Sight.glance(maid, yaw, pitch, true, creatures);
        if (trace != null) SightShow.send(maid, trace, creatures, yaw, pitch);
        return seen;
    }

    /** Opens her eyes to changes without a glance (tests). */
    public static void eyesOpen(EntityMaid maid) {
        EYES_OPEN.add(maid);
    }

    /** "312 glances, 0.042 ms each, 21 lines each": since the server started. */
    public static String stats() {
        if (glances == 0) return "no glances yet";
        java.util.Locale r = java.util.Locale.ROOT;
        return glances + " glances, " + String.format(r, "%.3f", glanceNanos / 1e6 / glances) + " ms each (lines "
                + String.format(r, "%.3f", lineNanos / 1e6 / glances) + " ms, looking through " + scans + " new cubes "
                + String.format(r, "%.3f", scanNanos / 1e6 / glances) + " ms), " + String.format(r, "%.1f", linesTotal / (double) glances)
                + " lines each, " + String.format(r, "%.1f", candTotal / (double) glances) + " blocks in view each, "
                + String.format(r, "%.1f", skipped / (double) glances) + " of them not looked at again";
    }

    public static void resetStats() {
        glances = glanceNanos = linesTotal = lineNanos = scanNanos = scans = skipped = candTotal = 0;
    }

    /** Lines in all glances since the last reset (tests). */
    public static long linesSoFar() {
        return linesTotal;
    }
}
