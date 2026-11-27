package local.maidbrain.create;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.TimeUnit;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Which maid has claimed which crank, so two maids don't race for the same one (as Maid Use Hand Crank 1.6.2's
 * UniPosManager, by sch246, MIT). A claim lapses 5 seconds after it was last renewed, so a maid that stops without
 * letting go doesn't block a crank for good. Server side, per dimension.
 */
final class CrankLocks {
    private static final ConcurrentMap<ResourceKey<Level>, Cache<Long, Object>> LOCKS = new ConcurrentHashMap<>();

    private CrankLocks() {}

    private static Cache<Long, Object> cache(Level level) {
        return LOCKS.computeIfAbsent(level.dimension(), k -> CacheBuilder.newBuilder().expireAfterWrite(5, TimeUnit.SECONDS).build());
    }

    @Nullable
    static Object owner(Level level, BlockPos pos) {
        return cache(level).getIfPresent(pos.asLong());
    }

    static boolean canLock(Level level, BlockPos pos, Object owner) {
        Object o = owner(level, pos);
        return o == null || o == owner;
    }

    static boolean tryLock(Level level, BlockPos pos, Object owner) {
        Object existing = cache(level).asMap().putIfAbsent(pos.asLong(), owner);
        return existing == null || existing == owner;
    }

    static void unlock(Level level, BlockPos pos, Object owner) {
        Cache<Long, Object> c = LOCKS.get(level.dimension());
        if (c != null) c.asMap().remove(pos.asLong(), owner);
    }

    /** Renews the owner's claim (a write restarts the 5 seconds). */
    static void refresh(Level level, BlockPos pos, Object owner) {
        Cache<Long, Object> c = LOCKS.get(level.dimension());
        if (c != null && c.getIfPresent(pos.asLong()) == owner) c.put(pos.asLong(), owner);
    }
}
