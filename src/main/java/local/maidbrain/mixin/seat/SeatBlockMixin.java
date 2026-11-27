package local.maidbrain.mixin.seat;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.simibubi.create.content.contraptions.actors.seat.SeatBlock;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 0.17.5: Create's seats take a maid only when it's chosen: her master leads her onto one, she takes one herself, or her
 * master is aboard a contraption near her (following him onto a train). A seat she merely walks over no longer catches
 * her (seen in play: Skadi sat on one on her way to the field, and her routine waited there). Applied only when
 * {@link local.maidbrain.create.SeatSupport} finds Create's {@code canBePickedUp} as known.
 */
@Mixin(SeatBlock.class)
public abstract class SeatBlockMixin {
    @Inject(method = "canBePickedUp", at = @At("HEAD"), cancellable = true)
    private static void maidbrain$onlyWhenChosen(Entity passenger, CallbackInfoReturnable<Boolean> cir) {
        if (passenger instanceof EntityMaid maid && !local.maidbrain.world.Seats.mayBeSeated(maid)) cir.setReturnValue(false);
    }
}
