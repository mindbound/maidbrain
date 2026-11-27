package local.maidbrain.mixin.errand;

import com.github.tartaricacid.touhoulittlemaid.entity.ai.brain.task.MaidFollowOwnerTask;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import local.maidbrain.world.Errands;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** On an errand, she doesn't follow her master (TLM's task would walk or teleport her to him). */
@Mixin(value = MaidFollowOwnerTask.class, remap = false)
public abstract class MaidFollowOwnerTaskMixin {
    @Inject(method = "checkExtraStartConditions(Lnet/minecraft/server/level/ServerLevel;Lcom/github/tartaricacid/touhoulittlemaid/entity/passive/EntityMaid;)Z",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void maidbrain$errandFollow(ServerLevel level, EntityMaid maid, CallbackInfoReturnable<Boolean> cir) {
        if (Errands.busy(maid)) cir.setReturnValue(false);
    }
}
