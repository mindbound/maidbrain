package local.maidbrain.create;

/** Added to Create's hand crank by {@code local.maidbrain.mixin.crank.HandCrankBlockEntityMixin}: a maid's turning. */
public interface MaidCrankState {
    /** A maid turned it: this stress capacity (per rpm) for this many ticks. */
    void maidbrain$setPower(float capacity, int ticks);

    float maidbrain$capacity();

    int maidbrain$ticks();
}
