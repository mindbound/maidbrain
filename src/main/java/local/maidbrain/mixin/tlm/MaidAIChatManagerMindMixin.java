package local.maidbrain.mixin.tlm;

import com.github.tartaricacid.touhoulittlemaid.ai.manager.entity.ChatClientInfo;
import com.github.tartaricacid.touhoulittlemaid.ai.manager.entity.MaidAIChatManager;
import local.maidbrain.mind.MindTrace;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 0.13.0: her master's message, when a chat with her starts (from any screen), goes into the Mind tab's trace. 0.14.0:
 * and the count of errands she started from reports on her own starts over.
 */
@Mixin(value = MaidAIChatManager.class, remap = false)
public abstract class MaidAIChatManagerMindMixin {
    @Inject(method = "chat", at = @At("HEAD"), require = 0)
    private void maidbrain$traceMessage(String message, ChatClientInfo info, ServerPlayer sender, CallbackInfo ci) {
        MindTrace.you(((MaidAIChatManager) (Object) this).getMaid(), message);
        local.maidbrain.report.ReportWording.masterSpoke(((MaidAIChatManager) (Object) this).getMaid()); // 0.14.0: she may start errands from reports again
    }
}
