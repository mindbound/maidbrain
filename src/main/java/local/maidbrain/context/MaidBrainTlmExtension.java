package local.maidbrain.context;

import com.github.tartaricacid.touhoulittlemaid.ai.agent.context.GameContextRegister;
import com.github.tartaricacid.touhoulittlemaid.api.ILittleMaid;
import com.github.tartaricacid.touhoulittlemaid.api.LittleMaidExtension;

/**
 * Maid Brain's entry in Touhou Little Maid's add-on API (found by TLM through the annotation, built with the no-argument
 * constructor). TLM calls it once at startup, on both sides.
 */
@LittleMaidExtension
public final class MaidBrainTlmExtension implements ILittleMaid {
    @Override
    public void registerAIMaidContext(GameContextRegister register) {
        MaidContext.register(register);
        local.maidbrain.journal.JournalContext.register(register);
        local.maidbrain.outcomes.TrackRecord.register(register); // 0.25.0: her track record
        local.maidbrain.world.WorldContext.register(register);
    }

    /** Her journal tools (journal_write, journal_search, journal_read) and world tools (places, errands, her things). */
    @Override
    public void registerAITool(com.github.tartaricacid.touhoulittlemaid.ai.agent.tool.ToolRegister register) {
        local.maidbrain.journal.JournalTools.register(register);
        local.maidbrain.world.WorldTools.register(register);
        local.maidbrain.routines.RoutineTools.register(register); // 0.17.0
    }

    /** The errand keeper in every maid's core activity, and its memory (the errand activity itself: MaidBrainMixin). */
    @Override
    public void addExtraMaidBrain(com.github.tartaricacid.touhoulittlemaid.entity.ai.brain.ExtraMaidBrainManager manager) {
        manager.addExtraMaidBrain(new local.maidbrain.world.Errands.Extra());
        manager.addExtraMaidBrain(new local.maidbrain.doors.DoorKeeper.Extra()); // 0.15.0: other mods' doors
    }

    /** The Hand Crank task, with Create installed (and Maid Use Hand Crank not; see CrankSupport). */
    @Override
    public void addMaidTask(com.github.tartaricacid.touhoulittlemaid.entity.task.TaskManager manager) {
        if (local.maidbrain.create.CrankSupport.active()) manager.add(new local.maidbrain.create.CrankTask());
        manager.add(new local.maidbrain.routines.RoutineTask()); // 0.17.0
    }
}
