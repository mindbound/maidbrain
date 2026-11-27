package local.maidbrain.doors;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.mouba.create_lac.block.KeycardDoorBlock;
import com.mouba.create_lac.block.KeycardDoorBlockEntity;
import com.mouba.create_lac.item.CardHelper;
import com.mouba.create_lac.register.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

/**
 * The keycard door's own API (Create: Lights &amp; Controls 2.2.1): a card ({@code create_lac:card}) carries its code in
 * its custom data; the door's block entity keeps the code it was set to, and {@code tryAccess} with the right code
 * swipes, beeps, opens after half a second and closes itself after five. Loaded only with that mod installed.
 */
final class KeycardsImpl {
    private KeycardsImpl() {}

    /** Touches every member used, so a changed mod is caught once, up front. */
    static void check() throws ReflectiveOperationException {
        KeycardDoorBlockEntity.class.getMethod("tryAccess", int.class, int.class, boolean.class);
        KeycardDoorBlockEntity.class.getMethod("getStoredCode");
        KeycardDoorBlockEntity.class.getMethod("isConfigured");
        KeycardDoorBlockEntity.class.getMethod("isBusy");
        KeycardDoorBlock.class.getMethod("frontWorldDirection", Direction.class);
        CardHelper.class.getMethod("getCode", ItemStack.class);
        CardHelper.class.getMethod("isBlank", ItemStack.class);
        CardHelper.class.getMethod("getColor", ItemStack.class);
        ModItems.class.getField("CARD");
    }

    static boolean is(Block b) {
        return b instanceof KeycardDoorBlock;
    }

    @Nullable
    static ItemStack cardFor(EntityMaid maid, ServerLevel level, BlockPos base) {
        if (!(level.getBlockEntity(base) instanceof KeycardDoorBlockEntity be) || !be.isConfigured()) return null;
        int code = be.getStoredCode();
        IItemHandler inv = maid.getAvailableInv(false);
        for (int i = 0; i < inv.getSlots(); i++) {
            ItemStack s = inv.getStackInSlot(i);
            if (s.is(ModItems.CARD.get()) && !CardHelper.isBlank(s) && CardHelper.getCode(s) == code) return s;
        }
        return null;
    }

    @Nullable
    static Boolean swipe(EntityMaid maid, ServerLevel level, BlockPos base, BlockState state, ItemStack card) {
        if (!(level.getBlockEntity(base) instanceof KeycardDoorBlockEntity be) || !(state.getBlock() instanceof KeycardDoorBlock)) return false;
        if (be.isBusy()) return null;
        Direction front = KeycardDoorBlock.frontWorldDirection(state.getValue(KeycardDoorBlock.FACING));
        Vec3 toHer = maid.position().subtract(Vec3.atCenterOf(base));
        boolean fromFront = toHer.x * front.getStepX() + toHer.z * front.getStepZ() >= 0;
        return be.tryAccess(CardHelper.getCode(card), CardHelper.getColor(card), fromFront);
    }
}
