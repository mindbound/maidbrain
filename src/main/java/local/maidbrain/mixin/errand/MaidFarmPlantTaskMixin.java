package local.maidbrain.mixin.errand;

import com.github.tartaricacid.touhoulittlemaid.api.task.IFarmTask;
import com.github.tartaricacid.touhoulittlemaid.entity.ai.brain.task.MaidFarmPlantTask;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import local.maidbrain.outcomes.Outcomes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * 0.26.6 (Planner's ask): her cuts, counted where TLM's farm behaviour harvests a crop through its farm task (every farm
 * task goes through {@link IFarmTask#harvest}, add-ons' too), for her Work as step's line. Counting at the block's change
 * instead would also count her master's cuts and other maids'.
 */
@Mixin(value = MaidFarmPlantTask.class, remap = false)
public abstract class MaidFarmPlantTaskMixin {
    @WrapOperation(method = "lambda$start$1", at = @At(value = "INVOKE",
            target = "Lcom/github/tartaricacid/touhoulittlemaid/api/task/IFarmTask;harvest(Lcom/github/tartaricacid/touhoulittlemaid/entity/passive/EntityMaid;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)V"),
            require = 0)
    private void maidbrain$countCut(IFarmTask task, EntityMaid maid, BlockPos pos, BlockState state, Operation<Void> original) {
        original.call(task, maid, pos, state);
        Outcomes.cut(maid, state);
    }
}
