package local.maidbrain.mixin.errand;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import local.maidbrain.routines.WorkAs;
import local.maidbrain.world.Errands;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * On an errand, a maid is never outside her home area (so TLM's pathfinding lets her leave it, and her home area's
 * check doesn't walk or teleport her back), and TLM doesn't teleport her to her master (following, or when her chunk
 * unloads). Her home area itself stays as it is. See {@link Errands}; checked by {@code ErrandSupport}.
 *
 * <p>0.17.0, a routine's Work as: while her brain ticks during the step, her home area is the step's work area and she's
 * in home mode, so TLM's tasks work there ({@link WorkAs}; checked by {@code WorkAs.whyNot}).
 */
@Mixin(value = EntityMaid.class, remap = false)
public abstract class EntityMaidErrandMixin {
    @Inject(method = "isWithinRestriction(Lnet/minecraft/core/BlockPos;)Z", at = @At("HEAD"), cancellable = true, require = 0)
    private void maidbrain$errandWithin(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        EntityMaid maid = (EntityMaid) (Object) this;
        WorkAs.Area a = WorkAs.area(maid);
        if (a != null) cir.setReturnValue(a.within(pos));
        else if (Errands.busy(maid)) cir.setReturnValue(true);
    }

    @Inject(method = "teleportToOwner", at = @At("HEAD"), cancellable = true, require = 0)
    private void maidbrain$errandTeleport(LivingEntity owner, CallbackInfoReturnable<Boolean> cir) {
        if (Errands.busy((EntityMaid) (Object) this)) cir.setReturnValue(false);
    }

    @Inject(method = "customServerAiStep", at = @At("HEAD"), require = 0)
    private void maidbrain$workTickStart(CallbackInfo ci) {
        WorkAs.TICKING.set((EntityMaid) (Object) this);
    }

    @Inject(method = "customServerAiStep", at = @At("RETURN"), require = 0)
    private void maidbrain$workTickEnd(CallbackInfo ci) {
        WorkAs.TICKING.remove();
    }

    @Inject(method = "isHomeModeEnable", at = @At("HEAD"), cancellable = true, require = 0)
    private void maidbrain$workHome(CallbackInfoReturnable<Boolean> cir) {
        if (WorkAs.area((EntityMaid) (Object) this) != null) cir.setReturnValue(true);
    }

    @Inject(method = "hasRestriction", at = @At("HEAD"), cancellable = true, require = 0)
    private void maidbrain$workHas(CallbackInfoReturnable<Boolean> cir) {
        if (WorkAs.area((EntityMaid) (Object) this) != null) cir.setReturnValue(true);
    }

    @Inject(method = "getRestrictCenter", at = @At("HEAD"), cancellable = true, require = 0)
    private void maidbrain$workCenter(CallbackInfoReturnable<BlockPos> cir) {
        WorkAs.Area a = WorkAs.area((EntityMaid) (Object) this);
        if (a != null) cir.setReturnValue(a.center());
    }

    @Inject(method = "getRestrictRadius", at = @At("HEAD"), cancellable = true, require = 0)
    private void maidbrain$workRadius(CallbackInfoReturnable<Float> cir) {
        WorkAs.Area a = WorkAs.area((EntityMaid) (Object) this);
        if (a != null) cir.setReturnValue(a.radius());
    }

    @Inject(method = "isWithinRestriction()Z", at = @At("HEAD"), cancellable = true, require = 0)
    private void maidbrain$workWithin(CallbackInfoReturnable<Boolean> cir) {
        EntityMaid maid = (EntityMaid) (Object) this;
        WorkAs.Area a = WorkAs.area(maid);
        if (a != null) cir.setReturnValue(a.within(maid.blockPosition()));
    }

    @Inject(method = "getBrainSearchPos", at = @At("HEAD"), cancellable = true, require = 0)
    private void maidbrain$workSearch(CallbackInfoReturnable<BlockPos> cir) {
        WorkAs.Area a = WorkAs.area((EntityMaid) (Object) this);
        if (a != null) cir.setReturnValue(a.center());
    }
}
