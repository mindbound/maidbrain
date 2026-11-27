package local.maidbrain.doors;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.neoforged.fml.ModList;

/**
 * Create: Stats &amp; Power's powered doors, when that mod is installed ({@link PoweredDoorsImpl} names its classes).
 * A door may have a roster of players with clearance levels, a lockdown, and needs power (or a release by hand).
 */
final class PoweredDoors {
    static final String MOD = "create_stats";
    private static Boolean present;

    private PoweredDoors() {}

    static boolean present() {
        if (present == null) {
            boolean p = ModList.get() != null && ModList.get().isLoaded(MOD);
            if (p) {
                try {
                    PoweredDoorsImpl.check();
                } catch (LinkageError | RuntimeException | ReflectiveOperationException e) {
                    local.maidbrain.MaidBrain.LOG.warn("Maid Brain: powered doors off: Create: Stats & Power changed ({})", e.toString());
                    p = false;
                }
            }
            present = p;
        }
        return present;
    }

    static boolean is(Block b) {
        return present() && PoweredDoorsImpl.is(b);
    }

    /** Whether the one acting (her master's stand-in) may open the door whose lower half is at {@code base}. */
    static boolean mayPass(ServerLevel level, BlockPos base, Player actor) {
        return present() && PoweredDoorsImpl.mayPass(level, base, actor);
    }
}
