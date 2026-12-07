package local.maidbrain.mixin.tlm;

import com.github.tartaricacid.touhoulittlemaid.ai.manager.entity.LLMCallback;
import com.github.tartaricacid.touhoulittlemaid.ai.service.llm.openai.LLMOpenAIClient;
import com.github.tartaricacid.touhoulittlemaid.ai.service.llm.openai.LLMOpenAISite;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import local.maidbrain.mind.MindTrace;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 0.13.0: every request to her LLM site goes into the Mind tab's trace (what it's for, the whole of it kept for her last
 * few). 0.26.8: old tool results stubbed first ({@code RequestTrims}), and each answer's token usage traced.
 */
@Mixin(value = LLMOpenAIClient.class, remap = false)
public abstract class LLMOpenAIClientMindMixin {
    @Shadow @Final protected LLMOpenAISite site;

    @Inject(method = "chat", at = @At("HEAD"), require = 0)
    private void maidbrain$traceRequest(LLMCallback callback, CallbackInfo ci) {
        local.maidbrain.context.Language.apply(callback, list -> ((LLMCallbackMessagesAccessor) callback).maidbrain$setMessages(list)); // 0.17.2
        local.maidbrain.context.RequestTrims.oldToolResults(callback, list -> ((LLMCallbackMessagesAccessor) callback).maidbrain$setMessages(list)); // 0.26.8
        try {
            MindTrace.request(callback, site.id(), callback.getMaid().getAiChatManager().getLLMModel());
        } catch (RuntimeException e) {
            local.maidbrain.MaidBrain.LOG.debug("Maid Brain: couldn't trace a request", e);
        }
    }

    /** 0.26.8: the usage her site reported with an answer (Agent Tweaks may hand the same answer in twice: traced once). */
    @Inject(method = "handle", at = @At("HEAD"), require = 0)
    private void maidbrain$traceUsage(LLMCallback callback, HttpResponse<String> response, Throwable throwable, HttpRequest request, CallbackInfo ci) {
        try {
            if (throwable == null && response != null && response.statusCode() / 100 == 2) MindTrace.usage(callback, response.body());
        } catch (RuntimeException e) {
            local.maidbrain.MaidBrain.LOG.debug("Maid Brain: couldn't trace a request's usage", e);
        }
    }
}
