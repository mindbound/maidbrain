package local.maidbrain.doors;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.ModList;
import org.jetbrains.annotations.Nullable;

/**
 * Create: Lights &amp; Controls' keycard doors, when that mod is installed ({@link KeycardsImpl} is the only class that
 * names its classes, and it's touched only then).
 */
final class Keycards {
    static final String MOD = "create_lac";
    private static Boolean present;

    private Keycards() {}

    static boolean present() {
        if (present == null) {
            boolean p = ModList.get() != null && ModList.get().isLoaded(MOD);
            if (p) {
                try {
                    KeycardsImpl.check();
                } catch (LinkageError | RuntimeException | ReflectiveOperationException e) {
                    local.maidbrain.MaidBrain.LOG.warn("Maid Brain: keycard doors off: Create: Lights & Controls changed ({})", e.toString());
                    p = false;
                }
            }
            present = p;
        }
        return present;
    }

    static boolean is(Block b) {
        return present() && KeycardsImpl.is(b);
    }

    /** A card in her hands or bag whose code opens the door (its lower half at {@code base}); null if none. */
    @Nullable
    static ItemStack cardFor(EntityMaid maid, ServerLevel level, BlockPos base) {
        return present() ? KeycardsImpl.cardFor(maid, level, base) : null;
    }

    /** She swipes the card: true if the door took it, false if it refused it, null if the door is busy. */
    @Nullable
    static Boolean swipe(EntityMaid maid, ServerLevel level, BlockPos base, BlockState state, ItemStack card) {
        return present() ? KeycardsImpl.swipe(maid, level, base, state, card) : null;
    }
}
