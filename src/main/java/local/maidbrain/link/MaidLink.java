package local.maidbrain.link;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import java.util.List;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

/**
 * A way for a player to reach their maids for a chat. Version 0.1 has one, {@link DirectLink} (any of your loaded
 * maids within range). Later links (a telephone, a radio) plug in here and can gate the chat behind having one, with
 * their own reach and, eventually, states such as ringing or picked up.
 */
public interface MaidLink {
    ResourceLocation id();

    /** The player's maids this link reaches right now. */
    List<EntityMaid> reachable(ServerPlayer player);

    /** The maid with this UUID if this link reaches her right now, else null. */
    @Nullable
    EntityMaid find(ServerPlayer player, UUID maid);
}
