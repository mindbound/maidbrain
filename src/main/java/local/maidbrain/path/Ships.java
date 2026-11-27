package local.maidbrain.path;

import com.mojang.logging.LogUtils;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.neoforged.fml.ModList;
import org.slf4j.Logger;

/**
 * Sable's ships (pathfinder design, section 1): its sub-levels, which carry Aeronautics' ships and Simurail's trains.
 * Sable patches the game's pathfinder to plan inside a ship's own coordinates for a mob standing on one; Maid Brain's
 * search knows nothing of ships yet, so while she stands on one, or her goal lies in one, TLM's (Sable-patched)
 * pathfinder plans. Read by reflection from {@code Sable.HELPER} ({@code getTrackingSubLevel(Entity)},
 * {@code getContaining(Level, BlockPos)}); without Sable, nothing is a ship.
 */
public final class Ships {
    private static final Logger LOG = LogUtils.getLogger();
    private static boolean tried;
    @Nullable
    private static Object helper;
    @Nullable
    private static MethodHandle tracking, containing;

    private Ships() {}

    private static synchronized void init() {
        if (tried) return;
        tried = true;
        if (!ModList.get().isLoaded("sable")) return;
        try {
            Class<?> sable = Class.forName("dev.ryanhcode.sable.Sable");
            Object h = sable.getField("HELPER").get(null);
            MethodHandles.Lookup l = MethodHandles.publicLookup();
            MethodHandle t = find(l, h, "getTrackingSubLevel", Entity.class);
            MethodHandle c = find(l, h, "getContaining", Level.class, BlockPos.class);
            if (t == null || c == null) throw new NoSuchMethodException("getTrackingSubLevel(Entity) / getContaining(Level, BlockPos)");
            helper = h;
            tracking = t.asType(MethodType.methodType(Object.class, Object.class, Entity.class));
            containing = c.asType(MethodType.methodType(Object.class, Object.class, Level.class, BlockPos.class));
            LOG.info("Maid Brain: on Sable's ships, TLM's (Sable-aware) pathfinder plans her walks");
        } catch (Throwable e) {
            helper = null;
            LOG.warn("Maid Brain: Sable is installed, but its ships couldn't be read ({}); her pathfinder can't tell when she's on one", e.toString());
        }
    }

    /** A public method of the helper by name whose parameters take these types (its return type is Sable's own). */
    @Nullable
    private static MethodHandle find(MethodHandles.Lookup l, Object h, String name, Class<?>... args) throws IllegalAccessException {
        for (java.lang.reflect.Method m : h.getClass().getMethods()) {
            if (!m.getName().equals(name) || m.getParameterCount() != args.length || m.getReturnType().isPrimitive()) continue;
            boolean fits = true;
            for (int i = 0; i < args.length; i++) fits &= m.getParameterTypes()[i].isAssignableFrom(args[i]);
            if (fits) return l.unreflect(m);
        }
        return null;
    }

    /** Whether she stands on (is carried by) a ship. */
    public static boolean on(Entity e) {
        init();
        if (helper == null || tracking == null) return false;
        try {
            return tracking.invokeExact(helper, e) != null;
        } catch (Throwable t) {
            return false;
        }
    }

    /** Whether the block lies inside a ship. */
    public static boolean in(Level level, BlockPos pos) {
        init();
        if (helper == null || containing == null) return false;
        try {
            return containing.invokeExact(helper, level, pos) != null;
        } catch (Throwable t) {
            return false;
        }
    }
}
