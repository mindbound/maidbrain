package local.maidbrain.mixin.path;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.MaidNavigationManager;
import local.maidbrain.path.MaidBrainNavigation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Her own pathfinder (0.16.0): Maid Brain's navigation is installed on every maid (server side), when TLM's manager
 * sets up her navigation and whenever it puts its own back ({@code resetNavigation}, after a teleport); while it's hers,
 * TLM's switching between its ground and water navigation stays out of the way (hers handles water itself).
 */
@Mixin(value = MaidNavigationManager.class, remap = false)
public abstract class MaidNavigationManagerMixin {
    @Shadow
    @Final
    private EntityMaid maid;

    @Unique
    private MaidBrainNavigation maidbrain$nav;

    @Inject(method = "<init>", at = @At("TAIL"), require = 0)
    private void maidbrain$install(EntityMaid m, CallbackInfo ci) {
        maidbrain$put();
    }

    @Inject(method = "resetNavigation", at = @At("TAIL"), require = 0)
    private void maidbrain$reinstall(CallbackInfo ci) {
        maidbrain$put();
    }

    @Unique
    private void maidbrain$put() {
        if (maid.level() == null || maid.level().isClientSide || !MaidBrainNavigation.on()) return;
        if (maidbrain$nav == null) maidbrain$nav = new MaidBrainNavigation(maid, maid.level());
        maid.setNavigation(maidbrain$nav);
    }

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true, require = 0)
    private void maidbrain$ours(CallbackInfo ci) {
        if (maid.getNavigation() instanceof MaidBrainNavigation && MaidBrainNavigation.on()) ci.cancel();
    }
}
