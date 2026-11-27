package local.maidbrain.mixin.crank;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import local.maidbrain.create.MaidCrankState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/**
 * While a maid turns a hand crank, its stress capacity is hers (her favorability's), not the crank's own (ported from
 * Maid Use Hand Crank 1.6.2 by sch246, MIT).
 */
@Mixin(KineticBlockEntity.class)
public abstract class KineticBlockEntityMixin {
    @Shadow
    protected float lastCapacityProvided;

    @WrapMethod(method = "calculateAddedStressCapacity")
    private float maidbrain$maidCapacity(Operation<Float> original) {
        if ((Object) this instanceof MaidCrankState crank && crank.maidbrain$ticks() > 0) {
            float capacity = crank.maidbrain$capacity();
            this.lastCapacityProvided = capacity;
            return capacity;
        }
        return original.call();
    }
}
