package local.maidbrain.path;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import javax.annotation.Nullable;
import local.maidbrain.doors.Doors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.PalettedContainer;
import net.minecraft.world.level.pathfinder.PathType;

/**
 * A copy of the world for a search on the worker thread (pathfinder design, section 2): the block states of the chunk
 * sections in a box, copied on the main thread with the game's own {@code PalettedContainer.copy}. Only loaded chunks are
 * copied; a block outside the box, or in a chunk that wasn't loaded, reads as {@link #UNLOADED}. Sections that hold only
 * air aren't stored. Block entities aren't copied: the doors that need the world itself are decided while copying
 * ({@link #levelDoor}), and Create: Atmospherics' river data is kept by reference (it doesn't change after a chunk is made).
 */
public final class SnapshotTerrain extends Terrain {
    private final Long2ObjectOpenHashMap<PalettedContainer<BlockState>> sections = new Long2ObjectOpenHashMap<>();
    private final LongOpenHashSet chunks = new LongOpenHashSet();
    private final Long2ObjectOpenHashMap<Object> rivers = new Long2ObjectOpenHashMap<>();
    private final Long2ObjectOpenHashMap<PathType> doors = new Long2ObjectOpenHashMap<>();
    /** The copied box, in blocks (x and z) and sections (y). */
    public final int minX, minZ, maxX, maxZ, minSection, maxSection;
    /** How long the copy took, and how many sections it holds (for the trace and the calibration). */
    public long copyNanos;
    public int sectionCount;

    private SnapshotTerrain(ServerLevel level, int minX, int minZ, int maxX, int maxZ, int minSection, int maxSection) {
        super(level.getMinBuildHeight(), level.getMaxBuildHeight());
        this.minX = minX;
        this.minZ = minZ;
        this.maxX = maxX;
        this.maxZ = maxZ;
        this.minSection = minSection;
        this.maxSection = maxSection;
    }

    /**
     * Copies the box (inclusive, in blocks; y is widened to whole sections and kept inside the world). Main thread only.
     * {@code maid} decides the doors that need the world itself; null leaves them closed to her.
     */
    public static SnapshotTerrain copy(ServerLevel level, @Nullable EntityMaid maid, int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        long t0 = System.nanoTime();
        int minS = Math.max(level.getMinSection(), SectionPos.blockToSectionCoord(minY));
        int maxS = Math.min(level.getMaxSection() - 1, SectionPos.blockToSectionCoord(maxY));
        SnapshotTerrain s = new SnapshotTerrain(level, minX, minZ, maxX, maxZ, minS, maxS);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int cx = minX >> 4; cx <= maxX >> 4; cx++) {
            for (int cz = minZ >> 4; cz <= maxZ >> 4; cz++) {
                LevelChunk c = level.getChunkSource().getChunkNow(cx, cz);
                if (c == null) continue;
                long ck = ChunkPos.asLong(cx, cz);
                s.chunks.add(ck);
                Object river = Currents.chunkData(c);
                if (river != null) s.rivers.put(ck, river);
                for (int sy = minS; sy <= maxS; sy++) {
                    LevelChunkSection section = c.getSection(c.getSectionIndexFromSectionY(sy));
                    if (section.hasOnlyAir()) continue;
                    s.sections.put(SectionPos.asLong(cx, sy, cz), section.getStates().copy());
                    s.sectionCount++;
                    if (maid != null && Doors.on() && section.maybeHas(Doors::needsLevel)) {
                        for (int i = 0; i < 4096; i++) {
                            int lx = i & 15, lz = (i >> 4) & 15, ly = i >> 8;
                            BlockState st = section.getBlockState(lx, ly, lz);
                            if (!Doors.needsLevel(st)) continue;
                            p.set((cx << 4) + lx, (sy << 4) + ly, (cz << 4) + lz);
                            PathType t = Doors.planType(maid, level, p); // 0.25.3: an open keycard door planned shut
                            if (t != null) s.doors.put(p.asLong(), t);
                        }
                    }
                }
            }
        }
        s.copyNanos = System.nanoTime() - t0;
        return s;
    }

    @Override
    public boolean loaded(int chunkX, int chunkZ) {
        return chunks.contains(ChunkPos.asLong(chunkX, chunkZ));
    }

    @Override
    public BlockState state(int x, int y, int z) {
        BlockState o = outside(y);
        if (o != null) return o;
        int sy = y >> 4;
        if (sy < minSection || sy > maxSection || x < minX || x > maxX || z < minZ || z > maxZ) return UNLOADED;
        PalettedContainer<BlockState> c = sections.get(SectionPos.asLong(x >> 4, sy, z >> 4));
        if (c == null) return chunks.contains(ChunkPos.asLong(x >> 4, z >> 4)) ? AIR : UNLOADED;
        return c.get(x & 15, y & 15, z & 15);
    }

    @Override
    public boolean known(int x, int y, int z) {
        if (y < minY) return false;
        if (y >= maxY) return true;
        int sy = y >> 4;
        return sy >= minSection && sy <= maxSection && x >= minX && x <= maxX && z >= minZ && z <= maxZ
                && chunks.contains(ChunkPos.asLong(x >> 4, z >> 4));
    }

    @Override
    public boolean live() {
        return false;
    }

    @Nullable
    @Override
    public PathType levelDoor(BlockPos pos) {
        return doors.get(pos.asLong());
    }

    @Nullable
    @Override
    public Object riverData(int chunkX, int chunkZ) {
        return rivers.get(ChunkPos.asLong(chunkX, chunkZ));
    }
}
