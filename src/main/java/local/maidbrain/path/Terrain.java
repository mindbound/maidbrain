package local.maidbrain.path;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.pathfinder.PathType;

/**
 * The blocks a search reads (pathfinder design, section 2): the live world ({@link LiveTerrain}, main thread only) or a
 * copy of it ({@link SnapshotTerrain}, for the worker thread). A block in a chunk that isn't loaded, or below the world,
 * reads as {@link #UNLOADED} (a barrier), and {@link #loaded} says so; above the world reads as air. A terrain is also a
 * {@link BlockGetter}, so the game's own block functions (path types, collision shapes, fluid flow) can read it.
 */
public abstract class Terrain implements BlockGetter {
    public static final BlockState UNLOADED = Blocks.BARRIER.defaultBlockState();
    static final BlockState AIR = Blocks.AIR.defaultBlockState();

    protected final int minY, maxY;
    protected final BlockPos.MutableBlockPos scratch = new BlockPos.MutableBlockPos();

    protected Terrain(int minY, int maxY) {
        this.minY = minY;
        this.maxY = maxY;
    }

    /** Whether the chunk was loaded when this terrain was made (live: now). */
    public abstract boolean loaded(int chunkX, int chunkZ);

    public abstract BlockState state(int x, int y, int z);

    /** Whether the block is known: in a loaded chunk, inside the copy's box, not below the world (above it is air). */
    public abstract boolean known(int x, int y, int z);

    /** True on the main thread only: the world itself, not a copy. */
    public abstract boolean live();

    /**
     * A door whose passability needs the world itself (Create: Lights &amp; Controls' keycard doors, Create: Stats &amp;
     * Power's powered doors): the path type 0.15.0's doors give it for her, decided on the main thread; null when it
     * isn't one or she can't open it.
     */
    @Nullable
    public abstract PathType levelDoor(BlockPos pos);

    /** Create: Atmospherics' river data for a chunk ({@code RiverFlowData}), or null. */
    @Nullable
    public abstract Object riverData(int chunkX, int chunkZ);

    @Override
    public BlockState getBlockState(BlockPos pos) {
        return state(pos.getX(), pos.getY(), pos.getZ());
    }

    @Override
    public FluidState getFluidState(BlockPos pos) {
        return getBlockState(pos).getFluidState();
    }

    @Nullable
    @Override
    public BlockEntity getBlockEntity(BlockPos pos) {
        return null;
    }

    @Override
    public int getHeight() {
        return maxY - minY;
    }

    @Override
    public int getMinBuildHeight() {
        return minY;
    }

    /** Outside the world's height: below reads as a barrier, above as air; null inside. */
    @Nullable
    protected BlockState outside(int y) {
        if (y < minY) return UNLOADED;
        if (y >= maxY) return AIR;
        return null;
    }
}
