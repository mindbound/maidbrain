package local.maidbrain.path;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import javax.annotation.Nullable;
import local.maidbrain.doors.Doors;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.pathfinder.PathType;

/** The world itself, for instant searches on the main thread. Never loads a chunk. */
public final class LiveTerrain extends Terrain {
    private final Level level;
    @Nullable
    private final EntityMaid maid;
    private long lastKey = Long.MIN_VALUE;
    @Nullable
    private LevelChunk last;

    public LiveTerrain(Level level, @Nullable EntityMaid maid) {
        super(level.getMinBuildHeight(), level.getMaxBuildHeight());
        this.level = level;
        this.maid = maid;
    }

    @Nullable
    private LevelChunk chunk(int cx, int cz) {
        long k = ChunkPos.asLong(cx, cz);
        if (k != lastKey) {
            lastKey = k;
            last = level.getChunkSource().getChunkNow(cx, cz);
        }
        return last;
    }

    @Override
    public boolean loaded(int chunkX, int chunkZ) {
        return chunk(chunkX, chunkZ) != null;
    }

    @Override
    public BlockState state(int x, int y, int z) {
        BlockState o = outside(y);
        if (o != null) return o;
        LevelChunk c = chunk(x >> 4, z >> 4);
        return c == null ? UNLOADED : c.getBlockState(scratch.set(x, y, z));
    }

    @Override
    public boolean known(int x, int y, int z) {
        return y >= minY && chunk(x >> 4, z >> 4) != null;
    }

    @Override
    public boolean live() {
        return true;
    }

    @Nullable
    @Override
    public BlockEntity getBlockEntity(BlockPos pos) {
        LevelChunk c = chunk(pos.getX() >> 4, pos.getZ() >> 4);
        return c == null ? null : c.getBlockEntity(pos);
    }

    @Nullable
    @Override
    public PathType levelDoor(BlockPos pos) {
        return maid == null ? null : Doors.planType(maid, level, pos); // 0.25.3: an open keycard door planned shut
    }

    @Nullable
    @Override
    public Object riverData(int chunkX, int chunkZ) {
        LevelChunk c = chunk(chunkX, chunkZ);
        return c == null ? null : Currents.chunkData(c);
    }
}
