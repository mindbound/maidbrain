package local.maidbrain.link;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import local.maidbrain.MaidBrain;
import local.maidbrain.MaidBrainConfig;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

/**
 * The always-on link: your own living, loaded maids in your dimension within {@code range} blocks (a sphere; Tell Maids
 * searched a 128-block cube). Nearest first.
 */
public final class DirectLink implements MaidLink {
    public static final DirectLink INSTANCE = new DirectLink();
    private static final ResourceLocation ID = MaidBrain.id("direct");

    private DirectLink() {}

    @Override
    public ResourceLocation id() {
        return ID;
    }

    static int range() {
        return MaidBrainConfig.RANGE.get();
    }

    @Override
    public List<EntityMaid> reachable(ServerPlayer player) {
        int r = range();
        return player.serverLevel()
                .getEntitiesOfClass(EntityMaid.class, player.getBoundingBox().inflate(r), m -> reaches(player, m, r))
                .stream()
                .sorted(Comparator.comparingDouble(m -> m.distanceToSqr(player)))
                .toList();
    }

    @Override
    @Nullable
    public EntityMaid find(ServerPlayer player, UUID maid) {
        Entity e = player.serverLevel().getEntity(maid);
        return e instanceof EntityMaid m && reaches(player, m, range()) ? m : null;
    }

    static boolean reaches(ServerPlayer player, EntityMaid maid, int range) {
        // Owner by UUID, as Tell Maids did: TamableAnimal.isOwnedBy looks the owner up among the level's players.
        return maid.isAlive()
                && maid.level() == player.level()
                && player.getUUID().equals(maid.getOwnerUUID())
                && maid.distanceToSqr(player) <= (double) range * range;
    }
}
