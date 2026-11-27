package local.maidbrain.mixin.research;

import local.maidbrain.research.SoundCensus;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The sound census counts level events too (no event for them): only while it runs, and it changes nothing. */
@Mixin(ServerLevel.class)
public abstract class ServerLevelCensusMixin {
    @Inject(method = "levelEvent", at = @At("HEAD"), require = 0)
    private void maidbrain$censusLevelEvent(@Nullable Player player, int type, BlockPos pos, int data, CallbackInfo ci) {
        if (SoundCensus.running()) SoundCensus.onLevelEvent((ServerLevel) (Object) this, type, pos, data, player, false);
    }

    @Inject(method = "globalLevelEvent", at = @At("HEAD"), require = 0)
    private void maidbrain$censusGlobalLevelEvent(int type, BlockPos pos, int data, CallbackInfo ci) {
        if (SoundCensus.running()) SoundCensus.onLevelEvent((ServerLevel) (Object) this, type, pos, data, null, true);
    }
}
