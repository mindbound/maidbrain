package local.maidbrain.routines;

import com.github.tartaricacid.touhoulittlemaid.api.task.IMaidTask;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.entity.task.TaskManager;
import local.maidbrain.MaidBrain;
import local.maidbrain.world.Errand;
import local.maidbrain.world.Errands;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.schedule.Activity;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Method;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A routine's Work as (0.17.0, section 3 of the build tab): she does one of her TLM tasks where she is, for a while, as
 * if it were her task and the spot her home. Her task is switched through TLM (which rebuilds her brain; Maid Brain's
 * parts are added to every brain it builds) and put back after; during the step, TLM's home-area methods answer with a
 * circle of TLM's work radius around where she stood (mixins on {@code EntityMaid}, only while her brain ticks, so
 * TLM's tasks see it and nothing else does); her work activity runs, held there by the errand keeper.
 */
public final class WorkAs {
    private WorkAs() {}

    /** The maid whose brain is ticking on this thread (set around TLM's {@code customServerAiStep} by the mixin). */
    public static final ThreadLocal<EntityMaid> TICKING = new ThreadLocal<>();
    /** Maids with a task switch waiting for the end of the tick. */
    static final Set<UUID> SWITCHING = ConcurrentHashMap.newKeySet();

    /** The work area of a Work as step. */
    public record Area(BlockPos center, float radius) {
        public boolean within(BlockPos p) {
            return center.distSqr(p) < (double) radius * radius;
        }
    }

    /** Her work area while her brain ticks in a Work as step that has begun, or null. */
    @Nullable
    public static Area area(EntityMaid maid) {
        if (TICKING.get() != maid || maid.level().isClientSide) return null;
        Errand e = Errands.get(maid);
        Errand.Step s = e == null ? null : e.step();
        if (s == null || s.type() != Errand.Type.WORK || e.workBefore.isEmpty() || s.pos() == null) return null;
        return new Area(s.pos(), radius());
    }

    /**
     * Whether she's in a Work as step that has begun (her walks then are TLM's task's walks: the pathfinder's "tasks"
     * scope, as when the task is her own, not her errand's).
     */
    public static boolean working(EntityMaid maid) {
        Errand e = Errands.get(maid);
        Errand.Step s = e == null ? null : e.step();
        return s != null && s.type() == Errand.Type.WORK && !e.workBefore.isEmpty();
    }

    public static float radius() {
        try {
            return com.github.tartaricacid.touhoulittlemaid.config.subconfig.MaidConfig.MAID_WORK_RANGE.get();
        } catch (RuntimeException | LinkageError e) {
            return 12;
        }
    }

    /** Her home mode as it really is (not the work area's answer). */
    public static boolean realHomeMode(EntityMaid maid) {
        EntityMaid t = TICKING.get();
        TICKING.remove();
        try {
            return maid.isHomeModeEnable();
        } finally {
            if (t != null) TICKING.set(t);
        }
    }

    /** Whether a task switch for her is waiting for the end of the tick (her task is about to change). */
    public static boolean switching(EntityMaid maid) {
        return SWITCHING.contains(maid.getUUID());
    }

    /** Every tick of a Work as step (from the errand keeper): it begins, holds her work activity, and ends on time. */
    public static void tick(ServerLevel level, EntityMaid maid, Errand e, Errand.Step s, long now) {
        if (e.workBefore.isEmpty()) {
            String no = whyNot();
            if (no != null) {
                Errands.stepFailed(maid, new Errands.Why("work_off", no));
                return;
            }
            IMaidTask task = TaskManager.findTask(ResourceLocation.parse(s.item())).orElse(null);
            if (task == null) {
                Errands.stepFailed(maid, new Errands.Why("work_task_gone", s.label()));
                return;
            }
            String why = GameWorld.taskProblem(maid, task);
            if (why != null) {
                Errands.stepFailed(maid, new Errands.Why("work_cant", s.label(), why));
                return;
            }
            e.workBefore = maid.getTask().getUid().toString();
            Errands.saveNow(maid);
            switchTask(level, maid, task);
            local.maidbrain.outcomes.Outcomes.workBegan(maid, s, now); // 0.24.0
            return;
        }
        if (now >= s.until()) {
            restore(maid, e);
            Errands.advanceStep(maid, e, now);
            return;
        }
        local.maidbrain.outcomes.Outcomes.workTick(maid); // 0.24.0: a tick at it
        Brain<EntityMaid> brain = maid.getBrain();
        if (!brain.isActive(Activity.WORK) && maid.canBrainMoving()) brain.setActiveActivityIfPossible(Activity.WORK);
    }

    /** Puts her task back after a Work as step (also when it's cut off). */
    public static void restore(EntityMaid maid, Errand e) {
        if (e.workBefore.isEmpty() || !(maid.level() instanceof ServerLevel level)) return;
        if (e.step() != null) local.maidbrain.outcomes.Outcomes.workEnded(maid, e.step(), level.getGameTime()); // 0.24.0
        IMaidTask before = TaskManager.findTask(ResourceLocation.tryParse(e.workBefore)).orElse(TaskManager.getIdleTask());
        e.workBefore = "";
        Errands.saveNow(maid);
        switchTask(level, maid, before);
    }

    /** Sets her task at the end of this tick (TLM rebuilds her brain then, not in the middle of its tick). */
    static void switchTask(ServerLevel level, EntityMaid maid, IMaidTask task) {
        SWITCHING.add(maid.getUUID());
        level.getServer().tell(new TickTask(level.getServer().getTickCount(), () -> {
            SWITCHING.remove(maid.getUUID());
            if (maid.isAlive() && maid.getTask() != task) maid.setTask(task);
        }));
    }

    private static volatile String why;
    private static volatile boolean checked;

    /** Whether the work-area hooks are in place (null), else why not: Work as then fails with that reason. */
    @Nullable
    public static String whyNot() {
        if (!checked) {
            why = check();
            checked = true;
            if (why != null) MaidBrain.LOG.warn("Maid Brain: Work as off: {}", why);
        }
        return why;
    }

    private static String check() {
        try {
            for (String m : new String[]{"maidbrain$workTick", "maidbrain$workHome", "maidbrain$workCenter", "maidbrain$workRadius", "maidbrain$workHas"}) {
                boolean found = false;
                for (Method x : EntityMaid.class.getDeclaredMethods()) if (x.getName().contains(m)) found = true;
                if (!found) return "the hook " + m + " into TLM's maid wasn't applied";
            }
            return null;
        } catch (RuntimeException | LinkageError e) {
            return "TLM's maid couldn't be checked (" + e + ")";
        }
    }
}
