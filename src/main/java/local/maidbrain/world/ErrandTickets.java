package local.maidbrain.world;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import local.maidbrain.MaidBrain;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.common.world.chunk.TicketController;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Where each maid's errand keeps chunks loaded: a 3×3 area around one chunk, in one dimension, by her UUID. Kept in
 * the world's data ({@code data/maidbrain_errand_tickets.dat}) beside NeoForge's own record of the tickets, so the
 * tickets can always be found and released, also without the maid: at load, tickets of Maid Brain's that this record
 * doesn't know are dropped; every 30 seconds, a loaded area whose maid isn't there (twice in a row) is released.
 */
public final class ErrandTickets extends SavedData {
    public static final String ID = "maidbrain_errand_tickets";
    static final int SWEEP_TICKS = 600;

    public record Area(String dim, long chunk) {}

    private final Map<UUID, Area> areas = new HashMap<>();
    private final transient Map<UUID, Integer> missing = new HashMap<>();

    static final TicketController CONTROLLER = new TicketController(ResourceLocation.fromNamespaceAndPath(MaidBrain.MODID, "errand"),
            (level, helper) -> {
                ErrandTickets known = get(level.getServer());
                String dim = level.dimension().location().toString();
                for (UUID id : List.copyOf(helper.getEntityTickets().keySet())) {
                    Area a = known.areas.get(id);
                    if (a == null || !a.dim().equals(dim)) {
                        helper.removeAllTickets(id);
                        MaidBrain.LOG.info("Maid Brain: dropped an errand's loaded area nobody knows of ({} in {})", id, dim);
                    }
                }
            });

    public static ErrandTickets get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(ErrandTickets::new, ErrandTickets::load, null), ID);
    }

    @Nullable
    public Area of(UUID maid) {
        return areas.get(maid);
    }

    public int size() {
        return areas.size();
    }

    /** Her loaded area centred on her chunk now (moved if it was elsewhere). */
    public void hold(EntityMaid maid) {
        ServerLevel level = (ServerLevel) maid.level();
        Area want = new Area(level.dimension().location().toString(), ChunkPos.asLong(maid.blockPosition()));
        Area have = areas.get(maid.getUUID());
        if (want.equals(have)) return;
        if (have != null) force(level.getServer(), maid.getUUID(), have, false);
        force(level.getServer(), maid.getUUID(), want, true);
        areas.put(maid.getUUID(), want);
        setDirty();
    }

    /** Her loaded area released, if she has one. */
    public void release(MinecraftServer server, UUID maid) {
        Area have = areas.remove(maid);
        missing.remove(maid);
        if (have == null) return;
        force(server, maid, have, false);
        setDirty();
    }

    /** Releases the areas of maids who aren't in them (gone, moved to another dimension, or never came back). */
    public void sweep(MinecraftServer server) {
        for (Map.Entry<UUID, Area> e : new ArrayList<>(areas.entrySet())) {
            ServerLevel level = level(server, e.getValue().dim());
            Entity there = level == null ? null : level.getEntity(e.getKey());
            if (there instanceof EntityMaid maid && Errands.get(maid) != null) {
                missing.remove(e.getKey());
                continue;
            }
            int n = missing.merge(e.getKey(), 1, Integer::sum);
            if (n >= 2) {
                MaidBrain.LOG.info("Maid Brain: released an errand's loaded area; its maid wasn't there ({})", e.getKey());
                release(server, e.getKey());
            }
        }
    }

    private static void force(MinecraftServer server, UUID maid, Area a, boolean add) {
        ServerLevel level = level(server, a.dim());
        if (level == null) return;
        int cx = ChunkPos.getX(a.chunk()), cz = ChunkPos.getZ(a.chunk());
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) CONTROLLER.forceChunk(level, maid, cx + x, cz + z, add, true);
    }

    @Nullable
    static ServerLevel level(MinecraftServer server, String dim) {
        ResourceLocation id = ResourceLocation.tryParse(dim);
        if (id == null) return null;
        ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION, id);
        return server.getLevel(key);
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Map.Entry<UUID, Area> e : areas.entrySet()) {
            CompoundTag t = new CompoundTag();
            t.putUUID("maid", e.getKey());
            t.putString("dim", e.getValue().dim());
            t.putLong("chunk", e.getValue().chunk());
            list.add(t);
        }
        tag.put("areas", list);
        return tag;
    }

    static ErrandTickets load(CompoundTag tag, HolderLookup.Provider registries) {
        ErrandTickets out = new ErrandTickets();
        for (Tag t : tag.getList("areas", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            if (c.hasUUID("maid")) out.areas.put(c.getUUID("maid"), new Area(c.getString("dim"), c.getLong("chunk")));
        }
        return out;
    }
}
