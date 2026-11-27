package local.maidbrain.world;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import local.maidbrain.MaidBrainConfig;
import local.maidbrain.journal.Journal;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;

import java.util.List;
import java.util.UUID;

/**
 * 0.21.5: places she makes by herself: for now Spore's infection at a household place ("infested patch near Home"),
 * hers, until she sees it gone (then {@link PlaceSweep} removes it). The same name moves with the nearest infested
 * block she saw; one per household place.
 */
public final class AutoPlaces {
    /** What an infection place stays for: her memory of infested blocks near it (as recall_seen reads "infested"). */
    public static final String INFESTED = "infested";

    private AutoPlaces() {}

    public static void infection(EntityMaid maid, String near, BlockPos at) {
        if (!MaidBrainConfig.AUTO_PLACES.get()) return;
        MinecraftServer server = maid.getServer();
        UUID owner = maid.getOwnerUUID();
        if (server == null || owner == null) return;
        Places places = Places.get(server);
        String name = "infested patch near " + near;
        Places.Place same = places.markedExact(owner, name);
        if (same != null && (same.terms().permanent() || same.pos().equals(at))) return; // the household's for good, or nothing new
        if (same == null) {
            List<Places.Place> own = places.own(owner);
            if (own.size() >= Places.MAX_OWN) {
                Places.Place oldest = own.stream().filter(p -> !p.terms().permanent()).findFirst().orElse(null);
                if (oldest == null) return;
                places.remove(owner, oldest.name());
            }
        }
        String dim = maid.level().dimension().location().toString();
        try {
            places.mark(owner, new Places.Place(name, dim, at, "Spore's infection, seen by " + maid.getName().getString(), maid.getName().getString(),
                    Journal.today(server), new Places.Terms(true, maid.getUUID().toString(), 0, INFESTED, "")));
        } catch (IllegalStateException full) {
            return;
        }
        if (same == null && MaidBrainConfig.JOURNAL.get()) {
            Journal.add(maid, "told", Journal.SELF, "Marked a place of my own: " + name + " (" + WorldTools.coords(at) + "), until it's gone", 2, false);
        }
    }
}
