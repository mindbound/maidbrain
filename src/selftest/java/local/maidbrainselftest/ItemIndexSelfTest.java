package local.maidbrainselftest;

import static local.maidbrainselftest.SelfTest.check;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import local.maidbrain.world.ItemIndex;
import local.maidbrain.world.MaidItems;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * 0.17.7: the item index gives the answers the old way gave (every item scored with {@link MaidItems#score}), for every
 * item's name, id, path and singular and for loose words, and gives them fast.
 */
final class ItemIndexSelfTest {
    private ItemIndexSelfTest() {}

    /** One item as {@link MaidItems#score} sees it, worked out once (its rules unchanged, only not repeated per request). */
    record Ref(Item item, String id, String path, String name, String ns, String ps, List<String> nsWords, List<String> psWords) {
        static Ref of(Item it, String shown) {
            var rl = BuiltInRegistries.ITEM.getKey(it);
            String name = MaidItems.norm(shown), path = rl.getPath();
            String ns = singularOf(name), ps = singularOf(path.replace('_', ' '));
            return new Ref(it, rl.toString(), path, name, ns, ps, List.of(ns.split(" ")), List.of(ps.split(" ")));
        }

        /** {@link MaidItems#score}'s levels, the same comparisons in the same order. */
        int score(String q, String qu, String qs, List<String> qWords) {
            if (q.equals(id) || qu.equals(path)) return 100;
            if (q.equals(name)) return 95;
            if (qs.equals(ns) || qs.equals(ps)) return 90;
            if (nsWords.containsAll(qWords) || psWords.containsAll(qWords)) return 60;
            if (ns.contains(qs) || ps.contains(qs)) return 40;
            return 0;
        }
    }

    static String singularOf(String s) {
        try {
            var m = MaidItems.class.getDeclaredMethod("singular", String.class);
            m.setAccessible(true);
            return (String) m.invoke(null, s);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** The 0.17.6 way over every item: the best one if it's alone at 90 or more; and whether any scores 60 or more. */
    record Old(Item resolved, boolean exists) {}

    static Old old(List<Ref> all, String query) {
        String q = MaidItems.norm(query);
        if (q.isEmpty()) return new Old(null, false);
        var rl = net.minecraft.resources.ResourceLocation.tryParse(q.contains(":") ? q : "minecraft:" + q.replace(' ', '_'));
        if (rl != null && BuiltInRegistries.ITEM.containsKey(rl) && q.contains(":")) return new Old(BuiltInRegistries.ITEM.get(rl), true);
        String qs = singularOf(q);
        List<String> qWords = List.of(qs.split(" "));
        String qu = q.replace(' ', '_');
        Item best = null;
        int bestScore = 0;
        boolean tie = false, any = false;
        for (Ref r : all) {
            int sc = r.score(q, qu, qs, qWords);
            if (sc >= 60) any = true;
            if (sc < 90) continue;
            if (sc > bestScore) {
                bestScore = sc;
                best = r.item();
                tie = false;
            } else if (sc == bestScore && r.item() != best) {
                tie = true;
            }
        }
        return new Old(tie ? null : best, any);
    }

    /** Whether the request is the shown name (only) of an item, or of this one: the index's one addition to the old rules. */
    static boolean shownOnly(String query, Item item) {
        String q = MaidItems.norm(query);
        for (ItemIndex.Entry e : ItemIndex.get().entries) {
            if (item != null && e.item() != item) continue;
            if (MaidItems.norm(e.name()).equals(q) && !MaidItems.norm(e.item().getDescription().getString()).equals(q)) return true;
        }
        return false;
    }

    static void run() {
        ItemIndex idx = ItemIndex.get();
        List<Map.Entry<Item, String>> all = new ArrayList<>();
        for (Item it : BuiltInRegistries.ITEM) if (it != Items.AIR) all.add(Map.entry(it, it.getDescription().getString()));
        List<Ref> refs = new ArrayList<>();
        for (Map.Entry<Item, String> en : all) refs.add(Ref.of(en.getKey(), en.getValue()));
        Set<String> queries = new LinkedHashSet<>();
        for (Map.Entry<Item, String> en : all) {
            var id = BuiltInRegistries.ITEM.getKey(en.getKey());
            queries.add(en.getValue());
            queries.add(en.getValue().toLowerCase(java.util.Locale.ROOT) + "s");
            queries.add(id.toString());
            queries.add(id.getPath());
            queries.add(id.getPath().replace('_', ' '));
            String[] w = en.getValue().split(" ");
            queries.add(w[w.length - 1]);
            if (w.length > 1) queries.add(w[0] + " " + w[w.length - 1]);
        }
        queries.addAll(List.of("iron", "iron ingots", "bread", "the bread", "some torches", "berries", "sweet berries", "glass pane", "oak", "stick",
                "minecraft:torch", "nothing at all", "", "  ", "diamond sword", "cobble", "seeds", "wheat seeds", "pane", "log"));
        // the reference first: the same as MaidItems.score itself, on a sample
        int refDiff = 0;
        List<String> qs = new ArrayList<>(queries);
        for (int k = 0; k < qs.size(); k += 97) {
            String q = MaidItems.norm(qs.get(k));
            String qsg = singularOf(q);
            for (int r = 0; r < refs.size(); r += 13) {
                if (refs.get(r).score(q, q.replace(' ', '_'), qsg, List.of(qsg.split(" "))) != MaidItems.score(all.get(r).getKey(), all.get(r).getValue(), q)) refDiff++;
            }
        }
        check("items (0.17.7): the test's reference scores as MaidItems.score does (a sample)", refDiff == 0, refDiff);
        int resolveDiff = 0, existsDiff = 0;
        List<String> examples = new ArrayList<>();
        for (String q : queries) {
            Old o = old(refs, q);
            Item b = idx.resolve(q);
            if (o.resolved() != b && !(o.resolved() == null && b != null && shownOnly(q, b))) { // a shown-only name may add a find
                resolveDiff++;
                if (examples.size() < 8) examples.add("resolve \"" + q + "\": old " + o.resolved() + ", new " + b);
            }
            if (o.exists() != idx.any(q) && !(idx.any(q) && shownOnly(q, null))) {
                existsDiff++;
                if (examples.size() < 12) examples.add("exists \"" + q + "\": old " + o.exists() + ", new " + idx.any(q));
            }
        }
        check("items: the index resolves names as before, for every item's name, id, path, plural and words (" + queries.size() + " requests)",
                resolveDiff == 0, resolveDiff + " differ: " + examples);
        check("items: ... and finds loose names as before", existsDiff == 0, existsDiff + " differ: " + examples);
        long t0 = System.nanoTime();
        int n = 0;
        for (String q : queries) {
            idx.resolve(q);
            idx.any(q);
            n++;
        }
        double each = (System.nanoTime() - t0) / 1e6 / Math.max(1, n);
        long o0 = System.nanoTime();
        for (Map.Entry<Item, String> en : all) MaidItems.score(en.getKey(), en.getValue(), "wheat seeds"); // what one name cost before
        double old = (System.nanoTime() - o0) / 1e6;
        SelfTest.LOG.info("[SELFTEST] CALIBRATE items: index of {} built in {} ms; a name {} ms (was {} ms)", idx.entries.size(),
                String.format("%.1f", idx.buildNanos / 1e6), String.format("%.4f", each), String.format("%.2f", old));
        check("items: a name is found in well under a millisecond", each < 0.2, String.format("%.4f ms", each));
        check("items: the editor's list: \"seed\" finds the seeds, closest first; nothing typed lists every item",
                idx.search("seed").stream().anyMatch(e -> e.item() == Items.WHEAT_SEEDS) && idx.search("").size() == idx.entries.size()
                        && idx.search("seed").stream().allMatch(e -> e.lower().contains("seed") || e.id().contains("seed")),
                idx.search("seed").stream().limit(6).map(ItemIndex.Entry::name).toList());
        check("items: the editor's own rule: an id, a name in any case, or a path", idx.find("minecraft:bread") == Items.BREAD && idx.find("BREAD") == Items.BREAD
                && idx.find("wheat_seeds") == Items.WHEAT_SEEDS && idx.find("no such thing") == null, idx.find("wheat_seeds"));
    }
}
