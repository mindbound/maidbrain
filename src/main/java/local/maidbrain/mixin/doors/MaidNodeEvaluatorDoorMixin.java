package local.maidbrain.mixin.doors;

import com.github.tartaricacid.touhoulittlemaid.entity.ai.navigation.MaidNodeEvaluator;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import local.maidbrain.doors.Doors;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 0.15.0: other mods' doors in a maid's path. TLM's pathfinder sees a closed door of another mod's own kind as a wall
 * (its collision is taller than half a block); for a maid who can open it (Maid Brain's {@link Doors}) it becomes a
 * closed wooden door, which she walks up to and opens. Checked by {@code DoorSupport}.
 */
@Mixin(value = MaidNodeEvaluator.class, remap = false)
public abstract class MaidNodeEvaluatorDoorMixin extends WalkNodeEvaluator {
    @Inject(method = "getMaidBlockPathTypeRaw", at = @At("RETURN"), cancellable = true, require = 0)
    private void maidbrain$doors(PathfindingContext context, int x, int y, int z, CallbackInfoReturnable<PathType> cir) {
        if (!(this.mob instanceof EntityMaid maid)) return;
        PathType t = Doors.pathType(maid, context.level(), new BlockPos(x, y, z), cir.getReturnValue());
        if (t != null) cir.setReturnValue(t);
    }
}
