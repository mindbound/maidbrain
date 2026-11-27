package local.maidbrain.world;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import local.maidbrain.MaidBrain;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * 0.21.5: temporary places go when their time is up, and an until-gone place when the maid who marked it no longer
 * remembers what it marks there (she saw it gone). Once a minute; quietly (a line in the log). A place whose maid isn't
 * loaded stays until she is.
 */
public final class PlaceSweep {
    static final int EVERY_TICKS = 1200;

    private PlaceSweep() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> {
            if (e.getServer().getTickCount() % EVERY_TICKS == 0) sweep(e.getServer());
        });
    }

    /** One pass; the places removed. */
    public static List<Places.Place> sweep(MinecraftServer server) {
        List<Places.Place> gone = new ArrayList<>();
        Places places = Places.get(server);
        long now = server.overworld().getDayTime();
        for (UUID owner : places.owners()) {
            for (Places.Place p : places.marked(owner)) {
                Places.Terms t = p.terms();
                if (t.permanent()) continue;
                if (!t.run().isEmpty()) { // a run's places go at its end; here, any its end missed (a run cancelled, a routine changed)
                    EntityMaid m = maid(server, t.maker());
                    if (m != null && !local.maidbrain.routines.Runner.runIds(m).contains(t.run()) && places.remove(owner, p.name()) != null) gone.add(p);
                    continue;
                }
                boolean due = t.untilTime() > 0 && now >= t.untilTime();
                if (!due && !t.untilGone().isEmpty()) due = goneFor(server, p);
                if (due && places.remove(owner, p.name()) != null) {
                    gone.add(p);
                    MaidBrain.LOG.debug("Maid Brain: the place \"{}\" is gone ({})", p.name(), t.untilTime() > 0 && now >= t.untilTime() ? "its time is up" : "what it marked is gone");
                }
            }
        }
        return gone;
    }

    /** Whether the maid who marked it remembers nothing like what it marks near it any more. */
    static boolean goneFor(MinecraftServer server, Places.Place p) {
        if (!local.maidbrain.senses.BlockSight.enabled() || p.terms().maker().isEmpty()) return false;
        EntityMaid maid = maid(server, p.terms().maker());
        if (maid == null) return false;
        return local.maidbrain.senses.Recall.near(maid, p.terms().untilGone().toLowerCase(Locale.ROOT), p.dim(), Vec3.atCenterOf(p.pos()),
                Places.GONE_RADIUS, 1).isEmpty();
    }

    public static EntityMaid maid(MinecraftServer server, String id) {
        UUID u;
        try {
            u = UUID.fromString(id);
        } catch (IllegalArgumentException e) {
            return null;
        }
        for (ServerLevel l : server.getAllLevels()) {
            Entity en = l.getEntity(u);
            if (en instanceof EntityMaid m) return m;
        }
        return null;
    }
}
