package local.maidbrain.routines;

import local.maidbrain.world.Places;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The household's routines (0.17.0, section 4 of the build tab): one list per master, shared by their maids, saved with
 * the world ({@code data/maidbrain_routines.dat}). Each routine: its name (unique in the household, case ignored), its
 * JSON, who wrote it (you, or which maid) and the day; the version before the last change is kept, to put back.
 * 0.17.2: renames are remembered (old name -> new name, per master), so a maid whose task names a routine by an old
 * name follows it, loaded or not when it was renamed; a new routine under an old name takes that name back.
 * 0.17.3: a history in place of the one version before: every saved version, numbered, the first and the last
 * {@link #KEEP} kept (the history moves with a rename). Saving the same JSON again adds none; putting an old one back
 * (Apply in the History screen) adds a new version with that JSON. "now" and "before" are still written, so 0.17.2 can
 * read the save.
 */
public final class RoutineStore extends SavedData {
    public static final String ID = "maidbrain_routines";
    public static final int MAX_PER_OWNER = 100, MAX_JSON = 64 * 1024;
    /** Who wrote it when the master did. */
    public static final String YOU = "you";

    /** One saved version: its number (1 for the first), JSON, author, day, and the version it put back (0: none). */
    public record Version(int n, String json, String author, long day, int from) {
        public Version(String json, String author, long day) {
            this(1, json, author, day, 0);
        }

        CompoundTag save() {
            CompoundTag t = new CompoundTag();
            t.putInt("n", n);
            t.putString("json", json);
            t.putString("author", author);
            t.putLong("day", day);
            if (from > 0) t.putInt("from", from);
            return t;
        }

        static Version load(CompoundTag t, int n) {
            return new Version(t.contains("n") ? t.getInt("n") : n, t.getString("json"), t.getString("author"), t.getLong("day"), t.getInt("from"));
        }
    }

    /** A routine: its name and its versions, oldest first; the last is the one in use. */
    public record Entry(String name, List<Version> versions) {
        public Entry {
            versions = List.copyOf(versions);
            if (versions.isEmpty()) throw new IllegalArgumentException("a routine without a version");
        }

        public Version now() {
            return versions.getLast();
        }

        /** The version before the one in use, or null. */
        @Nullable
        public Version before() {
            return versions.size() < 2 ? null : versions.get(versions.size() - 2);
        }

        @Nullable
        public Version version(int n) {
            for (Version v : versions) if (v.n() == n) return v;
            return null;
        }
    }

    /** 0.17.3: versions kept besides the first. */
    public static final int KEEP = 30;

    private final Map<UUID, LinkedHashMap<String, Entry>> byOwner = new HashMap<>();
    /** 0.17.2: per master, the key of an old name -> the name it was renamed to (oldest first, at most MAX_RENAMES). */
    private final Map<UUID, LinkedHashMap<String, String>> renamed = new HashMap<>();
    static final int MAX_RENAMES = 200, MAX_HOPS = 32;

    public static RoutineStore get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(RoutineStore::new, RoutineStore::load, null), ID);
    }

    /** The key a name is matched by (case, extra spaces and a leading "the", "our", "my" don't count), as for places. */
    public static String key(String name) {
        return Places.key(name);
    }

    public List<Entry> all(UUID owner) {
        Map<String, Entry> m = byOwner.get(owner);
        return m == null ? List.of() : List.copyOf(m.values());
    }

    @Nullable
    public Entry find(UUID owner, String name) {
        Map<String, Entry> m = byOwner.get(owner);
        return m == null ? null : m.get(key(name));
    }

    /**
     * 0.17.2: the routine a name means now: the one by that name, else the one it was renamed to (following renames
     * one after another); null when there's neither (deleted, or never there).
     */
    @Nullable
    public Entry current(UUID owner, String name) {
        Entry e = find(owner, name);
        if (e != null) return e;
        Map<String, String> rn = renamed.get(owner);
        if (rn == null) return null;
        String at = key(name);
        for (int i = 0; i < MAX_HOPS; i++) {
            String to = rn.get(at);
            if (to == null) return null;
            e = find(owner, to);
            if (e != null) return e;
            at = key(to);
        }
        return null;
    }

    /**
     * Saves a routine (new, or a new version of one: the ones before are kept, see {@link #KEEP}; the same JSON as the
     * one in use adds none). Throws IllegalStateException when the household's list is full or the JSON too long.
     */
    public Entry put(UUID owner, String name, String json, String author, long day) {
        return put(owner, name, json, author, day, 0);
    }

    Entry put(UUID owner, String name, String json, String author, long day, int from) {
        if (json.length() > MAX_JSON) throw new IllegalStateException("the routine is longer than " + MAX_JSON / 1024 + " KB");
        LinkedHashMap<String, Entry> m = byOwner.computeIfAbsent(owner, k -> new LinkedHashMap<>());
        Entry old = m.get(key(name));
        if (old == null && m.size() >= MAX_PER_OWNER) throw new IllegalStateException("the household has " + MAX_PER_OWNER + " routines already");
        if (old != null && old.now().json().equals(json)) return old;
        Entry e;
        if (old == null) {
            e = new Entry(name, List.of(new Version(1, json, author, day, from)));
        } else {
            List<Version> vs = new ArrayList<>(old.versions());
            vs.add(new Version(old.now().n() + 1, json, author, day, from));
            while (vs.size() > KEEP + 1) vs.remove(1); // the first stays, and the last KEEP
            e = new Entry(old.name(), vs);
        }
        m.put(key(name), e);
        if (old == null) forgetRename(owner, name); // 0.17.2: the name means this one now
        setDirty();
        return e;
    }

    /** What {@link #apply} did. */
    public enum Applied { DONE, NO_ROUTINE, NO_VERSION, SAME }

    /**
     * 0.17.3: puts version {@code n} back by saving its JSON as a new version ({@code from} = n), so nothing is lost; SAME
     * when it's what's in use already.
     */
    public Applied apply(UUID owner, String name, int n, String author, long day) {
        Entry e = find(owner, name);
        if (e == null) return Applied.NO_ROUTINE;
        Version v = e.version(n);
        if (v == null) return Applied.NO_VERSION;
        if (v.json().equals(e.now().json())) return Applied.SAME;
        put(owner, e.name(), v.json(), author, day, n);
        return Applied.DONE;
    }

    /** Renames one; false when there's none by the old name or the new one is taken. */
    public boolean rename(UUID owner, String from, String to) {
        Map<String, Entry> m = byOwner.get(owner);
        if (m == null || !m.containsKey(key(from)) || to.isBlank()) return false;
        if (!key(from).equals(key(to)) && m.containsKey(key(to))) return false;
        Entry e = m.remove(key(from));
        m.put(key(to), new Entry(to.trim(), e.versions()));
        if (!key(from).equals(key(to))) { // 0.17.2: remembered, and earlier renames to the old name follow on
            LinkedHashMap<String, String> rn = renamed.computeIfAbsent(owner, k -> new LinkedHashMap<>());
            rn.replaceAll((k, v) -> key(v).equals(key(from)) ? to.trim() : v);
            rn.remove(key(from));
            rn.put(key(from), to.trim());
            rn.remove(key(to));
            while (rn.size() > MAX_RENAMES) rn.remove(rn.keySet().iterator().next());
        }
        setDirty();
        return true;
    }

    private void forgetRename(UUID owner, String name) {
        Map<String, String> rn = renamed.get(owner);
        if (rn != null && rn.remove(key(name)) != null) setDirty();
    }

    @Nullable
    public Entry delete(UUID owner, String name) {
        Map<String, Entry> m = byOwner.get(owner);
        Entry e = m == null ? null : m.remove(key(name));
        if (e != null) setDirty();
        return e;
    }

    /** A free name like this one: "Harvest", "Harvest (2)", ... */
    public String freeName(UUID owner, String name) {
        if (find(owner, name) == null) return name;
        for (int i = 2; ; i++) if (find(owner, name + " (" + i + ")") == null) return name + " (" + i + ")";
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag owners = new ListTag();
        for (Map.Entry<UUID, LinkedHashMap<String, Entry>> o : byOwner.entrySet()) {
            if (o.getValue().isEmpty()) continue;
            CompoundTag ot = new CompoundTag();
            ot.putUUID("owner", o.getKey());
            ListTag list = new ListTag();
            for (Entry e : o.getValue().values()) {
                CompoundTag t = new CompoundTag();
                t.putString("name", e.name());
                t.put("now", e.now().save()); // also for 0.17.2, which reads only these two
                if (e.before() != null) t.put("before", e.before().save());
                ListTag vs = new ListTag();
                for (Version v : e.versions()) vs.add(v.save());
                t.put("versions", vs);
                list.add(t);
            }
            ot.put("routines", list);
            Map<String, String> rn = renamed.get(o.getKey());
            if (rn != null && !rn.isEmpty()) {
                ListTag rl = new ListTag();
                for (Map.Entry<String, String> r : rn.entrySet()) {
                    CompoundTag t = new CompoundTag();
                    t.putString("from", r.getKey());
                    t.putString("to", r.getValue());
                    rl.add(t);
                }
                ot.put("renamed", rl);
            }
            owners.add(ot);
        }
        tag.put("owners", owners);
        return tag;
    }

    public static RoutineStore load(CompoundTag tag, HolderLookup.Provider registries) {
        RoutineStore out = new RoutineStore();
        for (Tag ot : tag.getList("owners", Tag.TAG_COMPOUND)) {
            CompoundTag o = (CompoundTag) ot;
            if (!o.hasUUID("owner")) continue;
            LinkedHashMap<String, Entry> m = new LinkedHashMap<>();
            for (Tag rt : o.getList("routines", Tag.TAG_COMPOUND)) {
                CompoundTag t = (CompoundTag) rt;
                if (t.getString("name").isBlank()) continue;
                List<Version> vs = new ArrayList<>();
                if (t.contains("versions", Tag.TAG_LIST)) { // 0.17.3
                    for (Tag vt : t.getList("versions", Tag.TAG_COMPOUND)) vs.add(Version.load((CompoundTag) vt, vs.size() + 1));
                } else { // 0.17.2 and before (also a save 0.17.2 wrote again, without the history): now, and the one before it
                    if (t.contains("before", Tag.TAG_COMPOUND)) vs.add(Version.load(t.getCompound("before"), 1));
                    vs.add(Version.load(t.getCompound("now"), vs.size() + 1));
                }
                if (vs.isEmpty()) continue;
                // 0.17.5: a version that only repeats the one before (0.17.2 kept "before" even when a save changed nothing)
                List<Version> kept = new ArrayList<>();
                for (Version v : vs) if (kept.isEmpty() || v.from() != 0 || !kept.getLast().json().equals(v.json())) kept.add(v);
                m.put(key(t.getString("name")), new Entry(t.getString("name"), kept));
            }
            out.byOwner.put(o.getUUID("owner"), m);
            LinkedHashMap<String, String> rn = new LinkedHashMap<>();
            for (Tag rt : o.getList("renamed", Tag.TAG_COMPOUND)) {
                CompoundTag t = (CompoundTag) rt;
                if (!t.getString("from").isBlank() && !t.getString("to").isBlank()) rn.put(t.getString("from"), t.getString("to"));
            }
            if (!rn.isEmpty()) out.renamed.put(o.getUUID("owner"), rn);
        }
        return out;
    }
}
