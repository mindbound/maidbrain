package local.maidbrain.world;

import local.maidbrain.MaidBrainConfig;
import local.maidbrain.net.Payloads;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 0.21.6: sends a household's marked places to its master's client (for Xaero's Minimap, see client.XaeroPlaces): when
 * they join, and within a second of a change. Not the map's own waypoints: those are on the map already.
 */
public final class PlaceSync {
    static final int EVERY_TICKS = 20;

    private PlaceSync() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) send(p);
        });
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> {
            if (e.getServer().getTickCount() % EVERY_TICKS == 0) flush(e.getServer());
        });
    }

    static void flush(MinecraftServer server) {
        if (Places.CHANGED.isEmpty()) return;
        List<UUID> owners = new ArrayList<>(Places.CHANGED);
        Places.CHANGED.removeAll(owners);
        for (UUID owner : owners) {
            ServerPlayer p = server.getPlayerList().getPlayer(owner);
            if (p != null) send(p);
        }
    }

    /** What the master's map gets: the household's marked places. */
    public static List<Payloads.MapPlace> places(MinecraftServer server, UUID owner) {
        List<Payloads.MapPlace> out = new ArrayList<>();
        for (Places.Place p : Places.get(server).marked(owner)) {
            out.add(new Payloads.MapPlace(p.name(), p.dim(), p.pos().getX(), p.pos().getY(), p.pos().getZ(), p.terms().own(), p.markedBy()));
        }
        return out;
    }

    static void send(ServerPlayer p) {
        if (!MaidBrainConfig.PLACES_ON_MAP.get() || p.getServer() == null) return;
        PacketDistributor.sendToPlayer(p, new Payloads.MapPlaces(places(p.getServer(), p.getUUID())));
    }
}
