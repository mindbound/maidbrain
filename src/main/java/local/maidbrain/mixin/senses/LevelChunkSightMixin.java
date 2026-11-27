package local.maidbrain.mixin.senses;

import local.maidbrain.senses.BlockSight;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 0.18.0, her eyes for blocks: a block that changed makes its 16-block cube be looked through afresh, and a change in a
 * watching maid's view is seen at once ({@link BlockSight#changed}). Server side only; a hash-set add per change.
 */
@Mixin(LevelChunk.class)
public abstract class LevelChunkSightMixin {
    @Shadow
    @Final
    Level level;

    @Inject(method = "setBlockState", at = @At("RETURN"), require = 0)
    private void maidbrain$sightChanged(BlockPos pos, BlockState state, boolean isMoving, CallbackInfoReturnable<BlockState> cir) {
        if (cir.getReturnValue() != null && !this.level.isClientSide()) BlockSight.changed(this.level, pos);
    }
}
