package local.maidbrain.mixin.tlm;

import com.github.tartaricacid.touhoulittlemaid.ai.manager.entity.UserPromptContexts;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import local.maidbrain.journal.JournalContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Lets her journal context see the message it's built for: TLM's {@code addContext(maid, message)} builds the
 * {@code <context>} block (calling the context providers, the journal's among them) and puts it before the message.
 * Optional: if TLM changes this method, the journal context simply doesn't pick entries by the message.
 */
@Mixin(value = UserPromptContexts.class, remap = false)
public abstract class UserPromptContextsMixin {
    @Inject(method = "addContext", at = @At("HEAD"), require = 0)
    private static void maidbrain$message(EntityMaid maid, String userMsg, CallbackInfoReturnable<String> cir) {
        JournalContext.MESSAGE.set(userMsg);
    }

    @Inject(method = "addContext", at = @At("RETURN"), require = 0)
    private static void maidbrain$done(EntityMaid maid, String userMsg, CallbackInfoReturnable<String> cir) {
        JournalContext.MESSAGE.remove();
    }
}
