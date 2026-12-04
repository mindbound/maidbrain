package local.maidbrain.world;

import com.github.tartaricacid.touhoulittlemaid.api.event.MaidPickupEvent;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * What a maid carries, and handing it over. "Her things" are TLM's own view of what she can use: her bag (as far as
 * her backpack opens it), what other mods add to it (Maid Sophisticated's backpacks, server side) and her hands. What
 * she wears (armour, baubles) she lists but doesn't give away.
 */
public final class MaidItems {
    /** Tag on an item she handed over but couldn't put in her master's inventory: maids leave it lying. */
    static final String HANDED = "maidbrain:handed_to";

    private MaidItems() {}

    /** One stack she carries and where. */
    public record Held(int slot, ItemStack stack, String where) {}

    /** One kind of item she carries: the item, its name as shown, how many, and where. */
    public record Kind(Item item, String name, int count, List<String> where) {
        public String id() {
            return BuiltInRegistries.ITEM.getKey(item).toString();
        }
    }

    /** What she handed over; {@code dropped} of it lay at her master's feet (their inventory was full). */
    public record Given(int count, String name, int dropped) {
        public String describe() {
            return count + " " + name;
        }
    }

    /** Everything she can hand over, slot by slot (slots of {@link EntityMaid#getAvailableInv(boolean) getAvailableInv(false)}). */
    public static List<Held> held(EntityMaid maid) {
        IItemHandler inv = maid.getAvailableInv(false);
        ItemStack main = maid.getMainHandItem(), off = maid.getOffhandItem();
        Set<ItemStack> bag = Collections.newSetFromMap(new IdentityHashMap<>());
        for (int i = 0; i < maid.getMaidInv().getSlots(); i++) bag.add(maid.getMaidInv().getStackInSlot(i));
        List<Held> out = new ArrayList<>();
        for (int i = 0; i < inv.getSlots(); i++) {
            ItemStack s = inv.getStackInSlot(i);
            if (s.isEmpty()) continue;
            String where = s == main ? "main hand" : s == off ? "off hand" : bag.contains(s) ? "bag" : "backpack";
            out.add(new Held(i, s, where));
        }
        return out;
    }

    /** Her things grouped by kind (item and shown name), bag and backpacks first. */
    public static List<Kind> kinds(EntityMaid maid) {
        Map<String, Kind> m = new LinkedHashMap<>();
        List<Held> all = new ArrayList<>(held(maid));
        all.sort((a, b) -> Boolean.compare(a.where().endsWith("hand"), b.where().endsWith("hand")));
        for (Held h : all) {
            String name = h.stack().getHoverName().getString();
            String key = BuiltInRegistries.ITEM.getKey(h.stack().getItem()) + "|" + name;
            Kind k = m.get(key);
            List<String> where = k == null ? new ArrayList<>() : new ArrayList<>(k.where());
            if (!where.contains(h.where())) where.add(h.where());
            m.put(key, new Kind(h.stack().getItem(), name, (k == null ? 0 : k.count()) + h.stack().getCount(), where));
        }
        return List.copyOf(m.values());
    }

    /** What she wears: armour and baubles. */
    public static List<String> worn(EntityMaid maid) {
        List<String> out = new ArrayList<>();
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack s = maid.getItemBySlot(slot);
            if (!s.isEmpty()) out.add(s.getHoverName().getString());
        }
        IItemHandler baubles = maid.getMaidBauble();
        for (int i = 0; i < baubles.getSlots(); i++) {
            ItemStack s = baubles.getStackInSlot(i);
            if (!s.isEmpty()) out.add(s.getHoverName().getString());
        }
        return out;
    }

    /** The whole list, for her inventory tool. */
    public static String list(EntityMaid maid) {
        List<Kind> kinds = kinds(maid);
        StringBuilder sb = new StringBuilder();
        if (kinds.isEmpty()) sb.append("You carry nothing.");
        else {
            sb.append("You carry (").append(kinds.size()).append(kinds.size() == 1 ? " kind" : " kinds").append("):");
            for (Kind k : kinds) {
                sb.append("\n- ").append(k.count()).append(" ").append(k.name()).append(" [").append(k.id()).append("], ").append(String.join(" and ", k.where()));
            }
        }
        List<String> worn = worn(maid);
        if (!worn.isEmpty()) sb.append("\nYou wear (not to give away): ").append(String.join(", ", worn)).append('.');
        int free = 0;
        IItemHandler inv = maid.getAvailableBackpackInv();
        for (int i = 0; i < inv.getSlots(); i++) if (inv.getStackInSlot(i).isEmpty()) free++;
        sb.append("\nFree slots in your bag: ").append(free).append('.');
        return sb.toString();
    }

    /** What a request ("bread", "iron ingots", "minecraft:torch") means among her things: one kind, or why not. */
    public sealed interface Match permits Found, NotFound {}

    public record Found(Kind kind) implements Match {}

    /** Why not, in full (for a single request) and briefly (one of several: "you carry no diamond"). */
    public record NotFound(String why, String brief) implements Match {}

    public static Match find(EntityMaid maid, String query) {
        String q = norm(query);
        List<Kind> kinds = kinds(maid);
        if (q.isEmpty()) return new NotFound("Say which item.", "an item without a name");
        if (kinds.isEmpty()) return new NotFound("You carry nothing.", "you carry no " + q);
        int best = 0;
        List<Kind> top = new ArrayList<>();
        for (Kind k : kinds) {
            int s = score(k, q);
            if (s > best) {
                best = s;
                top.clear();
            }
            if (s == best && s > 0) top.add(k);
        }
        if (!top.isEmpty() && best < 90 && namesAnItem(query)) { // 0.21.3: an item's exact name: only that item, not a loose match
            return new NotFound("You carry no " + q + " (" + Errands.and(top.stream().map(Kind::name).distinct().toList()) + " is another item). You carry: "
                    + String.join(", ", kinds.stream().map(k -> k.count() + " " + k.name()).toList()) + ".", "you carry no " + q);
        }
        if (top.isEmpty()) {
            return new NotFound("You carry no " + q + ". You carry: " + String.join(", ", kinds.stream().map(k -> k.count() + " " + k.name()).toList()) + ".",
                    "you carry no " + q);
        }
        if (top.size() > 1 && top.stream().map(Kind::item).distinct().count() > 1) {
            return new NotFound("Which one? You carry " + String.join(", ", top.stream().map(k -> k.count() + " " + k.name() + " [" + k.id() + "]").toList())
                    + ". Ask again with the exact name or id.",
                    "\"" + query.trim() + "\" could be " + Errands.and(top.stream().map(k -> k.name() + " [" + k.id() + "]").toList()) + " (ask which)");
        }
        if (top.size() > 1) { // the same item under different names: all of it
            Kind f = top.getFirst();
            int count = top.stream().mapToInt(Kind::count).sum();
            return new Found(new Kind(f.item(), f.name(), count, f.where()));
        }
        return new Found(top.getFirst());
    }

    /**
     * 0.21.3: whether a request is exactly some item's name or id ({@link ItemIndex#exact}). Then only that item fits it:
     * with none of it, "Wheat" is none, not her Wheat Seeds (a loose match: all its words in another item's name). Loose
     * matching stays for requests that name no item ("seeds", "iron").
     */
    public static boolean namesAnItem(String query) {
        try {
            return !ItemIndex.get().exact(query).isEmpty();
        } catch (RuntimeException e) {
            return false;
        }
    }

    private static int score(Kind k, String q) {
        return score(k.item(), k.name(), q);
    }

    /**
     * How well an item, shown under this name, fits a request ({@code q} normalized): 100 its id, 95 its name, 90 the
     * same in the singular, 60 all the request's words in its name, 40 the request inside its name, 0 not at all.
     */
    public static int score(Item item, String shown, String q) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        String name = norm(shown), path = id.getPath().replace('_', ' ');
        String qs = singular(q), ns = singular(name), ps = singular(path);
        if (q.equals(id.toString()) || q.replace(' ', '_').equals(id.getPath())) return 100;
        if (q.equals(name)) return 95;
        if (qs.equals(ns) || qs.equals(ps)) return 90;
        if (words(ns).containsAll(words(qs)) || words(ps).containsAll(words(qs))) return 60;
        if (ns.contains(qs) || ps.contains(qs)) return 40;
        return 0;
    }

    /**
     * A request matched against every item there is: the one item it names exactly (its id, or a name that fits one
     * item only, also in the singular), or null when it's loose ("iron") or names nothing. 0.17.7: through
     * {@link ItemIndex} (the same rules, found at once instead of scoring every item).
     */
    @org.jetbrains.annotations.Nullable
    public static Item resolveAny(String query) {
        return ItemIndex.get().resolve(query);
    }

    /**
     * 0.17.0, for routines: whether any item fits this name: exactly (its id or name, also in the singular), or loosely
     * (all its words in an item's name), as errands match items at a place. 0.17.7: through {@link ItemIndex}.
     */
    public static boolean exists(String query) {
        return ItemIndex.get().any(query);
    }

    private static List<String> words(String s) {
        return List.of(s.split(" "));
    }

    // 0.17.7: compiled once (String.replaceAll compiled each pattern on every call; the item index normalizes every name)
    private static final java.util.regex.Pattern NOT_WORD = java.util.regex.Pattern.compile("[^\\p{L}\\p{N}:_ ]+"),
            SPACES = java.util.regex.Pattern.compile("\\s+"), LEAD = java.util.regex.Pattern.compile("^(a|an|the|some|my|your|all|of) "),
            LEAD2 = java.util.regex.Pattern.compile("^(of|the) ");

    public static String norm(String s) {
        String n = s == null ? "" : SPACES.matcher(NOT_WORD.matcher(s.toLowerCase(Locale.ROOT)).replaceAll(" ")).replaceAll(" ").trim();
        return LEAD2.matcher(LEAD.matcher(n).replaceAll("")).replaceAll("").trim();
    }

    /** A crude singular, word by word: "ingots" → "ingot", "torches" → "torch", "berries" → "berry". */
    static String singular(String s) {
        List<String> out = new ArrayList<>();
        for (String w : s.split(" ")) {
            if (w.length() > 4 && w.endsWith("ies")) w = w.substring(0, w.length() - 3) + "y";
            else if (w.length() > 4 && (w.endsWith("ches") || w.endsWith("shes") || w.endsWith("xes") || w.endsWith("sses"))) w = w.substring(0, w.length() - 2);
            else if (w.length() > 3 && w.endsWith("s") && !w.endsWith("ss")) w = w.substring(0, w.length() - 1);
            out.add(w);
        }
        return String.join(" ", out);
    }

    /** 0.26.2: how many of an item class she carries, all its kinds (as in_bag counts: bag, backpacks and hands). */
    public static int countClass(EntityMaid maid, String cls) {
        int n = 0;
        for (Held h : held(maid)) if (ItemClass.holds(cls, h.stack())) n += h.stack().getCount();
        return n;
    }

    /** 0.26.2: the kinds of an item class she carries (bag, backpacks and hands), by id, with their names. */
    public static Map<String, Integer> classKinds(EntityMaid maid, String cls, @org.jetbrains.annotations.Nullable Map<String, String> names) {
        Map<String, Integer> out = new java.util.LinkedHashMap<>();
        for (Held h : held(maid)) {
            if (!ItemClass.holds(cls, h.stack())) continue;
            out.merge(id(h.stack()), h.stack().getCount(), Integer::sum);
            if (names != null) names.putIfAbsent(id(h.stack()), h.stack().getHoverName().getString());
        }
        return out;
    }

    /** How many she carries of what's shown under this name (as the in_bag sensor counts: bag, backpacks and hands). 0.17.6. */
    public static int countByName(EntityMaid maid, String name) {
        int n = 0;
        for (Held h : held(maid)) if (h.stack().getHoverName().getString().equals(name)) n += h.stack().getCount();
        return n;
    }

    /** How many of this item (by id, and by shown name when given) she carries. */
    public static int count(EntityMaid maid, String itemId, String name) {
        int n = 0, byId = 0;
        for (Held h : held(maid)) {
            if (!id(h.stack()).equals(itemId)) continue;
            byId += h.stack().getCount();
            if (name == null || h.stack().getHoverName().getString().equals(name)) n += h.stack().getCount();
        }
        return n > 0 ? n : byId;
    }

    /**
     * Hands up to {@code count} (all, if 0 or less) of the item (by id; stacks with the shown name first) to the player:
     * into their inventory, the rest dropped at their feet (maids leave that lying). Bag and backpacks first, hands last.
     */
    public static Given giveTo(EntityMaid maid, Player player, String itemId, String name, int count) {
        List<Held> from = new ArrayList<>();
        for (Held h : held(maid)) if (id(h.stack()).equals(itemId)) from.add(h);
        from.sort((a, b) -> {
            int c = Boolean.compare(!a.stack().getHoverName().getString().equals(name), !b.stack().getHoverName().getString().equals(name));
            return c != 0 ? c : Boolean.compare(a.where().endsWith("hand"), b.where().endsWith("hand"));
        });
        boolean byName = from.stream().anyMatch(h -> h.stack().getHoverName().getString().equals(name));
        int want = count <= 0 ? Integer.MAX_VALUE : count, given = 0, dropped = 0;
        String shown = name;
        IItemHandler inv = maid.getAvailableInv(false);
        for (Held h : from) {
            if (given >= want) break;
            if (byName && !h.stack().getHoverName().getString().equals(name)) continue;
            ItemStack taken = inv.extractItem(h.slot(), Math.min(want - given, h.stack().getCount()), false);
            if (taken.isEmpty()) continue;
            given += taken.getCount();
            shown = taken.getHoverName().getString();
            dropped += hand(player, taken);
        }
        if (given > 0) {
            maid.swing(InteractionHand.MAIN_HAND);
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.2F,
                    ((player.getRandom().nextFloat() - player.getRandom().nextFloat()) * 0.7F + 1.0F) * 2.0F);
        }
        return new Given(given, shown, dropped);
    }

    /** Into the player's inventory; what doesn't fit is dropped at their feet. How many were dropped. */
    private static int hand(Player player, ItemStack stack) {
        player.getInventory().add(stack);
        if (stack.isEmpty()) return 0;
        int dropped = stack.getCount();
        ItemEntity drop = new ItemEntity(player.level(), player.getX(), player.getY() + 0.2, player.getZ(), stack.copy());
        drop.setDeltaMovement(0, 0.1, 0);
        drop.setPickUpDelay(10);
        drop.getPersistentData().putUUID(HANDED, player.getUUID());
        if (player.level() instanceof ServerLevel level) level.addFreshEntity(drop);
        stack.setCount(0);
        return dropped;
    }

    /** Maids don't pick up what one of them handed over and had to drop. */
    static void onMaidPickup(MaidPickupEvent.ItemResultPre event) {
        if (event.getEntityItem().getPersistentData().hasUUID(HANDED)) {
            event.setCanPickup(false);
            event.setCanceled(true);
        }
    }

    static String id(ItemStack s) {
        return BuiltInRegistries.ITEM.getKey(s.getItem()).toString();
    }
}
