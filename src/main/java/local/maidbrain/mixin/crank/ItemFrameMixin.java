package local.maidbrain.mixin.crank;

import com.simibubi.create.content.kinetics.crank.HandCrankBlockEntity;
import local.maidbrain.MaidBrainConfig;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * An item frame can hang where a hand crank is (the crank's block would otherwise count as in the way): a frame there
 * tells a maid to turn that crank the other way (from Maid Use Hand Crank 1.6.2 by sch246, MIT; its second change,
 * which let item frames be placed anywhere regardless of build height and the player's building rights, is left out).
 */
@Mixin(ItemFrame.class)
public abstract class ItemFrameMixin {
    @Redirect(method = "survives", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;noCollision(Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean maidbrain$crankIsNoObstacle(Level level, Entity entity) {
        if (MaidBrainConfig.CRANK_ITEM_FRAMES.get() && level.getBlockEntity(entity.blockPosition()) instanceof HandCrankBlockEntity) return true;
        return level.noCollision(entity);
    }
}
