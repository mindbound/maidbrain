package local.maidbrain.mixin.tlm;

import com.github.tartaricacid.touhoulittlemaid.ai.manager.entity.LLMCallback;
import com.github.tartaricacid.touhoulittlemaid.ai.service.llm.openai.LLMOpenAIClient;
import com.github.tartaricacid.touhoulittlemaid.ai.service.llm.openai.LLMOpenAISite;
import local.maidbrain.mind.MindTrace;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 0.13.0: every request to her LLM site goes into the Mind tab's trace (what it's for, the whole of it kept for her last few). */
@Mixin(value = LLMOpenAIClient.class, remap = false)
public abstract class LLMOpenAIClientMindMixin {
    @Shadow @Final protected LLMOpenAISite site;

    @Inject(method = "chat", at = @At("HEAD"), require = 0)
    private void maidbrain$traceRequest(LLMCallback callback, CallbackInfo ci) {
        local.maidbrain.context.Language.apply(callback, list -> ((LLMCallbackMessagesAccessor) callback).maidbrain$setMessages(list)); // 0.17.2
        try {
            MindTrace.request(callback, site.id(), callback.getMaid().getAiChatManager().getLLMModel());
        } catch (RuntimeException e) {
            local.maidbrain.MaidBrain.LOG.debug("Maid Brain: couldn't trace a request", e);
        }
    }
}
