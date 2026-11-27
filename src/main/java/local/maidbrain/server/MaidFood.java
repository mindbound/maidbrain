package local.maidbrain.server;

import com.github.tartaricacid.touhoulittlemaid.api.task.meal.IMaidMeal;
import com.github.tartaricacid.touhoulittlemaid.api.task.meal.MaidMealType;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.entity.task.meal.MaidMealManager;
import java.util.List;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * The food a maid carries: items in her hands and backpack that one of TLM's heal meals lets her eat, the way TLM
 * 1.5.3's {@code MaidHealSelfTask} looks for them. (TLM maids eat to heal, and at work and home meals; the hunger value
 * TLM stores for each maid is not used by anything in 1.5.3.)
 */
public final class MaidFood {
    private MaidFood() {}

    public static int count(EntityMaid maid) {
        try {
            List<IMaidMeal> meals = MaidMealManager.getMaidMeals(MaidMealType.HEAL_MEAL);
            int n = 0;
            for (InteractionHand hand : InteractionHand.values()) {
                ItemStack stack = maid.getItemInHand(hand);
                if (edible(maid, meals, stack, hand)) n += stack.getCount();
            }
            IItemHandler backpack = maid.getAvailableBackpackInv();
            for (int i = 0; i < backpack.getSlots(); i++) {
                ItemStack stack = backpack.getStackInSlot(i);
                if (edible(maid, meals, stack, InteractionHand.OFF_HAND)) n += stack.getCount();
            }
            return n;
        } catch (RuntimeException e) {
            return -1; // unknown
        }
    }

    private static boolean edible(EntityMaid maid, List<IMaidMeal> meals, ItemStack stack, InteractionHand hand) {
        if (stack.isEmpty()) return false;
        for (IMaidMeal meal : meals) if (meal.canMaidEat(maid, stack, hand)) return true;
        return false;
    }
}
