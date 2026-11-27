package local.maidbrain.world;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 0.21.5: one way to say "where", for her tools that take her somewhere or mark a spot: a household place by name,
 * "here" (where her master stands), something she remembers seeing ("the infested patch", "the wheat field", as
 * recall_seen and check_seen find it), or coordinates ("12 64 -30", "12, -30"). A place's name wins over what she
 * remembers; a name several places share is asked back.
 */
public final class Where {
    public enum Kind { PLACE, MASTER, COORDS, REMEMBERED }

    /**
     * Where it came to: as a place ({@code place.name()} is how to say it: the place's name, "the infested patch at
     * Home", "12, 64, -30"), what kind, how near she needs to get ({@code near}: 0 onto it; what she remembers can be a
     * solid block), and for something remembered, the words she found it by.
     */
    public record Spot(Places.Place place, Kind kind, int near, String query) {}

    public record Result(@Nullable Spot spot, String why) {}

    static final Pattern COORDS = Pattern.compile("^\\(?\\s*(-?\\d{1,8})\\s*[, ]\\s*(-?\\d{1,8})(?:\\s*[, ]\\s*(-?\\d{1,8}))?\\s*\\)?$");
    /** How near she gets to something she remembers, or to coordinates or her master's spot. */
    static final int NEAR_SEEN = 4, NEAR_SPOT = 2;

    private Where() {}

    public static Result resolve(EntityMaid maid, @Nullable String where) {
        String w = where == null ? "" : where.trim();
        MinecraftServer server = maid.getServer();
        UUID owner = maid.getOwnerUUID();
        if (server == null || owner == null) return new Result(null, "You have no master, so no household places.");
        if (w.isEmpty()) return new Result(null, "Say where: a household place, \"here\" (where your master stands), something you remember "
                + "seeing (\"the infested patch\"), or coordinates \"x y z\".");
        String dim = maid.level().dimension().location().toString();
        if (WorldTools.isHere(w)) {
            LivingEntity m = Errands.masterOf.apply(maid);
            if (m == null || m.level() != maid.level()) return new Result(null, WorldTools.NO_HERE);
            return new Result(new Spot(new Places.Place("where your master stands", dim, m.blockPosition(), "where your master stood when asked", "", 0),
                    Kind.MASTER, NEAR_SPOT, ""), "");
        }
        Places places = Places.get(server);
        Places.Place p = places.find(owner, w);
        if (p != null) return new Result(new Spot(p, Kind.PLACE, 0, ""), "");
        if (places.similar(owner, w).size() > 1) return new Result(null, WorldTools.notFound(places, owner, w));
        Matcher c = COORDS.matcher(w);
        if (c.matches()) {
            int x = Integer.parseInt(c.group(1)), y, z;
            if (c.group(3) != null) {
                y = Integer.parseInt(c.group(2));
                z = Integer.parseInt(c.group(3));
            } else {
                z = Integer.parseInt(c.group(2));
                y = surface(maid.level(), x, z, maid.blockPosition().getY());
            }
            BlockPos at = new BlockPos(x, y, z);
            return new Result(new Spot(new Places.Place(x + ", " + y + ", " + z, dim, at, "", "", 0), Kind.COORDS, NEAR_SPOT, ""), "");
        }
        if (local.maidbrain.senses.BlockSight.enabled()) {
            local.maidbrain.senses.BlockMemory.Entry e = local.maidbrain.senses.Recall.target(maid, w);
            if (e != null) {
                BlockPos at = BlockPos.of(local.maidbrain.senses.Recall.nearestPos(e, maid.position()));
                return new Result(new Spot(new Places.Place(local.maidbrain.senses.Recall.label(maid, e), e.dim, at, "", "", 0), Kind.REMEMBERED, NEAR_SEEN, w), "");
            }
        }
        String none = WorldTools.notFound(places, owner, w);
        return new Result(null, none + (local.maidbrain.senses.BlockSight.enabled() ? " Nor do you remember seeing anything called that here." : ""));
    }

    /** The ground's height there (the top of what you'd stand on), or {@code fallback} where the world isn't loaded. */
    static int surface(Level level, int x, int z, int fallback) {
        if (!level.hasChunkAt(new BlockPos(x, 0, z))) return fallback;
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
    }
}
