package local.maidbrain.path;

import com.github.tartaricacid.touhoulittlemaid.datagen.tag.TagBlock;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.Arrays;
import net.minecraft.core.SectionPos;
import local.maidbrain.doors.Doors;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.ScaffoldingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.pathfinder.PathType;

/**
 * How each block looks to her (pathfinder design, section 2), worked out once per block per search and kept in the
 * search. A cell is packed into a long:
 * <ul>
 * <li>the game's own path type ({@link GameTypes}: NeoForge's hooks and other mods' fixes included);</li>
 * <li>TLM's rules for maids: blocks in TLM's avoid tag are harmful, ladders count when her climbing setting is on, fence
 * gates and doors she may open (her door and gate settings);</li>
 * <li>0.15.0's doors: copper and other hand-opened doors, other mods' doors with an {@code open} property, keycard and
 * powered doors (decided on the main thread, see {@link Terrain#levelDoor});</li>
 * <li>water (and whether it's a source and its current), lava, blocks that slow her (soul sand, honey, cobweb), her home
 * area when the search keeps her to it, and whether the block is known at all.</li>
 * </ul>
 * Collision comes from {@link Shape}: a door or gate she opens counts as having none, and so does scaffolding (she
 * climbs through it; its top holds her when she stands on it). On top of the cells, {@link #floor}
 * and {@link #water} say where she can be, and {@link #crossClear} whether she can pass from one block to the next.
 * Not thread-safe: one judge per search.
 */
public final class Judge {
    static final long TYPE = 63L;
    static final long LADDER = 1L << 6, WATER = 1L << 7, SOURCE = 1L << 8, LAVA = 1L << 9, HARMFUL = 1L << 10,
            OPENS = 1L << 11, NO_FLOOR = 1L << 12, UNKNOWN = 1L << 13, OUTSIDE = 1L << 14, FLOW = 1L << 15,
            SLOW = 1L << 16, DOOR = 1L << 17, SCAFFOLD = 1L << 44, KEEP_OFF = 1L << 45, DONE = 1L << 62;
    private static final int SPEED_SHIFT = 18, FLOW_X_SHIFT = 24, FLOW_Z_SHIFT = 32, AMOUNT_SHIFT = 40;
    /** Flow is kept in 1/32 blocks a second, in a signed byte (up to about 4 blocks a second). */
    private static final double FLOW_UNIT = 32.0;
    static final PathType[] TYPES = PathType.values();
    static final int[] DX = {0, 0, -1, 1}, DZ = {-1, 1, 0, 0}, OPPOSITE = {1, 0, 3, 2};

    final Terrain t;
    final Traits tr;
    /** The cells, per 16-block section (one map lookup per section, then an array). */
    private final Long2ObjectOpenHashMap<long[]> cells = new Long2ObjectOpenHashMap<>();
    /** {@link #floor} per block, asked again and again by the search (NaN kept too; {@link #NOT_YET} means not worked out). */
    private final Long2ObjectOpenHashMap<float[]> floors = new Long2ObjectOpenHashMap<>();
    private static final float NOT_YET = -1e9F;
    /** The collision shapes, per section like the cells. */
    private final Long2ObjectOpenHashMap<Shape[]> shapes = new Long2ObjectOpenHashMap<>();
    /** Whether something harmful is beside a spot (0 not worked out, 1 no, 2 yes), per section. */
    private final Long2ObjectOpenHashMap<byte[]> dangers = new Long2ObjectOpenHashMap<>();
    private long lastCellKey = Long.MIN_VALUE, lastFloorKey = Long.MIN_VALUE, lastShapeKey = Long.MIN_VALUE, lastDangerKey = Long.MIN_VALUE;
    private long[] lastCells;
    private float[] lastFloors;
    private Shape[] lastShapes;
    private byte[] lastDangers;
    private int size;
    private final BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
    private final double[] flow = new double[2];
    /** How many times a search touched a block that isn't known (outside the copy, unloaded): for stopping early. */
    int unknownHits;

    public Judge(Terrain t, Traits tr) {
        this.t = t;
        this.tr = tr;
    }

    private static int inSection(int x, int y, int z) {
        return ((y & 15) << 8) | ((z & 15) << 4) | (x & 15);
    }

    // --- cells ----------------------------------------------------------------------------------------------------------

    public long cell(int x, int y, int z) {
        long sk = SectionPos.asLong(x >> 4, y >> 4, z >> 4);
        long[] a;
        if (sk == lastCellKey) {
            a = lastCells;
        } else {
            a = cells.get(sk);
            if (a == null) {
                a = new long[4096];
                cells.put(sk, a);
            }
            lastCellKey = sk;
            lastCells = a;
        }
        int i = inSection(x, y, z);
        long c = a[i];
        if (c != 0) return c;
        c = compute(x, y, z) | DONE;
        a[i] = c;
        size++;
        return c;
    }

    private long compute(int x, int y, int z) {
        if (!t.known(x, y, z)) {
            unknownHits++;
            return UNKNOWN | PathType.BLOCKED.ordinal();
        }
        BlockState st = t.state(x, y, z);
        p.set(x, y, z);
        PathType type = GameTypes.of(t, p);
        long c = type.ordinal();
        FluidState fs = st.getFluidState();
        if (fs.is(FluidTags.WATER)) {
            c |= WATER | ((long) Math.min(15, fs.getAmount()) << AMOUNT_SHIFT);
            if (fs.isSource()) c |= SOURCE;
            if (Currents.at(t, x, y, z, fs, flow)) {
                c |= FLOW | packByte(flow[0] * FLOW_UNIT) << FLOW_X_SHIFT | packByte(flow[1] * FLOW_UNIT) << FLOW_Z_SHIFT;
            }
        } else if (fs.is(FluidTags.LAVA)) {
            c |= LAVA | HARMFUL;
        }
        switch (type) {
            case DAMAGE_FIRE, DAMAGE_OTHER, DAMAGE_CAUTIOUS, LAVA, POWDER_SNOW -> c |= HARMFUL;
            case FENCE -> c |= NO_FLOOR;
            // 0.17.5: "a rail" that isn't one (nor on one) is a block's way of saying mobs keep off: the game's own
            // pathfinder makes it UNPASSABLE_RAIL. Create's seats do this, and catch a mob that steps onto them (her own
            // pathfinder walked her over one, 2026-11-24). She goes round it; over it only when there's no other way.
            case RAIL -> {
                if (!(st.getBlock() instanceof net.minecraft.world.level.block.BaseRailBlock)
                        && !(t.state(x, y - 1, z).getBlock() instanceof net.minecraft.world.level.block.BaseRailBlock)) c |= KEEP_OFF;
            }
            default -> {
            }
        }
        if (st.is(TagBlock.MAID_AVOID_BLOCK)) c |= HARMFUL;
        if (tr.climb() && st.is(BlockTags.CLIMBABLE)) c |= LADDER;
        if (st.getBlock() instanceof ScaffoldingBlock) c |= SCAFFOLD;
        c |= doors(st, x, y, z);
        Block b = st.getBlock();
        float speed = st.is(Blocks.COBWEB) ? 0.05F : b.getSpeedFactor();
        if (speed < 0.999F) c |= SLOW | ((long) Math.max(1, Math.round(speed * 63)) << SPEED_SHIFT);
        if (tr.outside(x, y, z)) c |= OUTSIDE;
        return c;
    }

    private static long packByte(double v) {
        return ((long) (byte) Math.max(-127, Math.min(127, Math.round(v)))) & 0xFFL;
    }

    /** DOOR for any door or gate; OPENS too when it's closed and she may open it. */
    private long doors(BlockState st, int x, int y, int z) {
        Block b = st.getBlock();
        if (b instanceof FenceGateBlock) {
            return st.getValue(FenceGateBlock.OPEN) || !tr.openGates() ? DOOR : DOOR | OPENS;
        }
        if (b instanceof DoorBlock d) {
            if (st.getValue(DoorBlock.OPEN) || !tr.openDoors() || !d.type().canOpenByHand()) return DOOR;
            boolean tlms = st.is(BlockTags.WOODEN_DOORS);
            boolean ours = tr.doorsOn() && Doors.kind(st) == Doors.Kind.HAND;
            if (!tlms && !ours) return DOOR;
            if (ours && tr.refused().contains(Doors.base(st, p.set(x, y, z)).asLong())) return DOOR;
            return DOOR | OPENS;
        }
        if (!tr.doorsOn()) return 0;
        Doors.Kind k = Doors.kind(st);
        if (k == Doors.Kind.NONE) return 0;
        if (!tr.openDoors()) return DOOR;
        if (Doors.isOpen(st) && k != Doors.Kind.KEYCARD) return DOOR; // 0.25.3: an open keycard door is planned shut when she can open it (it shuts itself)
        boolean can = switch (k) {
            case USE -> !tr.refused().contains(Doors.base(st, p.set(x, y, z)).asLong());
            case KEYCARD, POWERED -> t.levelDoor(p.set(x, y, z).immutable()) == PathType.DOOR_WOOD_CLOSED;
            default -> false;
        };
        return can ? DOOR | OPENS : DOOR;
    }

    /** 0.17.5: whether a block says mobs keep off (a "rail" that isn't one: Create's seats). */
    public boolean keepOff(int x, int y, int z) {
        return has(cell(x, y, z), KEEP_OFF);
    }

    static boolean has(long c, long flags) {
        return (c & flags) != 0;
    }

    static PathType type(long c) {
        return TYPES[(int) (c & TYPE)];
    }

    /** How much the block slows her (1 = not at all). */
    static double speedFactor(long c) {
        return has(c, SLOW) ? ((c >>> SPEED_SHIFT) & 63) / 63.0 : 1.0;
    }

    static double flowX(long c) {
        return (byte) ((c >>> FLOW_X_SHIFT) & 0xFF) / FLOW_UNIT;
    }

    static double flowZ(long c) {
        return (byte) ((c >>> FLOW_Z_SHIFT) & 0xFF) / FLOW_UNIT;
    }

    /** The block's collision as far as she's concerned: none for a door or gate she opens. */
    Shape shape(int x, int y, int z, long c) {
        if (has(c, UNKNOWN)) return Shape.FULL;
        if (has(c, OPENS | SCAFFOLD)) return Shape.EMPTY;
        long sk = SectionPos.asLong(x >> 4, y >> 4, z >> 4);
        Shape[] a;
        if (sk == lastShapeKey) {
            a = lastShapes;
        } else {
            a = shapes.get(sk);
            if (a == null) {
                a = new Shape[4096];
                shapes.put(sk, a);
            }
            lastShapeKey = sk;
            lastShapes = a;
        }
        int i = inSection(x, y, z);
        Shape s = a[i];
        if (s == null) {
            s = Shape.of(t.state(x, y, z), t, p.set(x, y, z));
            a[i] = s;
        }
        return s;
    }

    /** Whether something harmful (fire, cactus, berry bushes, lava ...) is beside her feet or head at this spot. */
    boolean danger(int x, int y, int z) {
        long sk = SectionPos.asLong(x >> 4, y >> 4, z >> 4);
        byte[] a;
        if (sk == lastDangerKey) {
            a = lastDangers;
        } else {
            a = dangers.get(sk);
            if (a == null) {
                a = new byte[4096];
                dangers.put(sk, a);
            }
            lastDangerKey = sk;
            lastDangers = a;
        }
        int i = inSection(x, y, z);
        if (a[i] == 0) {
            boolean d = false;
            for (int k = 0; k < 4 && !d; k++) {
                int ax = x + DX[k], az = z + DZ[k];
                d = has(cell(ax, y, az), HARMFUL) || has(cell(ax, y + 1, az), HARMFUL);
            }
            a[i] = (byte) (d ? 2 : 1);
        }
        return a[i] == 2;
    }

    Shape shape(int x, int y, int z) {
        return shape(x, y, z, cell(x, y, z));
    }

    // --- where she can be -----------------------------------------------------------------------------------------------

    /**
     * The height of her feet if she can stand with them in this block (a floor at or above {@code y}, below
     * {@code y + 1}), with room for her body above it and nothing harmful in the way; NaN otherwise. Water at her feet is
     * never a floor: that's {@link #water}.
     */
    public double floor(int x, int y, int z) {
        long sk = SectionPos.asLong(x >> 4, y >> 4, z >> 4);
        float[] a;
        if (sk == lastFloorKey) {
            a = lastFloors;
        } else {
            a = floors.get(sk);
            if (a == null) {
                a = new float[4096];
                Arrays.fill(a, NOT_YET);
                floors.put(sk, a);
            }
            lastFloorKey = sk;
            lastFloors = a;
        }
        int i = inSection(x, y, z);
        float cached = a[i];
        if (cached != NOT_YET) return cached;
        float f = (float) floorNow(x, y, z);
        a[i] = f;
        return f;
    }

    private double floorNow(int x, int y, int z) {
        long c = cell(x, y, z);
        if (has(c, UNKNOWN | HARMFUL | OUTSIDE | WATER | LAVA)) return Double.NaN;
        Shape s = shape(x, y, z, c);
        double f;
        if (!s.centerEmpty()) {
            if (s.cMin > 0.01 || s.cMax >= 0.999 || has(c, NO_FLOOR)) return Double.NaN;
            f = y + s.cMax;
        } else {
            long b = cell(x, y - 1, z);
            if (has(b, UNKNOWN | WATER | LAVA | NO_FLOOR | HARMFUL)) return Double.NaN;
            if (has(b, SCAFFOLD)) {
                f = y; // scaffolding holds whoever stands on it, and lets through whoever climbs it
            } else {
                Shape sb = shape(x, y - 1, z, b);
                if (sb.centerEmpty() || sb.cMax < 0.999) return Double.NaN;
                f = y - 1 + sb.cMax;
            }
        }
        return bodyClear(x, z, f, tr.height()) ? f : Double.NaN;
    }

    /** Whether her body fits above a floor at height {@code f}: nothing in the centre column, nothing harmful. */
    boolean bodyClear(int x, int z, double f, double h) {
        int y0 = (int) Math.floor(f), y1 = (int) Math.floor(f + h - 1e-6);
        for (int yy = y0; yy <= y1; yy++) {
            long c = cell(x, yy, z);
            if (has(c, UNKNOWN | HARMFUL | LAVA)) return false;
            if (shape(x, yy, z, c).centerHits(f - yy + 1e-3, f + h - yy)) return false;
        }
        return true;
    }

    /** Whether she can be in this block of water (swimming or wading): water, no collision in its centre, nothing harmful. */
    public boolean water(int x, int y, int z) {
        long c = cell(x, y, z);
        if (!has(c, WATER) || has(c, UNKNOWN | HARMFUL | OUTSIDE)) return false;
        return shape(x, y, z, c).centerEmpty();
    }

    /** Her head is under: above this block of water is more water, or something solid (a ceiling), not air to breathe. */
    public boolean under(int x, int y, int z) {
        long above = cell(x, y + 1, z);
        return has(above, WATER | UNKNOWN) || !shape(x, y + 1, z, above).centerEmpty();
    }

    /** Whether she can climb in this block: a ladder, vine or scaffolding (her climbing setting on), room for her body. */
    public boolean ladder(int x, int y, int z) {
        long c = cell(x, y, z);
        if (!has(c, LADDER) || has(c, UNKNOWN | HARMFUL | OUTSIDE)) return false;
        return bodyClear(x, z, y, tr.height());
    }

    /**
     * Whether she can pass from the column at {@code (ax, az)} to its neighbour in {@code dir} ({@link Shape#N} ...)
     * with her body between heights {@code lo} and {@code hi}: no collision at the shared face on either side.
     */
    boolean crossClear(int ax, int az, int dir, double lo, double hi) {
        int bx = ax + DX[dir], bz = az + DZ[dir], opp = OPPOSITE[dir];
        int y0 = (int) Math.floor(lo), y1 = (int) Math.floor(hi - 1e-6);
        for (int yy = y0; yy <= y1; yy++) {
            if (shape(ax, yy, az).faceHits(dir, lo - yy + 1e-3, hi - yy)) return false;
            if (shape(bx, yy, bz).faceHits(opp, lo - yy + 1e-3, hi - yy)) return false;
        }
        return true;
    }

    /** How many blocks this judge has worked out (for the trace). */
    int size() {
        return size;
    }
}
