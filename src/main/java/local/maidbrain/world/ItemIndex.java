package local.maidbrain.world;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import local.maidbrain.MaidBrain;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

/**
 * Every item there is, by name (0.17.7): built once from the game's item registry, so a name is found at once instead
 * of being compared with every item in the pack (152 ms for one name in the user's pack, spark, 2026-11-24).
 *
 * <p>Nothing is saved, so nothing can fall out of step with the game: the registry is fixed from start-up (mods register
 * their items before the game runs, data packs can't add any), so a changed mod list or an updated mod means a new
 * start and a new index; and the game makes a new {@link Language} whenever the language or the resource packs change,
 * which builds it again (the names may differ). In single player the server and the client share it (one language).
 *
 * <p>Its answers are those of {@link MaidItems#score}'s rules over every item (checked against them in the self-test):
 * 100 the id or the id's path, 95 the name, 90 either in the singular, 60 all the request's words in the name or the
 * path, by its description name as before; the name the game shows ({@code new ItemStack(item).getHoverName()}) where
 * that differs is found only when nothing else is (several of Create's contraptions show one name for three items).
 * The editor's list and its own lookup use the shown names.
 */
public final class ItemIndex {
    /** One item: its id, its shown name, that name in lower case, and its mod's namespace. */
    public record Entry(Item item, String id, String name, String lower, String namespace) {}

    private static volatile ItemIndex current;

    private final Object language;
    /** Every item but air, by shown name (ignoring case), then by id. */
    public final List<Entry> entries;
    private final Map<Item, Integer> indexOf = new HashMap<>();
    private final Map<String, List<Item>> byPath = new HashMap<>(), byName = new HashMap<>(), bySingular = new HashMap<>(), byShown = new HashMap<>();
    private final Map<String, BitSet> nameWords = new HashMap<>(), pathWords = new HashMap<>();
    private final Map<String, Item> byLower = new HashMap<>();
    private final Map<String, Integer> sharing = new HashMap<>();
    public final long buildNanos;

    private ItemIndex(Object language) {
        long t0 = System.nanoTime();
        this.language = language;
        List<Entry> list = new ArrayList<>();
        for (Item it : BuiltInRegistries.ITEM) {
            if (it == Items.AIR) continue;
            ResourceLocation rl = BuiltInRegistries.ITEM.getKey(it);
            String shown;
            try {
                shown = new ItemStack(it).getHoverName().getString();
            } catch (RuntimeException e) {
                shown = it.getDescription().getString();
            }
            list.add(new Entry(it, rl.toString(), shown, shown.toLowerCase(Locale.ROOT), rl.getNamespace()));
        }
        list.sort(Comparator.comparing(Entry::lower).thenComparing(Entry::id));
        this.entries = List.copyOf(list);
        for (int i = 0; i < entries.size(); i++) {
            Entry e = entries.get(i);
            Item it = e.item();
            indexOf.put(it, i);
            String path = BuiltInRegistries.ITEM.getKey(it).getPath();
            add(byPath, path, it);
            String ps = MaidItems.singular(path.replace('_', ' '));
            add(bySingular, ps, it);
            words(pathWords, ps, i);
            String desc;
            try {
                desc = it.getDescription().getString();
            } catch (RuntimeException ex) {
                desc = e.name();
            }
            String nn = MaidItems.norm(desc); // the description name, as errands and routines matched before
            if (!nn.isEmpty()) {
                add(byName, nn, it);
                String ns = MaidItems.singular(nn);
                add(bySingular, ns, it);
                words(nameWords, ns, i);
            }
            String sn = MaidItems.norm(e.name()); // the shown name, where it differs: found only when nothing else is
            if (!sn.isEmpty() && !sn.equals(nn)) add(byShown, sn, it);
            byLower.putIfAbsent(e.lower(), it);
            sharing.merge(e.lower(), 1, Integer::sum);
        }
        buildNanos = System.nanoTime() - t0;
    }

    private static void add(Map<String, List<Item>> map, String key, Item it) {
        List<Item> l = map.computeIfAbsent(key, k -> new ArrayList<>(1));
        if (!l.contains(it)) l.add(it);
    }

    private static void words(Map<String, BitSet> map, String s, int i) {
        for (String w : s.split(" ")) map.computeIfAbsent(w, k -> new BitSet()).set(i);
    }

    /** The index for the language in use, built at first need (and again after a language or resource change). */
    public static ItemIndex get() {
        Object lang = Language.getInstance();
        ItemIndex i = current;
        if (i != null && i.language == lang) return i;
        synchronized (ItemIndex.class) {
            i = current;
            if (i != null && i.language == lang) return i;
            i = new ItemIndex(lang);
            current = i;
            MaidBrain.LOG.info("Maid Brain: item names indexed ({} items, {} ms)", i.entries.size(), String.format(Locale.ROOT, "%.1f", i.buildNanos / 1e6));
            return i;
        }
    }

    /**
     * The one item a request names exactly (its id, its id's path, its name, or either in the singular), or null when
     * it names none or more than one at the best fit ({@link MaidItems#resolveAny}).
     */
    @Nullable
    public Item resolve(String query) {
        String q = MaidItems.norm(query);
        if (q.isEmpty()) return null;
        ResourceLocation rl = ResourceLocation.tryParse(q.contains(":") ? q : "minecraft:" + q.replace(' ', '_'));
        if (rl != null && q.contains(":") && BuiltInRegistries.ITEM.containsKey(rl)) return BuiltInRegistries.ITEM.get(rl);
        List<Item> top = byPath.get(q.replace(' ', '_')); // 100 (an id with ":" was found above)
        if (top == null) top = byName.get(q); // 95
        if (top == null) top = bySingular.get(MaidItems.singular(q)); // 90
        if (top == null) top = byShown.get(q); // a name only the game's display uses (the editor's list writes those)
        if (top == null) return null;
        return top.size() == 1 && top.getFirst() != Items.AIR ? top.getFirst() : null;
    }

    /**
     * 0.21.3: every item a request names exactly (its id, its id's path, its name, the name the game shows, or either in
     * the singular), several when they share the name; empty when it names none ("seeds", "iron", a typo). An exact name
     * means that item only: a loose match to another item ("Wheat" in "Wheat Seeds") is never taken for it
     * ({@link MaidItems#namesAnItem}).
     */
    public List<Item> exact(String query) {
        String q = MaidItems.norm(query);
        if (q.isEmpty()) return List.of();
        if (q.contains(":")) {
            ResourceLocation rl = ResourceLocation.tryParse(q);
            if (rl != null && BuiltInRegistries.ITEM.containsKey(rl) && BuiltInRegistries.ITEM.get(rl) != Items.AIR) return List.of(BuiltInRegistries.ITEM.get(rl));
        }
        java.util.LinkedHashSet<Item> out = new java.util.LinkedHashSet<>();
        for (List<Item> l : java.util.Arrays.asList(byPath.get(q.replace(' ', '_')), byName.get(q), bySingular.get(MaidItems.singular(q)), byShown.get(q)))
            if (l != null) out.addAll(l);
        out.remove(Items.AIR);
        return List.copyOf(out);
    }

    /** Whether any item fits a request, exactly or loosely (all its words in an item's name or id) ({@link MaidItems#exists}). */
    public boolean any(String query) {
        String q = MaidItems.norm(query);
        if (q.isEmpty()) return false;
        if (resolve(query) != null) return true;
        if (byPath.containsKey(q.replace(' ', '_')) || byName.containsKey(q) || byShown.containsKey(q)) return true;
        String qs = MaidItems.singular(q);
        if (bySingular.containsKey(qs)) return true;
        String[] ws = qs.split(" ");
        return allIn(nameWords, ws) || allIn(pathWords, ws);
    }

    private static boolean allIn(Map<String, BitSet> map, String[] ws) {
        BitSet acc = null;
        for (String w : ws) {
            BitSet b = map.get(w);
            if (b == null) return false;
            if (acc == null) acc = (BitSet) b.clone();
            else acc.and(b);
            if (acc.isEmpty()) return false;
        }
        return acc != null && !acc.isEmpty();
    }

    /**
     * The item a name in the editor means: an id (with or without "minecraft:"), the name the game shows (ignoring case),
     * or an id's path; null for none. The editor's own rule, as before 0.17.7.
     */
    @Nullable
    public Item find(String name) {
        if (name == null || name.isBlank()) return null;
        String key = name.trim().toLowerCase(Locale.ROOT);
        ResourceLocation id = ResourceLocation.tryParse(key.contains(":") ? key : "minecraft:" + key.replace(' ', '_'));
        if (id != null && BuiltInRegistries.ITEM.containsKey(id) && BuiltInRegistries.ITEM.get(id) != Items.AIR) return BuiltInRegistries.ITEM.get(id);
        Item byName = byLower.get(key);
        if (byName != null) return byName;
        List<Item> p = byPath.get(key.replace(' ', '_'));
        return p == null || p.isEmpty() ? null : p.getFirst();
    }

    /** This item's entry. */
    @Nullable
    public Entry entry(Item item) {
        Integer i = indexOf.get(item);
        return i == null ? null : entries.get(i);
    }

    /** Whether more than one item is shown under this entry's name (then the editor writes its id, not its name). */
    public boolean shared(Entry e) {
        return sharing.getOrDefault(e.lower(), 0) > 1;
    }

    /**
     * The editor's list: every item when nothing is typed (by name), else those whose name or id holds what's typed,
     * names starting with it first, then a word in the name starting with it, then the rest, shorter names first.
     */
    public List<Entry> search(String typed) {
        String q = typed == null ? "" : typed.trim().toLowerCase(Locale.ROOT);
        if (q.isEmpty()) return entries;
        List<Entry> out = new ArrayList<>();
        for (Entry e : entries) if (e.lower().contains(q) || e.id().contains(q)) out.add(e);
        out.sort(Comparator.comparingInt((Entry e) -> rank(e, q)).thenComparingInt(e -> e.lower().length()).thenComparing(Entry::lower));
        return out;
    }

    private static int rank(Entry e, String q) {
        if (e.lower().startsWith(q)) return 0;
        if (e.lower().contains(" " + q)) return 1;
        if (e.lower().contains(q)) return 2;
        return 3;
    }
}
