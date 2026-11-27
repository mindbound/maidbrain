package local.maidbrain.mixin.tlm;

import com.github.tartaricacid.touhoulittlemaid.ai.manager.entity.LLMCallback;
import com.github.tartaricacid.touhoulittlemaid.ai.manager.response.ResponseChat;
import com.github.tartaricacid.touhoulittlemaid.ai.service.llm.LLMClient;
import com.github.tartaricacid.touhoulittlemaid.ai.service.llm.openai.response.Message;
import local.maidbrain.mind.MindTrace;
import local.maidbrain.report.ToolMarkup;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.net.http.HttpRequest;

/**
 * 0.12.1: a reply that is a tool call written out as text is neither shown nor kept (see {@link ToolMarkup}). Priority
 * 2000 so this runs after the other mods' hooks at the start of {@code onSuccess} (Self-Talk and Agent Tweaks end their
 * chat there), and only then cancels.
 */
@Mixin(value = LLMCallback.class, remap = false, priority = 2000)
public abstract class LLMCallbackMixin {
    @Inject(method = "onSuccess", at = @At("HEAD"), cancellable = true, require = 0)
    private void maidbrain$toolMarkup(ResponseChat response, CallbackInfo ci) {
        if (!ToolMarkup.found(response.getChatText()) && !ToolMarkup.found(response.getTtsText())) {
            MindTrace.said((LLMCallback) (Object) this, response.getChatText(), response.getTtsText());
            return;
        }
        ci.cancel();
        LLMCallback self = (LLMCallback) (Object) this;
        ToolMarkup.rejected(self, self.getMaid(), self.getWaitingChatBubbleId(), response.getChatText());
    }

    @Inject(method = "onFunctionCall", at = @At("HEAD"), require = 0)
    private void maidbrain$traceCalls(Message choice, LLMClient client, CallbackInfo ci) {
        MindTrace.calls((LLMCallback) (Object) this, choice.getToolCalls());
    }

    @Inject(method = "addToolResult", at = @At("HEAD"), require = 0)
    private void maidbrain$traceResult(String result, String toolId, CallbackInfoReturnable<LLMCallback> cir) {
        MindTrace.result((LLMCallback) (Object) this, result, toolId);
    }

    @Inject(method = "onFailure", at = @At("HEAD"), require = 0)
    private void maidbrain$traceFailure(HttpRequest request, Throwable throwable, int errorCode, CallbackInfo ci) {
        MindTrace.failed((LLMCallback) (Object) this, errorCode, throwable);
    }
}
