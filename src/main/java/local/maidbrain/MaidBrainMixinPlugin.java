package local.maidbrain;

import java.util.List;
import java.util.Set;
import local.maidbrain.create.CrankSupport;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/** The hand crank mixins apply only when {@link CrankSupport} says the crank work is on. */
public final class MaidBrainMixinPlugin implements IMixinConfigPlugin {
    @Override
    public void onLoad(String mixinPackage) {
        String why = CrankSupport.whyNot();
        String seats = local.maidbrain.create.SeatSupport.whyNot();
        if (seats == null) MaidBrain.LOG.info("Maid Brain: Create's seats take maids only when it's chosen");
        else if (!CrankSupport.noCreate()) MaidBrain.LOG.warn("Maid Brain: Create's seats left to Create: {}", seats);
        if (why == null) MaidBrain.LOG.info("Maid Brain: hand crank work on");
        else if (!CrankSupport.noCreate()) MaidBrain.LOG.warn("Maid Brain: hand crank work off: {}", why);
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (mixinClassName.startsWith("local.maidbrain.mixin.seat.")) return local.maidbrain.create.SeatSupport.active(); // 0.17.5
        if (mixinClassName.startsWith("local.maidbrain.mixin.selftalk.")) return selfTalk(); // 0.26.8
        return !mixinClassName.startsWith("local.maidbrain.mixin.crank.") || CrankSupport.active();
    }

    /** 0.26.8: Maid Self-Talk installed (its mixins target its classes). */
    static boolean selfTalk() {
        net.neoforged.fml.loading.LoadingModList mods = net.neoforged.fml.loading.LoadingModList.get();
        return mods != null && mods.getModFileById("maid_self_talk") != null;
    }

    @Override public String getRefMapperConfig() { return null; }
    @Override public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}
    @Override public List<String> getMixins() { return null; }
    @Override public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}
    @Override public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}
}
