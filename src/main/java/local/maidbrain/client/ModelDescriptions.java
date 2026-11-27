package local.maidbrain.client;

import com.github.tartaricacid.touhoulittlemaid.client.resource.CustomPackLoader;
import com.github.tartaricacid.touhoulittlemaid.compat.ysm.YsmCompat;
import com.github.tartaricacid.touhoulittlemaid.util.ParseI18n;
import java.util.List;
import local.maidbrain.MaidBrain;
import local.maidbrain.net.Payloads.MaidEntry;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/**
 * A maid model's description, as TLM's chat screen sends it ({@code ChatClientInfo.getMaidDescription} in TLM 1.5.3):
 * the model pack's description lines, none for a Yes Steve Model. Works without the maid being loaded on the client.
 */
@OnlyIn(Dist.CLIENT)
final class ModelDescriptions {
    private ModelDescriptions() {}

    static List<String> of(MaidEntry maid) {
        try {
            if (maid.ysm() && YsmCompat.isInstalled()) return List.of();
            return CustomPackLoader.MAID_MODELS.getInfo(maid.modelId())
                    .map(info -> ParseI18n.parse(info.getDescription()).stream().map(Component::getString).toList())
                    .orElse(List.of());
        } catch (Throwable t) {
            MaidBrain.LOG.warn("Maid Brain: couldn't read the description of model {}", maid.modelId(), t);
            return List.of();
        }
    }
}
