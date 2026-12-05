package local.maidbrain.mixin.errand;

import com.github.tartaricacid.touhoulittlemaid.entity.ai.brain.task.MaidCheckRateTask;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import local.maidbrain.world.FarmNudge;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 0.26.7: TLM's farm search brought forward when she knows of a ripe crop and her task has no target ({@link FarmNudge}). */
@Mixin(value = MaidCheckRateTask.class, remap = false)
public abstract class MaidCheckRateTaskMixin {
    @Shadow
    private int nextCheckTickCount;

    @Inject(method = "checkExtraStartConditions(Lnet/minecraft/server/level/ServerLevel;Lcom/github/tartaricacid/touhoulittlemaid/entity/passive/EntityMaid;)Z",
            at = @At("HEAD"), require = 0)
    private void maidbrain$nudge(ServerLevel level, EntityMaid maid, CallbackInfoReturnable<Boolean> cir) {
        if (nextCheckTickCount > 0 && FarmNudge.take(this, maid, nextCheckTickCount)) nextCheckTickCount = 0;
    }
}
