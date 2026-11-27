package local.maidbrain.path;

import com.mojang.logging.LogUtils;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.attachment.AttachmentType;
import org.slf4j.Logger;

/**
 * The current in a block of water, in blocks a second (pathfinder design, section 5).
 * <ul>
 * <li>Create: Atmospherics' river water (a source block in a river): its own per-chunk data ({@code RiverFlowData},
 * mod id {@code aeronauticswinds}), read by reflection: the heading and the speed, times its {@code riverCurrentStrength}
 * setting, when its {@code enableRiverCurrents} is on. Its override of the game's water flow can't be used off the main
 * thread (it finds the chunk through the level), so the data is read directly.</li>
 * <li>Flowing (not source) water: the game's own flow direction, at {@link #FLOWING_SPEED}.</li>
 * <li>A self-test's stand-in ({@link #override}), which wins over both.</li>
 * </ul>
 */
public final class Currents {
    private static final Logger LOG = LogUtils.getLogger();
    /** The game's flowing water, in blocks a second: an estimate (its push, 0.014 a tick, against water's drag), to calibrate. */
    public static final double FLOWING_SPEED = 1.4;

    /** A self-test's current: fills {@code out} with x and z in blocks a second and returns true, or returns false. */
    public interface Source {
        boolean at(int x, int y, int z, double[] out);
    }

    @Nullable
    public static volatile Source override;

    private static boolean tried;
    @Nullable
    private static AttachmentType<?> flow;
    @Nullable
    private static MethodHandle at, heading, speed;
    @Nullable
    private static Supplier<Boolean> enabled;
    @Nullable
    private static Supplier<Double> strength;

    private Currents() {}

    @SuppressWarnings("unchecked")
    private static synchronized void init() {
        if (tried) return;
        tried = true;
        if (!ModList.get().isLoaded("aeronauticswinds")) return;
        try {
            Class<?> rivers = Class.forName("com.enzonic.aeronauticswinds.river.Rivers");
            Class<?> data = Class.forName("com.enzonic.aeronauticswinds.river.RiverFlowData");
            Class<?> config = Class.forName("com.enzonic.aeronauticswinds.config.WindsConfig");
            Supplier<AttachmentType<?>> f = (Supplier<AttachmentType<?>>) rivers.getField("FLOW").get(null);
            MethodHandles.Lookup l = MethodHandles.publicLookup();
            MethodHandle atH = l.findVirtual(data, "at", MethodType.methodType(int.class, int.class, int.class, int.class));
            MethodHandle headingH = l.findStatic(data, "heading", MethodType.methodType(double.class, int.class));
            MethodHandle speedH = l.findStatic(data, "speed", MethodType.methodType(float.class, int.class));
            Object common = config.getField("COMMON").get(null);
            Supplier<Boolean> en = (Supplier<Boolean>) common.getClass().getField("enableRiverCurrents").get(common);
            Supplier<Double> st = (Supplier<Double>) common.getClass().getField("riverCurrentStrength").get(common);
            flow = f.get();
            at = atH.asType(MethodType.methodType(int.class, Object.class, int.class, int.class, int.class));
            heading = headingH;
            speed = speedH;
            enabled = en;
            strength = st;
            LOG.info("Maid Brain: her pathfinder reads Create: Atmospherics' river currents");
        } catch (Throwable e) {
            flow = null;
            LOG.warn("Maid Brain: Create: Atmospherics is installed, but its river currents couldn't be read ({}); her pathfinder treats its rivers as still water", e.toString());
        }
    }

    /** Atmospherics' river data for a loaded chunk, or null (main thread). */
    @Nullable
    static Object chunkData(LevelChunk c) {
        init();
        if (flow == null) return null;
        try {
            return c.getExistingDataOrNull(flow);
        } catch (Throwable e) {
            return null;
        }
    }

    /**
     * The current at a block of water; false if none. {@code out} gets x and z, in blocks a second. Thread-safe as long as
     * the terrain is (Atmospherics' data is read only).
     */
    public static boolean at(Terrain t, int x, int y, int z, FluidState fs, double[] out) {
        Source o = override;
        if (o != null) return o.at(x, y, z, out);
        if (fs.isSource()) {
            Object data = t.riverData(x >> 4, z >> 4);
            if (data == null || at == null) return false;
            try {
                if (enabled != null && !enabled.get()) return false;
                int bits = (int) at.invokeExact(data, x & 15, y, z & 15);
                if (bits == 0) return false;
                double h = (double) heading.invokeExact(bits);
                double s = (float) speed.invokeExact(bits) * (strength == null ? 1.0 : strength.get());
                out[0] = Math.cos(h) * s;
                out[1] = Math.sin(h) * s;
                return s > 0;
            } catch (Throwable e) {
                return false;
            }
        }
        Vec3 v = fs.getFlow(t, new BlockPos(x, y, z));
        double len = Math.sqrt(v.x * v.x + v.z * v.z);
        if (len < 1e-4) return false;
        out[0] = v.x / len * FLOWING_SPEED;
        out[1] = v.z / len * FLOWING_SPEED;
        return true;
    }
}
