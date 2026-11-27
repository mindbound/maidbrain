package local.maidbrain.mixin.errand;

import com.github.tartaricacid.touhoulittlemaid.entity.ai.brain.MaidBrain;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import local.maidbrain.world.Errands;
import net.minecraft.world.entity.ai.Brain;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds Maid Brain's errand activity to every maid brain TLM makes (TLM's add-on API has no hook for a new activity). */
@Mixin(value = MaidBrain.class, remap = false)
public abstract class MaidBrainMixin {
    @Inject(method = "registerBrainGoals", at = @At("TAIL"), require = 0)
    private static void maidbrain$errandActivity(Brain<EntityMaid> brain, EntityMaid maid, CallbackInfo ci) {
        Errands.addActivity(brain);
    }
}
