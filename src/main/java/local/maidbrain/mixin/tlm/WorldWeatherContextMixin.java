package local.maidbrain.mixin.tlm;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import local.maidbrain.senses.Weather;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 0.17.1: TLM's "Weather" line in every message ({@code WorldContexts.WeatherContext}, the world's sunny, raining or
 * thundering, the same everywhere) tells her own sense of the weather where she is instead ({@link Weather}), while
 * {@code context.weather} is on. Optional: if TLM renames the class or method, its own line stays (the self-test
 * checks the line).
 */
@Mixin(targets = "com.github.tartaricacid.touhoulittlemaid.ai.agent.context.prompts.WorldContexts$WeatherContext", remap = false)
public abstract class WorldWeatherContextMixin {
    @Inject(method = "getValue", at = @At("HEAD"), cancellable = true, require = 0)
    private void maidbrain$perceived(EntityMaid maid, CallbackInfoReturnable<String> cir) {
        String s = Weather.contextValue(maid);
        if (s != null) cir.setReturnValue(s);
    }
}
