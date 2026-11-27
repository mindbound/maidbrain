package local.maidbrain.mixin.crank;

import com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity;
import com.simibubi.create.content.kinetics.crank.HandCrankBlockEntity;
import local.maidbrain.create.MaidCrankState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A maid's turning on Create's hand crank: the stress capacity she gives and for how long (ported from Maid Use Hand
 * Crank 1.6.2 by sch246, MIT). Saved and synced with the crank; counts down every tick.
 */
@Mixin(HandCrankBlockEntity.class)
public abstract class HandCrankBlockEntityMixin extends GeneratingKineticBlockEntity implements MaidCrankState {
    @Unique
    private float maidbrain$capacity;
    @Unique
    private int maidbrain$ticks;

    protected HandCrankBlockEntityMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void maidbrain$setPower(float capacity, int ticks) {
        maidbrain$capacity = capacity;
        maidbrain$ticks = ticks;
        this.sendData();
    }

    @Override
    public float maidbrain$capacity() {
        return maidbrain$capacity;
    }

    @Override
    public int maidbrain$ticks() {
        return maidbrain$ticks;
    }

    @Inject(method = "write", at = @At("TAIL"))
    private void maidbrain$write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket, CallbackInfo ci) {
        tag.putFloat("maidbrain_crank_capacity", maidbrain$capacity);
        tag.putInt("maidbrain_crank_ticks", maidbrain$ticks);
    }

    @Inject(method = "read", at = @At("TAIL"))
    private void maidbrain$read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket, CallbackInfo ci) {
        maidbrain$capacity = tag.getFloat("maidbrain_crank_capacity");
        maidbrain$ticks = tag.getInt("maidbrain_crank_ticks");
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void maidbrain$tick(CallbackInfo ci) {
        if (maidbrain$ticks > 0 && --maidbrain$ticks == 0) maidbrain$capacity = 0;
    }
}
