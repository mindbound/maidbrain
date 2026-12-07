package local.maidbrain.server;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

/**
 * 0.26.9: when each player was last seen in this world, by the wall clock and the world's game time, for the welcome
 * greeting ({@link Welcome}): written when they leave and once a minute while they're on (so a crash still leaves a
 * time). In the world's {@code data/maidbrain_presence.dat}.
 */
public final class Presence extends SavedData {
    public static final String ID = "maidbrain_presence";

    /** Last seen: real time (ms since the epoch) and the overworld's game time. */
    public record Seen(long realMs, long gameTime) {}

    private final Map<UUID, Seen> seen = new ConcurrentHashMap<>();

    public static Presence get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Presence::new, Presence::load, null), ID);
    }

    @Nullable
    public Seen seen(UUID player) {
        return seen.get(player);
    }

    public void saw(UUID player, long realMs, long gameTime) {
        seen.put(player, new Seen(realMs, gameTime));
        setDirty();
    }

    /** For the self-test. */
    public void forget(UUID player) {
        if (seen.remove(player) != null) setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        CompoundTag m = new CompoundTag();
        for (Map.Entry<UUID, Seen> e : seen.entrySet()) {
            CompoundTag s = new CompoundTag();
            s.putLong("real", e.getValue().realMs());
            s.putLong("game", e.getValue().gameTime());
            m.put(e.getKey().toString(), s);
        }
        tag.put("seen", m);
        return tag;
    }

    public static Presence load(CompoundTag tag, HolderLookup.Provider registries) {
        Presence p = new Presence();
        CompoundTag m = tag.getCompound("seen");
        for (String key : m.getAllKeys()) {
            try {
                CompoundTag s = m.getCompound(key);
                p.seen.put(UUID.fromString(key), new Seen(s.getLong("real"), s.getLong("game")));
            } catch (IllegalArgumentException ignored) {
                // not a UUID: skipped
            }
        }
        return p;
    }
}
