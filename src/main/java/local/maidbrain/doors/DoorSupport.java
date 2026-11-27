package local.maidbrain.doors;

import com.github.tartaricacid.touhoulittlemaid.entity.ai.navigation.MaidNodeEvaluator;
import java.lang.reflect.Method;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import org.jetbrains.annotations.Nullable;

/**
 * Whether the pathfinder hook is in place (TLM's {@code MaidNodeEvaluator.getMaidBlockPathTypeRaw}, with Maid Brain's
 * handler merged in). Without it she still opens vanilla-type doors TLM's tag misses, but other mods' doors stay walls
 * to her path; the log says why.
 */
public final class DoorSupport {
    private static volatile String why;
    private static volatile boolean checked;

    private DoorSupport() {}

    @Nullable
    public static String whyNot() {
        if (!checked) {
            why = check();
            checked = true;
            if (why == null) local.maidbrain.MaidBrain.LOG.info("Maid Brain: doors on (keycard doors {}, powered doors {})",
                    Keycards.present() ? "on" : "not installed or off", PoweredDoors.present() ? "on" : "not installed or off");
            else local.maidbrain.MaidBrain.LOG.warn("Maid Brain: other mods' doors stay walls to her path: {}", why);
        }
        return why;
    }

    private static String check() {
        try {
            MaidNodeEvaluator.class.getDeclaredMethod("getMaidBlockPathTypeRaw", PathfindingContext.class, int.class, int.class, int.class);
        } catch (NoSuchMethodException e) {
            return "TLM's MaidNodeEvaluator.getMaidBlockPathTypeRaw is missing (TLM changed)";
        } catch (RuntimeException | LinkageError e) {
            return "TLM's pathfinder couldn't be checked (" + e + ")";
        }
        for (Method m : MaidNodeEvaluator.class.getDeclaredMethods()) if (m.getName().contains("maidbrain$doors")) return null;
        return "the hook into TLM's MaidNodeEvaluator wasn't applied";
    }
}
