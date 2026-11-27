package local.maidbrain.senses;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.objects.ReferenceLinkedOpenHashSet;
import local.maidbrain.MaidBrain;
import local.maidbrain.MaidBrainConfig;
import local.maidbrain.world.Errands;
import local.maidbrain.world.MapWaypoints;
import local.maidbrain.world.Places;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import net.neoforged.neoforge.attachment.IAttachmentSerializer;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * What a maid remembers of the blocks she saw (0.18.0, step 8 layer 2 with layer 4's block memory): each block that
 * matters, as it was when she last saw it, so it can be out of date on purpose (a chest taken away behind her back is
 * still there to her until she looks again). Her own, saved with her; at most {@code senses.blockMemory} entries, the
 * least important and oldest going first; blocks of little weight away from her household's places fade a while after
 * she last saw them. Container contents stay in {@link local.maidbrain.world.ContainerMemory}.
 * <p>
 * 0.19.0 (phase 2): blocks of the kinds that come in patches (crops, ores, glow, fire, infection, hazards, hazard
 * markings) gather into <b>areas</b>: neighbours of the same sort (within 2 blocks across, 1 up or down) are one
 * entry, a wheat field or an infested patch, holding each block's position and state, counting once toward the cap.
 * Crops, ores and glow gather by block (a wheat field, a copper vein); fire, infection, hazards and markings by kind.
 */
public final class BlockMemory {
    /** Weight at or below which a block away from her household's places fades. */
    public static final int LOW_WEIGHT = 2;
    /** How near (blocks) to a household place a block counts as at it. */
    public static final int PLACE_RADIUS = 32;
    /** How far apart (across; up or down 1) two blocks of an area may be and still be one area. */
    public static final int AREA_GAP = 2;

    public static final Supplier<AttachmentType<Store>> DATA = Errands.ATTACHMENTS.register("seen_blocks",
            () -> AttachmentType.builder(Store::new).serialize(new IAttachmentSerializer<CompoundTag, Store>() {
                @Override
                public Store read(IAttachmentHolder holder, CompoundTag tag, HolderLookup.Provider provider) {
                    return Store.load(tag);
                }

                @Override
                public CompoundTag write(Store store, HolderLookup.Provider provider) {
                    return store.save();
                }
            }).build());

    private BlockMemory() {}

    public static void init() {} // loads the class, so the attachment is registered with the others

    /** Kinds whose areas gather by kind rather than by block (a patch of mixed infested blocks is one patch). */
    static boolean byKind(Noticeable.Kind k) {
        return k == Noticeable.Kind.INFECTION || k == Noticeable.Kind.FIRE || k == Noticeable.Kind.HAZARD || k == Noticeable.Kind.WARNING;
    }

    /**
     * One block as she last saw it, or (0.19.0) an area: its blocks' positions with each one's block and state.
     * {@code state}: "property=value" of the property that matters, or "" (for an area: its first block's).
     */
    public static final class Entry {
        public final String dim;
        /** The block's position; an area's first block still remembered. */
        public long pos;
        public Block block;
        public String state;
        public Noticeable.Kind kind;
        public int weight;
        /** The kind comes in patches (crops, ores...). */
        public boolean area;
        public long first, last;
        /** An area's members: position → index into {@link #blocks} (low 16 bits) and {@link #states} (high 16 bits). */
        @Nullable
        Long2IntOpenHashMap members;
        @Nullable
        List<Block> blocks;
        @Nullable
        List<String> states;

        Entry(String dim, long pos, Block block, String state, Noticeable.Kind kind, int weight, boolean area, long first, long last) {
            this.dim = dim;
            this.pos = pos;
            this.block = block;
            this.state = state;
            this.kind = kind;
            this.weight = weight;
            this.area = area;
            this.first = first;
            this.last = last;
        }

        public boolean isArea() {
            return members != null;
        }

        /** How many blocks: an area's members, else 1. */
        public int count() {
            return members == null ? 1 : members.size();
        }

        public BlockPos blockPos() {
            return BlockPos.of(pos);
        }

        public Block blockAt(long p) {
            if (members == null) return block;
            int v = members.getOrDefault(p, -1);
            return v < 0 ? block : blocks.get(v & 0xFFFF);
        }

        public String stateAt(long p) {
            if (members == null) return state;
            int v = members.getOrDefault(p, -1);
            return v < 0 ? state : states.get(v >>> 16);
        }

        /** The positions it covers: an area's members, else its own. */
        public long[] positions() {
            return members == null ? new long[]{pos} : members.keySet().toLongArray();
        }

        void member(long p, Block b, String st) {
            if (members == null) {
                members = new Long2IntOpenHashMap();
                blocks = new ArrayList<>();
                states = new ArrayList<>();
            }
            int bi = blocks.indexOf(b);
            if (bi < 0) {
                bi = blocks.size();
                blocks.add(b);
            }
            int si = states.indexOf(st);
            if (si < 0) {
                si = states.size();
                states.add(st);
            }
            members.put(p, (si << 16) | (bi & 0xFFFF));
        }

        /** The blocks it is now (an area's palette can hold blocks of members since gone). */
        public java.util.Set<Block> blocksNow() {
            if (members == null) return java.util.Set.of(block);
            java.util.Set<Block> out = new java.util.LinkedHashSet<>();
            for (int v : members.values()) out.add(blocks.get(v & 0xFFFF));
            return out;
        }

        /** The area's middle (its members' average), or the block's. */
        public BlockPos centre() {
            if (members == null || members.isEmpty()) return blockPos();
            double x = 0, y = 0, z = 0;
            for (long p : members.keySet()) {
                x += BlockPos.getX(p);
                y += BlockPos.getY(p);
                z += BlockPos.getZ(p);
            }
            int n = members.size();
            return BlockPos.containing(x / n, y / n, z / n);
        }

        /** Her name for it: the data map's, else the block's own (an area: its first block's). */
        public String name() {
            BlockKinds.Result r = BlockKinds.of(block);
            return r != null && r.name() != null ? r.name() : block.getName().getString();
        }

        /** An area's crops: how many are ripe, of how many with a stage at all ({ripe, aged}). */
        public int[] ripeness() {
            int ripe = 0, aged = 0;
            for (long p : positions()) {
                String s = stateAt(p);
                if (!s.startsWith("age=")) continue;
                aged++;
                if ("ripe".equals(BlockWords.ripeness(blockAt(p), s.substring(4)))) ripe++;
            }
            return new int[]{ripe, aged};
        }

        @Override
        public String toString() {
            return name() + (isArea() ? " ×" + count() : "") + " at " + blockPos().toShortString() + (state.isEmpty() ? "" : " (" + state + ")");
        }
    }

    /** All she remembers: per dimension, by position (an area under each of its members' positions). */
    public static final class Store {
        final Map<String, Long2ObjectOpenHashMap<Entry>> byPos = new HashMap<>();
        /** Per dimension, the entries themselves (each area once), oldest first. */
        final Map<String, ReferenceLinkedOpenHashSet<Entry>> entries = new HashMap<>();
        /** 0.18.2: per dimension, per chunk, the positions remembered there (a glance looks only at the chunks in view). */
        final Map<String, Long2ObjectOpenHashMap<LongArrayList>> byChunk = new HashMap<>();
        int size;
        /** Game time of the last forgetting pass. */
        long pruned;

        /** Entries: single blocks and areas. */
        public int size() {
            return size;
        }

        @Nullable
        Entry get(String dim, long pos) {
            Long2ObjectOpenHashMap<Entry> m = byPos.get(dim);
            return m == null ? null : m.get(pos);
        }

        private void index(String dim, long pos, Entry e) {
            byPos.computeIfAbsent(dim, d -> new Long2ObjectOpenHashMap<>()).put(pos, e);
            LongArrayList l = byChunk.computeIfAbsent(dim, d -> new Long2ObjectOpenHashMap<>()).computeIfAbsent(chunkOf(pos), c -> new LongArrayList());
            if (!l.contains(pos)) l.add(pos);
        }

        private void unindex(String dim, long pos) {
            Long2ObjectOpenHashMap<Entry> m = byPos.get(dim);
            if (m != null) {
                m.remove(pos);
                if (m.isEmpty()) byPos.remove(dim);
            }
            Long2ObjectOpenHashMap<LongArrayList> c = byChunk.get(dim);
            LongArrayList l = c == null ? null : c.get(chunkOf(pos));
            if (l != null) {
                l.rem(pos);
                if (l.isEmpty()) c.remove(chunkOf(pos));
                if (c.isEmpty()) byChunk.remove(dim);
            }
        }

        private void addEntry(Entry e) {
            if (entries.computeIfAbsent(e.dim, d -> new ReferenceLinkedOpenHashSet<>()).add(e)) size++;
        }

        private void dropEntry(Entry e) {
            ReferenceLinkedOpenHashSet<Entry> s = entries.get(e.dim);
            if (s != null && s.remove(e)) {
                size--;
                if (s.isEmpty()) entries.remove(e.dim);
            }
        }

        /** A single block (replacing whatever she remembered there). */
        void put(Entry e) {
            remove(e.dim, e.pos);
            index(e.dim, e.pos, e);
            addEntry(e);
        }

        /** A block joins an area (or, already in it, gets its block and state updated). */
        void join(Entry area, long p, Block b, String st) {
            area.member(p, b, st);
            index(area.dim, p, area);
        }

        static long chunkOf(long pos) {
            return net.minecraft.world.level.ChunkPos.asLong(BlockPos.getX(pos) >> 4, BlockPos.getZ(pos) >> 4);
        }

        /** The positions she remembers in one chunk (null: none). */
        @Nullable
        public LongArrayList inChunk(String dim, long chunk) {
            Long2ObjectOpenHashMap<LongArrayList> m = byChunk.get(dim);
            return m == null ? null : m.get(chunk);
        }

        /** Forgets what she remembered at one position (a block of an area leaves it; an emptied area goes). */
        @Nullable
        Entry remove(String dim, long pos) {
            Entry e = get(dim, pos);
            if (e == null) return null;
            unindex(dim, pos);
            if (e.members != null) {
                e.members.remove(pos);
                if (e.members.isEmpty()) dropEntry(e);
                else if (e.pos == pos) {
                    e.pos = e.members.keySet().iterator().nextLong();
                    e.block = e.blockAt(e.pos);
                    e.state = e.stateAt(e.pos);
                }
            } else {
                dropEntry(e);
            }
            return e;
        }

        /** Forgets a whole entry (an area with all its blocks). */
        void forget(Entry e) {
            for (long p : e.positions()) unindex(e.dim, p);
            dropEntry(e);
        }

        public List<Entry> all() {
            List<Entry> out = new ArrayList<>(size);
            for (ReferenceLinkedOpenHashSet<Entry> s : entries.values()) out.addAll(s);
            return out;
        }

        public Collection<Entry> in(String dim) {
            ReferenceLinkedOpenHashSet<Entry> s = entries.get(dim);
            return s == null ? List.of() : s;
        }

        void clear() {
            byPos.clear();
            entries.clear();
            byChunk.clear();
            size = 0;
        }

        /**
         * Saved with block ids, dimensions and states in palettes, so a thousand entries stay a few tens of KB. An area
         * keeps its members as three arrays (positions, block and state indexes). Version 2 (0.19.0).
         */
        CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            if (size == 0) return tag;
            Map<String, Integer> blocks = new LinkedHashMap<>(), dims = new LinkedHashMap<>(), states = new LinkedHashMap<>();
            ListTag list = new ListTag();
            for (Entry e : all()) {
                CompoundTag t = new CompoundTag();
                t.putInt("d", dims.computeIfAbsent(e.dim, k -> dims.size()));
                t.putLong("p", e.pos);
                t.putInt("b", blocks.computeIfAbsent(BuiltInRegistries.BLOCK.getKey(e.block).toString(), k -> blocks.size()));
                if (!e.state.isEmpty()) t.putInt("s", states.computeIfAbsent(e.state, k -> states.size()));
                t.putByte("k", (byte) e.kind.ordinal());
                t.putByte("w", (byte) e.weight);
                if (e.area) t.putBoolean("a", true);
                t.putLong("f", e.first);
                t.putLong("l", e.last);
                if (e.members != null) {
                    long[] ps = e.members.keySet().toLongArray();
                    int[] mb = new int[ps.length], ms = new int[ps.length];
                    for (int i = 0; i < ps.length; i++) {
                        mb[i] = blocks.computeIfAbsent(BuiltInRegistries.BLOCK.getKey(e.blockAt(ps[i])).toString(), k -> blocks.size());
                        String st = e.stateAt(ps[i]);
                        ms[i] = st.isEmpty() ? -1 : states.computeIfAbsent(st, k -> states.size());
                    }
                    t.put("m", new LongArrayTag(ps));
                    t.put("mb", new IntArrayTag(mb));
                    t.put("ms", new IntArrayTag(ms));
                }
                list.add(t);
            }
            tag.putInt("v", 2);
            tag.put("blocks", strings(blocks));
            tag.put("dims", strings(dims));
            tag.put("states", strings(states));
            tag.put("e", list);
            tag.putLong("pruned", pruned);
            return tag;
        }

        private static ListTag strings(Map<String, Integer> palette) {
            ListTag l = new ListTag();
            for (String s : palette.keySet()) l.add(StringTag.valueOf(s));
            return l;
        }

        /** Reads version 1 (0.18.x: every block alone) and 2; blocks of the patchy kinds from version 1 gather into areas. */
        static Store load(CompoundTag tag) {
            Store s = new Store();
            try {
                if (!tag.contains("e")) return s;
                List<String> blocks = list(tag, "blocks"), dims = list(tag, "dims"), states = list(tag, "states");
                Noticeable.Kind[] kinds = Noticeable.Kind.values();
                List<Entry> loose = new ArrayList<>();
                for (Tag x : tag.getList("e", Tag.TAG_COMPOUND)) {
                    CompoundTag t = (CompoundTag) x;
                    Block b = block(blocks, t.getInt("b"));
                    int k = t.getByte("k");
                    if (b == null || k < 0 || k >= kinds.length) continue; // a block from a mod no longer there
                    Entry e = new Entry(dims.get(t.getInt("d")), t.getLong("p"), b, t.contains("s") ? states.get(t.getInt("s")) : "", kinds[k],
                            t.getByte("w"), t.getBoolean("a"), t.getLong("f"), t.getLong("l"));
                    if (t.contains("m")) {
                        long[] ps = t.getLongArray("m");
                        int[] mb = t.getIntArray("mb"), ms = t.getIntArray("ms");
                        s.addEntry(e);
                        for (int i = 0; i < ps.length && i < mb.length && i < ms.length; i++) {
                            Block mbk = block(blocks, mb[i]);
                            if (mbk == null || s.get(e.dim, ps[i]) != null) continue;
                            s.join(e, ps[i], mbk, ms[i] < 0 ? "" : states.get(ms[i]));
                        }
                        if (e.members == null || e.members.isEmpty()) {
                            s.dropEntry(e);
                        } else if (!e.members.containsKey(e.pos)) {
                            e.pos = e.members.keySet().iterator().nextLong();
                        }
                    } else if (e.area) {
                        loose.add(e); // version 1: gathered below
                    } else {
                        s.put(e);
                    }
                }
                for (Entry e : loose) s.gather(e.dim, e.pos, e.block, e.state, e.kind, e.weight, e.first, e.last);
                s.pruned = tag.getLong("pruned");
            } catch (RuntimeException e) {
                MaidBrain.LOG.warn("Maid Brain: a maid's memory of blocks couldn't be read; forgotten", e);
                s.clear();
            }
            return s;
        }

        @Nullable
        private static Block block(List<String> blocks, int i) {
            if (i < 0 || i >= blocks.size()) return null;
            ResourceLocation id = ResourceLocation.tryParse(blocks.get(i));
            return id == null ? null : BuiltInRegistries.BLOCK.getOptional(id).orElse(null);
        }

        private static List<String> list(CompoundTag tag, String key) {
            List<String> out = new ArrayList<>();
            for (Tag t : tag.getList(key, Tag.TAG_STRING)) out.add(t.getAsString());
            return out;
        }

        /**
         * A block of a patchy kind into an area: the area of the same sort it touches (several touched: they become one),
         * or a new one. Returns the area.
         */
        Entry gather(String dim, long p, Block b, String st, Noticeable.Kind kind, int weight, long first, long last) {
            Entry old = get(dim, p);
            if (old != null) remove(dim, p);
            List<Entry> near = new ArrayList<>(2);
            int x = BlockPos.getX(p), y = BlockPos.getY(p), z = BlockPos.getZ(p);
            for (int dx = -AREA_GAP; dx <= AREA_GAP; dx++) {
                for (int dz = -AREA_GAP; dz <= AREA_GAP; dz++) {
                    for (int dy = -1; dy <= 1; dy++) {
                        Entry n = get(dim, BlockPos.asLong(x + dx, y + dy, z + dz));
                        if (n != null && n.members != null && n.kind == kind && (byKind(kind) || n.block == b) && !near.contains(n)) near.add(n);
                    }
                }
            }
            Entry area;
            if (near.isEmpty()) {
                area = new Entry(dim, p, b, st, kind, weight, true, first, last);
                addEntry(area);
            } else {
                near.sort(Comparator.comparingInt(Entry::count).reversed());
                area = near.getFirst();
                for (Entry other : near.subList(1, near.size())) { // they touch now: one area
                    for (long q : other.positions()) {
                        Block qb = other.blockAt(q);
                        String qs = other.stateAt(q);
                        unindex(dim, q);
                        join(area, q, qb, qs);
                    }
                    dropEntry(other);
                    area.first = Math.min(area.first, other.first);
                    area.last = Math.max(area.last, other.last);
                }
                area.first = Math.min(area.first, first);
                area.last = Math.max(area.last, last);
                area.weight = Math.max(area.weight, weight);
            }
            join(area, p, b, st);
            return area;
        }
    }

    public static Store of(EntityMaid maid) {
        return maid.getData(DATA.get());
    }

    public static String dim(net.minecraft.world.level.Level level) {
        return level.dimension().location().toString();
    }

    /** "open=true": the property that matters and its value, or "". */
    public static String stateOf(BlockState st, BlockKinds.Result r) {
        if (r.state() == null) return "";
        for (Property<?> p : st.getProperties()) if (p.getName().equals(r.state())) return p.getName() + "=" + valueName(st, p);
        return "";
    }

    private static <T extends Comparable<T>> String valueName(BlockState st, Property<T> p) {
        return p.getName(st.getValue(p));
    }

    @Nullable
    public static Entry get(EntityMaid maid, String dim, BlockPos pos) {
        return maid.hasData(DATA.get()) ? of(maid).get(dim, pos.asLong()) : null;
    }

    /**
     * She sees this block now: remembered as it is (a new entry or area block, or the old one brought up to date).
     * Returns what changed for her: "new", "changed" (another state or another block), or null (as she remembered it).
     */
    @Nullable
    public static String seen(EntityMaid maid, String dim, BlockPos pos, BlockState st, BlockKinds.Result r, long now) {
        Store s = of(maid);
        String state = stateOf(st, r);
        long p = pos.asLong();
        Entry e = s.get(dim, p);
        if (r.area()) {
            if (e != null && e.members != null && e.kind == r.kind() && (byKind(r.kind()) || e.block == st.getBlock())) {
                boolean changed = e.blockAt(p) != st.getBlock() || !e.stateAt(p).equals(state);
                if (changed) s.join(e, p, st.getBlock(), state); // same position: its block and state updated
                e.last = now;
                return changed ? "changed" : null;
            }
            s.gather(dim, p, st.getBlock(), state, r.kind(), r.weight(), now, now);
            if (s.size > cap()) prune(maid, now, true);
            return e == null ? "new" : "changed";
        }
        if (e == null || e.members != null) {
            if (e != null) s.remove(dim, p); // was a block of an area
            s.put(new Entry(dim, p, st.getBlock(), state, r.kind(), r.weight(), false, now, now));
            if (s.size > cap()) prune(maid, now, true);
            return e == null ? "new" : "changed";
        }
        boolean changed = e.block != st.getBlock() || !e.state.equals(state);
        if (e.block != st.getBlock()) e.first = now;
        e.block = st.getBlock();
        e.state = state;
        e.kind = r.kind();
        e.weight = r.weight();
        e.area = false;
        e.last = now;
        return changed ? "changed" : null;
    }

    /** She sees it's no longer there (or no longer anything that matters). True if she remembered it. */
    public static boolean gone(EntityMaid maid, String dim, BlockPos pos) {
        return maid.hasData(DATA.get()) && of(maid).remove(dim, pos.asLong()) != null;
    }

    public static int cap() {
        try {
            return MaidBrainConfig.BLOCK_MEMORY.get();
        } catch (IllegalStateException e) {
            return 1000;
        }
    }

    static int fadeTicks() {
        try {
            return MaidBrainConfig.FADE_TICKS.get();
        } catch (IllegalStateException e) {
            return 24000;
        }
    }

    /**
     * Forgetting: blocks of little weight away from her household's places that she hasn't seen for a while; then, past
     * the cap, the least important and oldest. {@code capOnly}: only the cap (on adding one past it).
     */
    public static int prune(EntityMaid maid, long now, boolean capOnly) {
        if (!maid.hasData(DATA.get())) return 0;
        Store s = of(maid);
        int before = s.size;
        Household home = household(maid);
        if (!capOnly) {
            s.pruned = now;
            long fade = fadeTicks();
            for (Entry e : s.all()) {
                if (e.weight <= LOW_WEIGHT && now - e.last > fade && !home.near(e.dim, e.pos)) s.forget(e);
            }
        }
        int cap = cap();
        if (s.size > cap) {
            List<Entry> all = s.all();
            all.sort(Comparator.comparingInt((Entry e) -> importance(e, home)).thenComparingLong(e -> e.last));
            for (int i = 0; i < all.size() && s.size > cap; i++) s.forget(all.get(i));
        }
        return before - s.size;
    }

    /** How much it matters to keep: its weight, more at a household place. */
    static int importance(Entry e, Household home) {
        return e.weight + (home.near(e.dim, e.pos) ? 5 : 0);
    }

    /** Her household's places: her master's named places and map waypoints, and her home area. */
    public record Household(List<String> dims, List<BlockPos> at, List<String> names) {
        public boolean near(String dim, long pos) {
            return nearest(dim, pos) >= 0;
        }

        /** The index of the nearest household place within {@link #PLACE_RADIUS}, or -1. */
        public int nearest(String dim, long pos) {
            BlockPos p = BlockPos.of(pos);
            int best = -1;
            double bd = (double) PLACE_RADIUS * PLACE_RADIUS;
            for (int i = 0; i < at.size(); i++) {
                if (!dims.get(i).equals(dim)) continue;
                double d = at.get(i).distSqr(p);
                if (d <= bd) {
                    bd = d;
                    best = i;
                }
            }
            return best;
        }
    }

    public static Household household(EntityMaid maid) {
        List<String> dims = new ArrayList<>();
        List<BlockPos> at = new ArrayList<>();
        List<String> names = new ArrayList<>();
        MinecraftServer server = maid.getServer();
        UUID owner = maid.getOwnerUUID();
        if (server != null && owner != null) {
            try {
                for (Places.Place p : Places.get(server).all(owner)) {
                    dims.add(p.dim());
                    at.add(p.pos());
                    names.add(p.name());
                }
                for (Places.Place p : MapWaypoints.places(server, owner)) {
                    dims.add(p.dim());
                    at.add(p.pos());
                    names.add(p.name());
                }
            } catch (RuntimeException ignored) { // places not readable: no household places this time
            }
        }
        if (maid.isHomeModeEnable()) {
            dims.add(dim(maid.level()));
            at.add(maid.getRestrictCenter());
            names.add("her home area");
        }
        return new Household(dims, at, names);
    }

    /** Forgets everything (tests). */
    public static void clear(EntityMaid maid) {
        if (maid.hasData(DATA.get())) of(maid).clear();
    }

    /** Puts an entry in as if she'd seen it at {@code time} (tests: the cap and forgetting); patchy kinds gather. */
    public static void put(EntityMaid maid, String dim, BlockPos pos, Block block, Noticeable.Kind kind, int weight, long time) {
        if (kind.area) of(maid).gather(dim, pos.asLong(), block, "", kind, weight, time, time);
        else of(maid).put(new Entry(dim, pos.asLong(), block, "", kind, weight, false, time, time));
    }

    /** Saved and read back (tests). */
    public static Store roundTrip(EntityMaid maid) {
        return Store.load(of(maid).save());
    }

    /** The same memory saved the way 0.18.x did (every block alone, version 1), and read back (tests: the upgrade). */
    public static Store fromVersion1(EntityMaid maid) {
        CompoundTag tag = of(maid).save();
        ListTag out = new ListTag();
        for (Tag x : tag.getList("e", Tag.TAG_COMPOUND)) {
            CompoundTag t = (CompoundTag) x;
            if (!t.contains("m")) {
                out.add(t);
                continue;
            }
            long[] ps = t.getLongArray("m");
            int[] mb = t.getIntArray("mb"), ms = t.getIntArray("ms");
            for (int i = 0; i < ps.length; i++) {
                CompoundTag c = t.copy();
                c.remove("m");
                c.remove("mb");
                c.remove("ms");
                c.putLong("p", ps[i]);
                c.putInt("b", mb[i]);
                if (ms[i] >= 0) c.putInt("s", ms[i]);
                else c.remove("s");
                out.add(c);
            }
        }
        tag.put("e", out);
        tag.putInt("v", 1);
        return Store.load(tag);
    }

    /** Entries of a store in one dimension (tests). */
    public static Set<Entry> entriesOf(Store s, String dim) {
        return s.entries.getOrDefault(dim, new ReferenceLinkedOpenHashSet<>());
    }
}
