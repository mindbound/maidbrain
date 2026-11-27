package local.maidbrain.mixin.errand;

import com.github.tartaricacid.touhoulittlemaid.entity.ai.brain.task.MaidFollowOwnerVehicleTask;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import local.maidbrain.world.Errands;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** On an errand, she doesn't follow her master's vehicle either; nor when told to get off it (0.10.2). */
@Mixin(value = MaidFollowOwnerVehicleTask.class, remap = false)
public abstract class MaidFollowOwnerVehicleTaskMixin {
    @Inject(method = "checkExtraStartConditions(Lnet/minecraft/server/level/ServerLevel;Lcom/github/tartaricacid/touhoulittlemaid/entity/passive/EntityMaid;)Z",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void maidbrain$errandFollowVehicle(ServerLevel level, EntityMaid maid, CallbackInfoReturnable<Boolean> cir) {
        if (Errands.busy(maid) || local.maidbrain.world.Riding.stayingOff(maid)) cir.setReturnValue(false);
    }
}
