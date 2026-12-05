package local.maidbrain.world;

import com.github.tartaricacid.touhoulittlemaid.api.task.IFarmTask;
import com.github.tartaricacid.touhoulittlemaid.entity.ai.brain.task.MaidFarmMoveTask;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.init.InitEntities;
import java.util.WeakHashMap;
import local.maidbrain.senses.BlockMemory;
import local.maidbrain.senses.BlockWords;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * 0.26.7 (Planner's trace, the user's go, 2026-12-05): TLM's farm task searches for a crop to cut on its own clock, 120 to
 * 239 ticks after a search that found nothing (5 after a cut), and doesn't read her memory. So she could know a crop had
 * ripened and stand waiting for her own task. When her memory shows a ripe crop within her work area and her farm task
 * has neither a walk target nor TLM's target position, the task's next check is brought forward to now. At most every
 * 20 ticks; a nudged search that sets no target puts it off for 200. Her farm work generally, not only Work as.
 */
public final class FarmNudge {
    static final int EVERY = 20, BACK_OFF = 200;
    private static final WeakHashMap<EntityMaid, State> STATES = new WeakHashMap<>();
    /** Nudges given, and the ticks of TLM's wait they cut short (tests). */
    public static long nudges, saved;

    private FarmNudge() {}

    static final class State {
        long wantUntil, nudgedAt, offUntil;
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(FarmNudge::onEntityTick);
    }

    static void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof EntityMaid maid) || maid.level().isClientSide() || !maid.isAlive()) return;
        long now = maid.level().getGameTime();
        if (Math.floorMod(now + maid.getId(), EVERY) != 0) return;
        try {
            tick(maid, now);
        } catch (RuntimeException | LinkageError e) {
            // TLM's insides changed: no nudges
        }
    }

    static void tick(EntityMaid maid, long now) {
        if (!(maid.getTask() instanceof IFarmTask)) {
            STATES.remove(maid);
            return;
        }
        State st = STATES.computeIfAbsent(maid, m -> new State());
        boolean target = maid.getBrain().hasMemoryValue(MemoryModuleType.WALK_TARGET) || maid.getBrain().hasMemoryValue(InitEntities.TARGET_POS.get());
        if (st.nudgedAt > 0 && now - st.nudgedAt >= 10) { // the nudged search: did it find something?
            if (!target) st.offUntil = now + BACK_OFF;
            st.nudgedAt = 0;
        }
        if (target || now < st.offUntil || !ripeKnown(maid)) {
            st.wantUntil = 0;
            return;
        }
        st.wantUntil = now + EVERY;
    }

    /**
     * A ripe crop in her memory within her work area: a Work as step's (round its spot), her home area in home mode, else
     * TLM's work range around her.
     */
    static boolean ripeKnown(EntityMaid maid) {
        Errand e = Errands.get(maid);
        Errand.Step step = e == null ? null : e.step();
        BlockPos c;
        double r;
        if (local.maidbrain.routines.WorkAs.working(maid) && step != null && step.pos() != null) {
            c = step.pos();
            r = local.maidbrain.routines.WorkAs.radius();
        } else if (maid.isHomeModeEnable()) {
            c = maid.getRestrictCenter();
            r = maid.getRestrictRadius();
        } else {
            c = maid.blockPosition();
            r = local.maidbrain.routines.WorkAs.radius();
        }
        for (BlockMemory.Entry en : BlockMemory.of(maid).in(BlockMemory.dim(maid.level()))) {
            if (!en.isArea() || en.centre().distSqr(c) > (r + 8) * (r + 8)) continue;
            for (long p : en.positions()) {
                String s = en.stateAt(p);
                if (s == null || !s.startsWith("age=")) continue;
                int max = BlockWords.maxAge(en.blockAt(p));
                if (max >= 1 && s.equals("age=" + max) && BlockPos.of(p).distSqr(c) <= r * r) return true;
            }
        }
        return false;
    }

    /** From TLM's check clock, {@code waiting} ticks before its own next search: whether this farm search should run now. */
    public static boolean take(Object behaviour, EntityMaid maid, int waiting) {
        if (!(behaviour instanceof MaidFarmMoveTask)) return false;
        State st = STATES.get(maid);
        long now = maid.level().getGameTime();
        if (st == null || st.wantUntil < now) return false;
        st.wantUntil = 0;
        st.nudgedAt = now;
        nudges++;
        saved += waiting;
        local.maidbrain.outcomes.Outcomes.nudged(maid, waiting);
        return true;
    }
}
