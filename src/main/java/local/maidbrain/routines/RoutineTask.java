package local.maidbrain.routines;

import com.github.tartaricacid.touhoulittlemaid.api.task.IMaidTask;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.init.InitSounds;
import com.github.tartaricacid.touhoulittlemaid.util.SoundUtil;
import com.mojang.datafixers.util.Pair;
import local.maidbrain.MaidBrain;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * The maid task "Routine" (0.17.0): in her work shift she runs the household routine chosen for her (in the console, or
 * by her AI's routine_run "as my task"), over and over, 10 seconds apart. The task has no behaviours of its own: the
 * run goes through the errand engine ({@link Runner}).
 */
public final class RoutineTask implements IMaidTask {
    public static final ResourceLocation UID = MaidBrain.id("routine");
    private ItemStack icon;

    @Override
    public ResourceLocation getUid() {
        return UID;
    }

    @Override
    public ItemStack getIcon() {
        if (icon == null) icon = new ItemStack(Items.WRITABLE_BOOK);
        return icon;
    }

    @Override
    @Nullable
    public SoundEvent getAmbientSound(EntityMaid maid) {
        return SoundUtil.environmentSound(maid, InitSounds.MAID_IDLE.get(), 0.3f);
    }

    @Override
    public List<Pair<Integer, BehaviorControl<? super EntityMaid>>> createBrainTasks(EntityMaid maid) {
        return List.of();
    }

    @Override
    public boolean enableLookAndRandomWalk(EntityMaid maid) {
        return true;
    }

    @Override
    public String getMaidActionSummary() {
        return "routine: run the household routine chosen for her (a program of steps her master or she wrote), over and over in "
                + "her work shift. Prefer the routine_run tool with how = \"as my task\", which also says which routine.";
    }
}
