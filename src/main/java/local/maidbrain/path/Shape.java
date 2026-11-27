package local.maidbrain.path;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Where a block's collision is, as far as she's concerned (she's 0.6 wide and walks through block centres): the height
 * range of its collision in the centre column ({@code 0.2..0.8} both ways), and in a strip along each side face
 * ({@code 0.2} deep, the middle {@code 0.6} wide). So a ladder or an open door at a block's edge leaves its centre free
 * but blocks crossing that edge; a fence blocks both. Heights are in blocks from the block's bottom; an empty range has
 * min &gt; max. Kept per block state (shapes that depend on the position, such as bamboo's offset, are worked out each
 * time); the collision is read with no entity, so scaffolding has none (she climbs it instead).
 */
final class Shape {
    static final int N = 0, S = 1, W = 2, E = 3;
    static final Shape EMPTY = new Shape(9, -9, new float[]{9, 9, 9, 9}, new float[]{-9, -9, -9, -9});
    static final Shape FULL = new Shape(0, 1, new float[]{0, 0, 0, 0}, new float[]{1, 1, 1, 1});
    private static final Map<BlockState, Shape> CACHE = new ConcurrentHashMap<>();
    private static final VoxelShape CENTER = Shapes.box(0.2, -1, 0.2, 0.8, 2, 0.8);
    private static final VoxelShape[] FACES = {
            Shapes.box(0.2, -1, 0, 0.8, 2, 0.2), // north (z-)
            Shapes.box(0.2, -1, 0.8, 0.8, 2, 1), // south (z+)
            Shapes.box(0, -1, 0.2, 0.2, 2, 0.8), // west (x-)
            Shapes.box(0.8, -1, 0.2, 1, 2, 0.8)  // east (x+)
    };

    final float cMin, cMax;
    final float[] fMin, fMax;

    private Shape(float cMin, float cMax, float[] fMin, float[] fMax) {
        this.cMin = cMin;
        this.cMax = cMax;
        this.fMin = fMin;
        this.fMax = fMax;
    }

    boolean centerEmpty() {
        return cMin > cMax;
    }

    boolean faceEmpty(int f) {
        return fMin[f] > fMax[f];
    }

    /** Whether the centre column has collision between {@code lo} and {@code hi} (block-relative heights, exclusive). */
    boolean centerHits(double lo, double hi) {
        return cMin < hi && cMax > lo;
    }

    boolean faceHits(int f, double lo, double hi) {
        return fMin[f] < hi && fMax[f] > lo;
    }

    static Shape of(BlockState st, BlockGetter getter, BlockPos pos) {
        if (st.isAir()) return EMPTY;
        if (st.hasOffsetFunction()) return compute(st.getCollisionShape(getter, pos));
        Shape s = CACHE.get(st);
        if (s == null) {
            s = compute(st.getCollisionShape(getter, pos));
            CACHE.put(st, s);
        }
        return s;
    }

    static Shape compute(VoxelShape vs) {
        if (vs.isEmpty()) return EMPTY;
        if (vs == Shapes.block()) return FULL;
        float[] c = band(vs, CENTER);
        float[] fMin = new float[4], fMax = new float[4];
        for (int f = 0; f < 4; f++) {
            float[] b = band(vs, FACES[f]);
            fMin[f] = b[0];
            fMax[f] = b[1];
        }
        return new Shape(c[0], c[1], fMin, fMax);
    }

    private static float[] band(VoxelShape vs, VoxelShape region) {
        VoxelShape r = Shapes.join(vs, region, BooleanOp.AND);
        if (r.isEmpty()) return new float[]{9, -9};
        return new float[]{(float) r.min(net.minecraft.core.Direction.Axis.Y), (float) r.max(net.minecraft.core.Direction.Axis.Y)};
    }
}
