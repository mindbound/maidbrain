package local.maidbrain.create;

import com.github.tartaricacid.touhoulittlemaid.api.task.IMaidTask;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.init.InitSounds;
import com.github.tartaricacid.touhoulittlemaid.util.SoundUtil;
import com.google.common.collect.Lists;
import com.mojang.datafixers.util.Pair;
import java.util.List;
import local.maidbrain.MaidBrain;
import local.maidbrain.MaidBrainConfig;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * The maid task "Hand Crank": she finds a hand crank near her work area and turns it, powering Create machines, more
 * strongly the fonder she is of her master (ported from Maid Use Hand Crank 1.6.2 by sch246, MIT; this version tells
 * the AI what the task does, which the original's id alone didn't).
 */
public final class CrankTask implements IMaidTask {
    public static final ResourceLocation UID = MaidBrain.id("hand_crank");
    private ItemStack icon;

    @Override
    public ResourceLocation getUid() {
        return UID;
    }

    @Override
    public ItemStack getIcon() {
        if (icon == null) icon = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("create:hand_crank")));
        return icon;
    }

    @Override
    @Nullable
    public SoundEvent getAmbientSound(EntityMaid maid) {
        return SoundUtil.environmentSound(maid, InitSounds.MAID_IDLE.get(), 0.3f);
    }

    @Override
    public List<Pair<Integer, BehaviorControl<? super EntityMaid>>> createBrainTasks(EntityMaid maid) {
        return Lists.newArrayList(Pair.of(MaidBrainConfig.CRANK_PRIORITY.get(), new UseCrank(0.5f)));
    }

    @Override
    public boolean enableLookAndRandomWalk(EntityMaid maid) {
        return MaidBrainConfig.CRANK_RANDOM_WALK.get();
    }

    @Override
    public boolean workPointTask(EntityMaid maid) {
        return true;
    }

    @Override
    public String getMaidActionSummary() {
        return summary(MaidBrainConfig.CRANK_BASE_STRESS.get(), MaidBrainConfig.CRANK_STRESS_PER_POINT.get());
    }

    /** What the AI is told when it chooses a task (TLM's switch_work_task). */
    public static String summary(int base, int perPoint) {
        return "hand_crank: turn Create hand cranks (and crank wheels) to power Create machines with rotation. She takes the "
                + "cranks near her home, or near her master while following, or within " + MaidBrainConfig.CRANK_REACH.get()
                + " blocks of her; she works only in her work shift. Her power grows with favorability: " + base + " SU at none, "
                + (base + 384 * perPoint) + " SU at the highest; from favorability level 2 she can keep two cranks turning, at "
                + "level 3 four. An item frame on a crank makes her turn it the other way. Use when asked to power, crank or run "
                + "a Create machine by hand.";
    }
}
