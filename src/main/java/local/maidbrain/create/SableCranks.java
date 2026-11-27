package local.maidbrain.create;

import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiRecord;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;

/**
 * Cranks on Sable's ships (sub-levels), whose blocks live in a plot elsewhere in the level: distances and walk targets
 * are taken in the world's frame (ported from Maid Use Hand Crank 1.6.2's SableCompat, by sch246, MIT). Sable's types
 * stay in the nested class, which only loads when Sable is installed.
 */
final class SableCranks {
    private static final boolean SABLE = ModList.get().isLoaded("sable");

    private SableCranks() {}

    static Stream<PoiRecord> cranks(ServerLevel level, BlockPos maidPos, double radiusSqr) {
        return SABLE ? Internal.cranks(level, maidPos, radiusSqr) : Stream.empty();
    }

    static double distanceSqr(ServerLevel level, BlockPos pos, Vec3 target) {
        return SABLE ? Internal.distanceSqr(level, pos, target) : pos.distToCenterSqr(target);
    }

    static BlockPos global(ServerLevel level, BlockPos pos) {
        return SABLE ? Internal.global(level, pos) : pos;
    }

    private static final class Internal {
        private Internal() {}

        static Stream<PoiRecord> cranks(ServerLevel level, BlockPos maidPos, double radiusSqr) {
            var container = dev.ryanhcode.sable.api.sublevel.SubLevelContainer.getContainer(level);
            if (container == null) return Stream.empty();
            double max = Math.sqrt(radiusSqr) + 100, maxSqr = max * max;
            return container.getAllSubLevels().stream()
                    .filter(sub -> sub instanceof dev.ryanhcode.sable.sublevel.ServerSubLevel)
                    .flatMap(sub -> {
                        if (sub.logicalPose().position().distanceSquared(maidPos.getX(), maidPos.getY(), maidPos.getZ()) > maxSqr) return Stream.empty();
                        var plot = sub.getPlot();
                        var box = plot == null ? null : plot.getBoundingBox();
                        if (box == null) return Stream.empty();
                        return ChunkPos.rangeClosed(new ChunkPos(box.minX() >> 4, box.minZ() >> 4), new ChunkPos(box.maxX() >> 4, box.maxZ() >> 4))
                                .flatMap(chunk -> level.getPoiManager().getInChunk(t -> t.value() == CrankPoi.HAND_CRANK.get(), chunk, PoiManager.Occupancy.ANY));
                    });
        }

        static double distanceSqr(ServerLevel level, BlockPos pos, Vec3 target) {
            var sub = dev.ryanhcode.sable.Sable.HELPER.getContaining(level, pos);
            if (sub == null) return pos.distToCenterSqr(target);
            var global = sub.logicalPose().transformPosition(dev.ryanhcode.sable.companion.math.JOMLConversion.atCenterOf(pos));
            return global.distanceSquared(target.x, target.y, target.z);
        }

        static BlockPos global(ServerLevel level, BlockPos pos) {
            var sub = dev.ryanhcode.sable.Sable.HELPER.getContaining(level, pos);
            if (sub == null) return pos;
            var global = sub.logicalPose().transformPosition(dev.ryanhcode.sable.companion.math.JOMLConversion.atCenterOf(pos));
            return BlockPos.containing(global.x(), global.y(), global.z());
        }
    }
}
