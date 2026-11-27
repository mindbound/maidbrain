package local.maidbrain.mixin.tlm;

import com.github.tartaricacid.touhoulittlemaid.ai.manager.entity.LLMCallback;
import com.github.tartaricacid.touhoulittlemaid.ai.service.llm.LLMMessage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

/** 0.17.2: replaces a request's messages when its list can't be changed in place (the language line). */
@Mixin(value = LLMCallback.class, remap = false)
public interface LLMCallbackMessagesAccessor {
    @Mutable
    @Accessor(value = "messages", remap = false)
    void maidbrain$setMessages(List<LLMMessage> messages);
}
