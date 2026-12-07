package local.maidbrain.mixin.selftalk;

import com.github.tartaricacid.touhoulittlemaid.ai.service.llm.LLMMessage;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.maidmod.selftalk.SelfTalkHistoryAssembler;
import java.util.List;
import local.maidbrain.context.RequestTrims;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 0.26.8: Maid Self-Talk 1.4.2's lines go into a request only from as far back as her TLM history reaches
 * ({@link RequestTrims#selfTalkWithinWindow}). Self-Talk merges them here for her chats (its {@code normalChat} hook) and
 * its own self-talk requests alike. Applied only with Self-Talk installed ({@code MaidBrainMixinPlugin}); stands down
 * (require 0) if the method changes.
 */
@Mixin(value = SelfTalkHistoryAssembler.class, remap = false)
public abstract class SelfTalkHistoryAssemblerMixin {
    @Inject(method = "mergeValidSelfTalk", at = @At("RETURN"), cancellable = true, require = 0)
    private static void maidbrain$withinHistory(EntityMaid maid, List<LLMMessage> history, SelfTalkHistoryAssembler.SourceIndex index,
                                                CallbackInfoReturnable<List<LLMMessage>> cir) {
        try {
            List<LLMMessage> out = RequestTrims.selfTalkWithinWindow(maid, history, cir.getReturnValue());
            if (out != null) cir.setReturnValue(out);
        } catch (RuntimeException e) {
            local.maidbrain.MaidBrain.LOG.debug("Maid Brain: couldn't trim Self-Talk's lines in a request", e);
        }
    }
}
