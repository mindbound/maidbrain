package local.maidbrain.report;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Maid Brain's reports, kept per owner and per maid in the world's saved data (data/maidbrain_reports.dat): the last
 * {@link #PER_MAID} of each maid. Kept here rather than on the maid, so a "she died" report outlives her. Not part of
 * TLM's AI history: reports cost no tokens and don't change what the AI remembers.
 */
public final class ReportStore extends SavedData {
    public static final int PER_MAID = 50;
    /** At most this many maids per owner are kept; the ones reported on longest ago go first. */
    static final int MAX_MAIDS = 128;
    private static final String NAME = "maidbrain_reports";

    /**
     * One report: its kind (see {@link ReportTriggers}), the fixed text, when (game time), a running number, and her own
     * words for it when the LLM worded it (else empty; see {@link ReportWording}).
     */
    public record Entry(String kind, Component text, long gameTime, long id, String words) {
        public Entry withWords(String w) {
            return new Entry(kind, text, gameTime, id, w);
        }
    }

    private final Map<UUID, LinkedHashMap<UUID, Deque<Entry>>> byOwner = new HashMap<>();
    private long nextId;

    public static ReportStore get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(ReportStore::new, ReportStore::load), NAME);
    }

    public synchronized Entry add(UUID owner, UUID maid, String kind, Component text, long gameTime) {
        LinkedHashMap<UUID, Deque<Entry>> maids = byOwner.computeIfAbsent(owner, k -> new LinkedHashMap<>());
        Deque<Entry> log = maids.remove(maid); // re-insert: most recently reported last
        if (log == null) log = new ArrayDeque<>();
        maids.put(maid, log);
        Entry e = new Entry(kind, text, gameTime, nextId++, "");
        log.addLast(e);
        while (log.size() > PER_MAID) log.removeFirst();
        while (maids.size() > MAX_MAIDS) maids.remove(maids.keySet().iterator().next());
        setDirty();
        return e;
    }

    /** Her words for a report; false if the report is gone (capped out, or her reports moved). */
    public synchronized boolean setWords(UUID owner, UUID maid, long id, String words) {
        Map<UUID, Deque<Entry>> maids = byOwner.get(owner);
        Deque<Entry> log = maids == null ? null : maids.get(maid);
        if (log == null) return false;
        List<Entry> all = List.copyOf(log);
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).id() == id) {
                log.clear();
                for (int j = 0; j < all.size(); j++) log.addLast(j == i ? all.get(j).withWords(words) : all.get(j));
                setDirty();
                return true;
            }
        }
        return false;
    }

    /**
     * Moves a maid's reports to a new UUID: TLM's film brings a dead maid back as a new entity (it restores her data
     * but not her UUID), and her reports should come back with her.
     */
    public synchronized void move(UUID from, UUID to) {
        if (from.equals(to)) return;
        for (LinkedHashMap<UUID, Deque<Entry>> maids : byOwner.values()) {
            Deque<Entry> log = maids.remove(from);
            if (log == null) continue;
            Deque<Entry> there = maids.remove(to);
            if (there != null) log.addAll(there);
            maids.put(to, log);
            setDirty();
        }
    }

    /** Oldest first. */
    public synchronized List<Entry> of(UUID owner, UUID maid) {
        Map<UUID, Deque<Entry>> maids = byOwner.get(owner);
        Deque<Entry> log = maids == null ? null : maids.get(maid);
        return log == null ? List.of() : List.copyOf(log);
    }

    @Override
    public synchronized CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        var ops = registries.createSerializationContext(NbtOps.INSTANCE);
        ListTag owners = new ListTag();
        for (var o : byOwner.entrySet()) {
            CompoundTag ot = new CompoundTag();
            ot.putUUID("Owner", o.getKey());
            ListTag maids = new ListTag();
            for (var m : o.getValue().entrySet()) {
                CompoundTag mt = new CompoundTag();
                mt.putUUID("Maid", m.getKey());
                ListTag entries = new ListTag();
                for (Entry e : m.getValue()) {
                    CompoundTag et = new CompoundTag();
                    et.putString("Kind", e.kind());
                    ComponentSerialization.CODEC.encodeStart(ops, e.text()).result().ifPresent(t -> et.put("Text", t));
                    et.putLong("Time", e.gameTime());
                    et.putLong("Id", e.id());
                    if (!e.words().isEmpty()) et.putString("Words", e.words());
                    entries.add(et);
                }
                mt.put("Reports", entries);
                maids.add(mt);
            }
            ot.put("Maids", maids);
            owners.add(ot);
        }
        tag.put("Owners", owners);
        tag.putLong("NextId", nextId);
        return tag;
    }

    public static ReportStore load(CompoundTag tag, HolderLookup.Provider registries) {
        ReportStore store = new ReportStore();
        var ops = registries.createSerializationContext(NbtOps.INSTANCE);
        store.nextId = tag.getLong("NextId");
        for (Tag o : tag.getList("Owners", Tag.TAG_COMPOUND)) {
            CompoundTag ot = (CompoundTag) o;
            LinkedHashMap<UUID, Deque<Entry>> maids = new LinkedHashMap<>();
            for (Tag m : ot.getList("Maids", Tag.TAG_COMPOUND)) {
                CompoundTag mt = (CompoundTag) m;
                Deque<Entry> log = new ArrayDeque<>();
                for (Tag e : mt.getList("Reports", Tag.TAG_COMPOUND)) {
                    CompoundTag et = (CompoundTag) e;
                    Component text = ComponentSerialization.CODEC.parse(ops, et.get("Text")).result().orElse(Component.empty());
                    log.addLast(new Entry(et.getString("Kind"), text, et.getLong("Time"), et.getLong("Id"), et.getString("Words")));
                }
                maids.put(mt.getUUID("Maid"), log);
            }
            store.byOwner.put(ot.getUUID("Owner"), maids);
        }
        return store;
    }
}
