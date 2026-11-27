package local.maidbrain.path;

/**
 * Lets her navigation stop the move control outright (0.16.1; added to TLM's move control by
 * {@code MaidMoveControlSwimMixin}): when her path is stopped, the move control doesn't take one more step towards the
 * last point her steering aimed at (up to a block ahead), which moved and turned her after she sat back down on her
 * spot.
 */
public interface MoveHold {
    void maidbrain$hold();
}
