package local.maidbrain.link;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

/** The links in use, in order of preference. */
public final class MaidLinks {
    private static final List<MaidLink> LINKS = new ArrayList<>(List.of(DirectLink.INSTANCE));

    /** A maid and the link that reaches her. */
    public record Reach(EntityMaid maid, MaidLink link) {}

    private MaidLinks() {}

    public static synchronized void register(MaidLink link) {
        if (!LINKS.contains(link)) LINKS.add(link);
    }

    /** Every maid any link reaches, each once (by the first link that reaches her), in link order. */
    public static synchronized List<Reach> reachable(ServerPlayer player) {
        Map<UUID, Reach> out = new LinkedHashMap<>();
        for (MaidLink link : LINKS) {
            for (EntityMaid maid : link.reachable(player)) out.putIfAbsent(maid.getUUID(), new Reach(maid, link));
        }
        return List.copyOf(out.values());
    }

    @Nullable
    public static synchronized Reach find(ServerPlayer player, UUID maid) {
        for (MaidLink link : LINKS) {
            EntityMaid m = link.find(player, maid);
            if (m != null) return new Reach(m, link);
        }
        return null;
    }
}
