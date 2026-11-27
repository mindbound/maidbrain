package local.maidbrain.world;

import net.minecraft.core.BlockPos;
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
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Named places, one list per owner, shared by all their maids (the household), saved with the world
 * ({@code data/maidbrain_places.dat}). A place is a name, a spot in a dimension, an optional note, who marked it and
 * when. Names are matched loosely: case, extra spaces and a leading "the", "our", "my" or "your" don't count.
 * 0.14.0: any of them (marked or on the master's map) can be a safe place, to fall back to when a maid is badly hurt or
 * outmatched; kept by name key per owner, so a map waypoint can be one too.
 */
public final class Places extends SavedData {
    public static final String ID = "maidbrain_places";
    public static final int MAX_NAME = 48, MAX_NOTE = 200, MAX_PER_OWNER = 200;

    public record Place(String name, String dim, BlockPos pos, String note, String markedBy, long day, Terms terms) {
        /** A household place for good (as all were before 0.21.5). */
        public Place(String name, String dim, BlockPos pos, String note, String markedBy, long day) {
            this(name, dim, pos, note, markedBy, day, Terms.HOUSEHOLD);
        }
    }

    /**
     * 0.21.5, her own places: whose idea it was ({@code own}: the maid's, not her master's), which maid marked it
     * ({@code maker}, a UUID; "" before 0.21.5), and how long it stays: until a time of day ({@code untilTime}, the
     * overworld's day time; 0 for no end), until what it marks is gone ({@code untilGone}: what she remembers there, as
     * recall_seen finds it), or for one run of a routine ({@code run}). None of these: for good.
     */
    public record Terms(boolean own, String maker, long untilTime, String untilGone, String run) {
        public static final Terms HOUSEHOLD = new Terms(false, "", 0, "", "");

        public boolean permanent() {
            return untilTime <= 0 && untilGone.isEmpty() && run.isEmpty();
        }
    }

    /** Her own places at most, per household (the oldest temporary one goes to make room). */
    public static final int MAX_OWN = 24;
    /** How near what an until-gone place marks must still be remembered for the place to stay. */
    public static final int GONE_RADIUS = 8;

    private final Map<UUID, LinkedHashMap<String, Place>> byOwner = new HashMap<>();
    /** 0.14.0: the keys of the places that are safe places, per owner. */
    private final Map<UUID, java.util.LinkedHashSet<String>> safe = new HashMap<>();

    /** The server, for the map's waypoints (set by {@link #get}). */
    private transient MinecraftServer server;

    public static Places get(MinecraftServer server) {
        Places p = server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Places::new, Places::load, null), ID);
        p.server = server;
        return p;
    }

    /** The key a name is matched by. */
    public static String key(String name) {
        String k = name == null ? "" : name.toLowerCase(Locale.ROOT).replaceAll("[\\s_]+", " ").trim();
        k = k.replaceAll("^(the|our|my|your) ", "");
        return k.replaceAll("[\"'`]", "").trim();
    }

    /** The household's places: those marked, then the waypoints on the master's map (0.12.0) not named the same. */
    public List<Place> all(UUID owner) {
        return List.copyOf(named(owner).values());
    }

    /** Only the places marked (not the map's). */
    public List<Place> marked(UUID owner) {
        Map<String, Place> m = byOwner.get(owner);
        return m == null ? List.of() : List.copyOf(m.values());
    }

    /** By key: the marked places, then the map's waypoints (a marked place wins a name). */
    private Map<String, Place> named(UUID owner) {
        Map<String, Place> out = new LinkedHashMap<>();
        Map<String, Place> m = byOwner.get(owner);
        if (m != null) out.putAll(m);
        if (server != null) for (Place p : MapWaypoints.places(server, owner)) out.putIfAbsent(key(p.name()), p);
        return out;
    }

    /**
     * The place by this name: exactly, else the only one whose name starts with it or contains it; null when there's
     * none or more than one.
     */
    @Nullable
    public Place find(UUID owner, String name) {
        Place p = match(named(owner), name);
        return p != null && server != null && MapWaypoints.fromMap(p) ? MapWaypoints.grounded(server, p) : p;
    }

    @Nullable
    private static Place match(Map<String, Place> m, String name) {
        String k = key(name);
        if (m.isEmpty() || k.isEmpty()) return null;
        Place exact = m.get(k);
        if (exact != null) return exact;
        List<Place> starts = new ArrayList<>(), contains = new ArrayList<>();
        for (Map.Entry<String, Place> e : m.entrySet()) {
            if (e.getKey().startsWith(k)) starts.add(e.getValue());
            else if (e.getKey().contains(k) || k.contains(e.getKey())) contains.add(e.getValue());
        }
        if (starts.size() == 1) return starts.getFirst();
        if (starts.isEmpty() && contains.size() == 1) return contains.getFirst();
        return null;
    }

    /** Places whose names come close to this one (for "did you mean"). */
    public List<String> similar(UUID owner, String name) {
        String k = key(name);
        List<String> out = new ArrayList<>();
        for (Place p : all(owner)) {
            String pk = key(p.name());
            if (!k.isEmpty() && (pk.startsWith(k) || pk.contains(k) || k.contains(pk))) out.add(p.name());
        }
        return out;
    }

    /** Marks (or moves) a place; the place it replaced, if any. Throws IllegalStateException when the list is full. */
    @Nullable
    public Place mark(UUID owner, Place place) {
        LinkedHashMap<String, Place> m = byOwner.computeIfAbsent(owner, k -> new LinkedHashMap<>());
        String k = key(place.name());
        if (!m.containsKey(k) && m.size() >= MAX_PER_OWNER) throw new IllegalStateException("full");
        Place old = m.put(k, place);
        setDirty();
        touched(owner);
        return old;
    }

    /** 0.21.5: the marked place by exactly this name (not loosely, not the map's), or null. */
    @Nullable
    public Place markedExact(UUID owner, String name) {
        Map<String, Place> m = byOwner.get(owner);
        return m == null ? null : m.get(key(name));
    }

    /** 0.21.5: whether the master's map has a waypoint by exactly this name. */
    public boolean onMapExact(UUID owner, String name) {
        if (server == null) return false;
        String k = key(name);
        for (Place p : MapWaypoints.places(server, owner)) if (key(p.name()).equals(k)) return true;
        return false;
    }

    /** 0.21.5: the maids' own places of this household, oldest first. */
    public List<Place> own(UUID owner) {
        List<Place> out = new ArrayList<>();
        for (Place p : marked(owner)) if (p.terms().own()) out.add(p);
        out.sort(java.util.Comparator.comparingLong(Place::day));
        return out;
    }

    /** 0.21.5: removes a place by its exact key, quietly (expiry, a run's end); the place, or null. */
    @Nullable
    public Place remove(UUID owner, String name) {
        Map<String, Place> m = byOwner.get(owner);
        if (m == null) return null;
        Place p = m.remove(key(name));
        if (p == null) return null;
        java.util.Set<String> s = safe.get(owner);
        if (s != null) s.remove(key(name));
        setDirty();
        touched(owner);
        return p;
    }

    /** 0.21.5: the places made for this routine run, removed at its end; what was removed. */
    public List<Place> forgetRun(UUID owner, String run) {
        List<Place> out = new ArrayList<>();
        if (run == null || run.isEmpty()) return out;
        for (Place p : marked(owner)) if (run.equals(p.terms().run())) out.add(p);
        for (Place p : out) remove(owner, p.name());
        return out;
    }

    /** All households with marked places (for the sweep). */
    public java.util.Set<UUID> owners() {
        return java.util.Set.copyOf(byOwner.keySet());
    }

    @Nullable
    public Place forget(UUID owner, String name) {
        Map<String, Place> m = byOwner.get(owner);
        if (m == null) return null;
        // Resolved as find does, over the map's waypoints too: "map gate" must not fall through to a marked "gate".
        Place p = match(named(owner), name);
        if (p == null || MapWaypoints.fromMap(p)) return null;
        m.remove(key(p.name()));
        java.util.Set<String> s = safe.get(owner);
        if (s != null) s.remove(key(p.name()));
        setDirty();
        touched(owner);
        return p;
    }

    /** 0.21.6: households whose places changed since {@link PlaceSync} last sent them to their master's map. */
    static final java.util.Set<UUID> CHANGED = java.util.concurrent.ConcurrentHashMap.newKeySet();

    static void touched(UUID owner) {
        CHANGED.add(owner);
    }

    /** Whether this place is one of the household's safe places. */
    public boolean isSafe(UUID owner, Place p) {
        java.util.Set<String> s = safe.get(owner);
        return s != null && s.contains(key(p.name()));
    }

    /** Makes a place (one that exists now) a safe place or not; whether that changed anything. */
    public boolean setSafe(UUID owner, Place p, boolean isSafe) {
        java.util.LinkedHashSet<String> s = safe.computeIfAbsent(owner, k -> new java.util.LinkedHashSet<>());
        boolean changed = isSafe ? s.add(key(p.name())) : s.remove(key(p.name()));
        if (changed) setDirty();
        return changed;
    }

    /** The household's safe places that exist now (a forgotten place or a removed waypoint is skipped). */
    public List<Place> safePlaces(UUID owner) {
        java.util.Set<String> s = safe.get(owner);
        if (s == null || s.isEmpty()) return List.of();
        List<Place> out = new ArrayList<>();
        for (Map.Entry<String, Place> e : named(owner).entrySet()) {
            if (!s.contains(e.getKey())) continue;
            Place p = e.getValue();
            out.add(server != null && MapWaypoints.fromMap(p) ? MapWaypoints.grounded(server, p) : p);
        }
        return out;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag owners = new ListTag();
        for (Map.Entry<UUID, LinkedHashMap<String, Place>> e : byOwner.entrySet()) {
            if (e.getValue().isEmpty()) continue;
            CompoundTag o = new CompoundTag();
            o.putUUID("owner", e.getKey());
            ListTag places = new ListTag();
            for (Place p : e.getValue().values()) {
                CompoundTag t = new CompoundTag();
                t.putString("name", p.name());
                t.putString("dim", p.dim());
                t.putIntArray("pos", new int[]{p.pos().getX(), p.pos().getY(), p.pos().getZ()});
                if (!p.note().isEmpty()) t.putString("note", p.note());
                t.putString("markedBy", p.markedBy());
                t.putLong("day", p.day());
                Terms tm = p.terms();
                if (tm.own()) t.putBoolean("own", true);
                if (!tm.maker().isEmpty()) t.putString("maker", tm.maker());
                if (tm.untilTime() > 0) t.putLong("until", tm.untilTime());
                if (!tm.untilGone().isEmpty()) t.putString("untilGone", tm.untilGone());
                if (!tm.run().isEmpty()) t.putString("run", tm.run());
                places.add(t);
            }
            o.put("places", places);
            owners.add(o);
        }
        tag.put("owners", owners);
        ListTag safeTag = new ListTag();
        for (Map.Entry<UUID, java.util.LinkedHashSet<String>> e : safe.entrySet()) {
            if (e.getValue().isEmpty()) continue;
            CompoundTag o = new CompoundTag();
            o.putUUID("owner", e.getKey());
            ListTag keys = new ListTag();
            for (String k : e.getValue()) keys.add(net.minecraft.nbt.StringTag.valueOf(k));
            o.put("keys", keys);
            safeTag.add(o);
        }
        if (!safeTag.isEmpty()) tag.put("safe", safeTag);
        return tag;
    }

    public static Places load(CompoundTag tag, HolderLookup.Provider registries) {
        Places out = new Places();
        for (Tag ot : tag.getList("owners", Tag.TAG_COMPOUND)) {
            CompoundTag o = (CompoundTag) ot;
            if (!o.hasUUID("owner")) continue;
            LinkedHashMap<String, Place> m = new LinkedHashMap<>();
            for (Tag pt : o.getList("places", Tag.TAG_COMPOUND)) {
                CompoundTag t = (CompoundTag) pt;
                int[] p = t.getIntArray("pos");
                if (p.length != 3 || t.getString("name").isBlank()) continue;
                Place place = new Place(t.getString("name"), t.getString("dim"), new BlockPos(p[0], p[1], p[2]), t.getString("note"),
                        t.getString("markedBy"), t.getLong("day"), new Terms(t.getBoolean("own"), t.getString("maker"), t.getLong("until"),
                        t.getString("untilGone"), t.getString("run")));
                m.put(key(place.name()), place);
            }
            out.byOwner.put(o.getUUID("owner"), m);
        }
        for (Tag st : tag.getList("safe", Tag.TAG_COMPOUND)) {
            CompoundTag o = (CompoundTag) st;
            if (!o.hasUUID("owner")) continue;
            java.util.LinkedHashSet<String> keys = new java.util.LinkedHashSet<>();
            for (Tag k : o.getList("keys", Tag.TAG_STRING)) keys.add(k.getAsString());
            out.safe.put(o.getUUID("owner"), keys);
        }
        return out;
    }

    /** "34 blocks north-east" from {@code from} to the place (or "in the_nether" when it's in another dimension). */
    public static String whereFrom(Place p, String fromDim, BlockPos from) {
        if (!p.dim().equals(fromDim)) return "in " + p.dim().replace("minecraft:", "");
        int dx = p.pos().getX() - from.getX(), dz = p.pos().getZ() - from.getZ();
        long dist = Math.round(Math.sqrt((double) dx * dx + (double) dz * dz));
        int dy = p.pos().getY() - from.getY();
        String vertical = Math.abs(dy) >= 8 ? (dy > 0 ? ", " + dy + " up" : ", " + (-dy) + " down") : "";
        return dist < 3 ? "right here" + vertical : dist + " blocks " + local.maidbrain.context.PackContext.direction(dx, dz) + vertical;
    }
}
