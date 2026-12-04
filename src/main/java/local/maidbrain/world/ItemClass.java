package local.maidbrain.world;

import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 0.26.2 (Planner's spec, routines-calls-and-classes-spec.md, section 1): an item class, written {@code #} and an item
 * tag's id ({@code #c:seeds}, {@code #minecraft:logs}) where an item's name goes. It counts as one kind: counts are of the
 * class as a whole, and when there is more than was asked she takes the kind there is most of first, then by item id.
 */
public final class ItemClass {
    private ItemClass() {}

    /** Whether this name is a class ({@code #} and a tag id). */
    public static boolean is(@Nullable String name) {
        return name != null && name.trim().startsWith("#");
    }

    /** The item tag a class names, or null when it isn't one (no {@code #}, or no valid id after it). */
    @Nullable
    public static TagKey<Item> tag(@Nullable String name) {
        if (!is(name)) return null;
        ResourceLocation id = ResourceLocation.tryParse(name.trim().substring(1).trim().toLowerCase(java.util.Locale.ROOT));
        return id == null ? null : TagKey.create(Registries.ITEM, id);
    }

    /** How many items the class holds now, or -1 when there is no such item tag. */
    public static int size(@Nullable String name) {
        TagKey<Item> t = tag(name);
        if (t == null) return -1;
        return BuiltInRegistries.ITEM.getTag(t).map(HolderSet::size).orElse(-1);
    }

    /** Whether the stack is of the class. */
    public static boolean holds(String name, ItemStack st) {
        TagKey<Item> t = tag(name);
        return t != null && !st.isEmpty() && st.is(t);
    }

    /** Whether the item of this id is of the class. */
    public static boolean holds(String name, String itemId) {
        TagKey<Item> t = tag(name);
        ResourceLocation id = ResourceLocation.tryParse(itemId);
        if (t == null || id == null) return false;
        return BuiltInRegistries.ITEM.getOptional(id).map(i -> i.builtInRegistryHolder().is(t)).orElse(false);
    }

    /** Every item tag there is, as classes ({@code #c:seeds}), sorted. */
    public static List<String> names() {
        return BuiltInRegistries.ITEM.getTagNames().map(t -> "#" + t.location()).sorted().toList();
    }

    /** Which kinds, and how many of each, make up {@code want} (0: all) of these: the most first, then by id. */
    public static Map<String, Integer> pick(Map<String, Integer> have, int want) {
        List<Map.Entry<String, Integer>> order = new ArrayList<>(have.entrySet());
        order.sort(Comparator.<Map.Entry<String, Integer>>comparingInt(Map.Entry::getValue).reversed().thenComparing(Map.Entry::getKey));
        Map<String, Integer> out = new LinkedHashMap<>();
        int left = want <= 0 ? Integer.MAX_VALUE : want;
        for (Map.Entry<String, Integer> en : order) {
            if (left <= 0) break;
            int n = Math.min(left, en.getValue());
            if (n <= 0) continue;
            out.put(en.getKey(), n);
            left -= n;
        }
        return out;
    }

    /** The order kinds are taken in: the most first, then by id. */
    public static List<String> order(Map<String, Integer> have) {
        return new ArrayList<>(pick(have, 0).keySet());
    }
}
