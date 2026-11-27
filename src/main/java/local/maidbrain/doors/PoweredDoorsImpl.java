package local.maidbrain.doors;

import com.createstats.block.PoweredDoorBlock;
import com.createstats.blockentity.PoweredDoorBE;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;

/**
 * The powered door's own checks (Create: Stats &amp; Power 1.16.0): {@code mayOperate(player)} (the roster and
 * clearance, lockdown, sealed or released), then power, or a release by hand when there's none. Opening itself goes
 * through the door's right-click, as a player's would. Loaded only with that mod installed.
 */
final class PoweredDoorsImpl {
    private PoweredDoorsImpl() {}

    static void check() throws ReflectiveOperationException {
        PoweredDoorBE.class.getMethod("mayOperate", Player.class);
        PoweredDoorBE.class.getMethod("mayReleaseByHand", Player.class);
        PoweredDoorBE.class.getMethod("hasPower");
    }

    static boolean is(Block b) {
        return b instanceof PoweredDoorBlock;
    }

    static boolean mayPass(ServerLevel level, BlockPos base, Player actor) {
        if (!(level.getBlockEntity(base) instanceof PoweredDoorBE be)) return false;
        return be.mayOperate(actor) && (be.hasPower() || be.mayReleaseByHand(actor));
    }
}
