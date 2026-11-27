package local.maidbrain.mixin.path;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import local.maidbrain.path.MaidBrainNavigation;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Her own swimming (pathfinder design, section 5): while Maid Brain's navigation has her swimming on its path, it moves
 * her instead of TLM's swimming (which skips the game's lift over a bank and NeoForge's swim speed), and flowing water
 * pushes her as it pushes anyone (TLM turns that off while she swims).
 */
@Mixin(value = EntityMaid.class, remap = false)
public abstract class EntityMaidSwimMixin {
    @Inject(method = "travel", at = @At("HEAD"), cancellable = true, require = 0)
    private void maidbrain$swim(Vec3 input, CallbackInfo ci) {
        if (MaidBrainNavigation.travel((EntityMaid) (Object) this)) ci.cancel();
    }

    @Inject(method = "isPushedByFluid", at = @At("HEAD"), cancellable = true, require = 0)
    private void maidbrain$pushed(CallbackInfoReturnable<Boolean> cir) {
        if (((EntityMaid) (Object) this).getNavigation() instanceof MaidBrainNavigation nav && nav.swimming()) cir.setReturnValue(true);
    }
}
