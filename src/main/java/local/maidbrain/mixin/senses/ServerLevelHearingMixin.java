package local.maidbrain.mixin.senses;

import local.maidbrain.senses.Hearing;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 0.22.0, her hearing: a block broken reaches the server only as a level event (2001, with the block; the client plays
 * its sound), and there's no event for level events, so her ears listen here. Changes nothing.
 */
@Mixin(ServerLevel.class)
public abstract class ServerLevelHearingMixin {
    @Inject(method = "levelEvent", at = @At("HEAD"), require = 0)
    private void maidbrain$hearLevelEvent(@Nullable Player player, int type, BlockPos pos, int data, CallbackInfo ci) {
        if (type == 2001) Hearing.onLevelEvent((ServerLevel) (Object) this, type, pos, data, player);
    }
}
