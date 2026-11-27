package local.maidbrain.mixin.path;

import com.github.tartaricacid.touhoulittlemaid.entity.ai.control.MaidMoveControl;
import local.maidbrain.path.MaidBrainNavigation;
import local.maidbrain.path.MoveHold;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.control.MoveControl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * While Maid Brain's navigation has her swimming, TLM's swim steering (which pushes her toward a stale point) stands down;
 * and her navigation can stop the move control when her path is stopped ({@link MoveHold}, 0.16.1).
 */
@Mixin(value = MaidMoveControl.class, remap = false)
public abstract class MaidMoveControlSwimMixin extends MoveControl implements MoveHold {
    private MaidMoveControlSwimMixin(Mob mob) {
        super(mob);
    }

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true, require = 0)
    private void maidbrain$ownSwimming(CallbackInfo ci) {
        if (this.mob.getNavigation() instanceof MaidBrainNavigation nav && nav.swimming()) ci.cancel();
    }

    @Override
    public void maidbrain$hold() {
        this.operation = MoveControl.Operation.WAIT;
        this.mob.setZza(0);
    }
}
