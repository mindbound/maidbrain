package local.maidbrain.client;

import com.github.tartaricacid.touhoulittlemaid.config.subconfig.AIConfig;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.network.message.ai.OpenMaidAIChatPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/**
 * Opens Touhou Little Maid's own AI chat screen for a maid: her persona (Custom Setting) and Owner Name (✎), her LLM
 * and voice settings (⚙), her history (🕑). TLM 1.5.3 opens it only with vanilla's Chat key while looking at the maid
 * ({@code PressAIChatKeyEvent}); this sends the same request ({@code OpenMaidAIChatPacket}), so TLM's own checks apply:
 * the server answers only for the maid's owner, and the client opens the screen only for a maid it has loaded.
 */
@OnlyIn(Dist.CLIENT)
public final class TlmAiChat {
    private TlmAiChat() {}

    /** Why it can't open for this maid now, or null if it can. */
    @Nullable
    public static Component whyNot(int entityId) {
        Minecraft mc = Minecraft.getInstance();
        if (!AIConfig.LLM_ENABLED.get()) return Component.translatable("ai.touhou_little_maid.chat.disable");
        if (mc.level == null || !(mc.level.getEntity(entityId) instanceof EntityMaid)) {
            return Component.translatable("maidbrain.ai_chat.too_far");
        }
        return null;
    }

    public static void open(int entityId) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || whyNot(entityId) != null) return;
        // From TLM's maid screen: close its container properly first (TLM's screen replaces it).
        if (mc.player.containerMenu != mc.player.inventoryMenu) mc.player.closeContainer();
        PacketDistributor.sendToServer(new OpenMaidAIChatPacket(entityId));
    }
}
