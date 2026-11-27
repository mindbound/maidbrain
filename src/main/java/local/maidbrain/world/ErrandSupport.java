package local.maidbrain.world;

import com.github.tartaricacid.touhoulittlemaid.entity.ai.brain.MaidBrain;
import com.github.tartaricacid.touhoulittlemaid.entity.ai.brain.task.MaidFollowOwnerTask;
import com.github.tartaricacid.touhoulittlemaid.entity.ai.brain.task.MaidFollowOwnerVehicleTask;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.Brain;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Method;
import java.util.Arrays;

/**
 * Whether the errand mixins are in place: each target method must exist in TLM's class with the expected signature (a
 * HEAD or TAIL injection then always finds its spot), and Maid Brain's handler must have been merged into that class.
 * If either fails (a TLM update), errands stay off and her tools say so; nothing breaks.
 */
public final class ErrandSupport {
    private static volatile boolean checked;
    private static volatile String why;

    private ErrandSupport() {}

    @Nullable
    public static String whyNot() {
        if (!checked) {
            why = check();
            checked = true;
            if (why == null) local.maidbrain.MaidBrain.LOG.info("Maid Brain: errands on");
            else local.maidbrain.MaidBrain.LOG.warn("Maid Brain: errands off: {}", why);
        }
        return why;
    }

    private static String check() {
        try {
            String w;
            if ((w = hook(EntityMaid.class, "isWithinRestriction", "maidbrain$errandWithin", BlockPos.class)) != null) return w;
            if ((w = hook(EntityMaid.class, "teleportToOwner", "maidbrain$errandTeleport", LivingEntity.class)) != null) return w;
            if ((w = hook(MaidFollowOwnerTask.class, "checkExtraStartConditions", "maidbrain$errandFollow", ServerLevel.class, EntityMaid.class)) != null) return w;
            if ((w = hook(MaidFollowOwnerVehicleTask.class, "checkExtraStartConditions", "maidbrain$errandFollowVehicle", ServerLevel.class, EntityMaid.class)) != null) return w;
            if ((w = hook(MaidBrain.class, "registerBrainGoals", "maidbrain$errandActivity", Brain.class, EntityMaid.class)) != null) return w;
            return null;
        } catch (RuntimeException | LinkageError e) {
            return "TLM's classes couldn't be checked (" + e + ")";
        }
    }

    @Nullable
    private static String hook(Class<?> c, String method, String handler, Class<?>... args) {
        try {
            c.getDeclaredMethod(method, args);
        } catch (NoSuchMethodException e) {
            return c.getSimpleName() + "." + method + Arrays.toString(args) + " is missing (TLM changed)";
        }
        for (Method m : c.getDeclaredMethods()) if (m.getName().contains(handler)) return null;
        return "the hook into " + c.getSimpleName() + "." + method + " wasn't applied";
    }

    /** For the self-test: check again. */
    static void recheck() {
        checked = false;
    }
}
