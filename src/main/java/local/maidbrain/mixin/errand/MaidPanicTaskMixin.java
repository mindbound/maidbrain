package local.maidbrain.mixin.errand;

import com.github.tartaricacid.touhoulittlemaid.entity.ai.brain.task.MaidPanicTask;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import local.maidbrain.world.Safety;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 0.14.0: while she falls back to safety she doesn't panic. TLM's panic (for tasks that allow it) runs her from the
 * nearest hostile, wherever that leads; the retreat takes her to a safe place.
 */
@Mixin(value = MaidPanicTask.class, remap = false)
public abstract class MaidPanicTaskMixin {
    @Inject(method = "canPanic(Lcom/github/tartaricacid/touhoulittlemaid/entity/passive/EntityMaid;)Z", at = @At("HEAD"), cancellable = true, require = 0)
    private static void maidbrain$noPanicWhileRetreating(EntityMaid maid, CallbackInfoReturnable<Boolean> cir) {
        if (Safety.retreating(maid)) cir.setReturnValue(false);
    }
}
