package local.maidbrain.create;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;

/**
 * The "worker quotes" a maid says now and then at a fixed crank station (from Maid Use Hand Crank 1.6.2, by sch246;
 * its texts are CC BY-NC-SA 4.0, see the README's credits). The lang keys are {@code message.maidbrain.crank.working.1}
 * to {@code .50}, {@code .master.1} to {@code .13} (with her master's name) and {@code .master2.1} (the name twice).
 */
final class CrankLines {
    static final int WORKING = 50, MASTER = 13, MASTER2 = 1;

    private CrankLines() {}

    static Component random(EntityMaid maid, RandomSource random) {
        int i = random.nextInt(WORKING + MASTER + MASTER2);
        Component owner = maid.getOwner() != null ? maid.getOwner().getName() : Component.literal("Master");
        if (i < WORKING) return Component.translatable("message.maidbrain.crank.working." + (i + 1));
        if (i < WORKING + MASTER) return Component.translatable("message.maidbrain.crank.master." + (i - WORKING + 1), owner);
        return Component.translatable("message.maidbrain.crank.master2.1", owner, owner);
    }
}
