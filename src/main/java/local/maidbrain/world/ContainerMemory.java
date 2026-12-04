package local.maidbrain.world;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import local.maidbrain.MaidBrain;
import local.maidbrain.journal.Journal;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * What a maid saw inside containers, and when: only what she saw when she opened them herself, so it can be out of date
 * (the start of step 8's block memory). Saved with her; at most {@link #MAX} containers, the oldest forgotten first.
 */
public final class ContainerMemory {
    public static final int MAX = 64, MAX_KINDS = 64;

    public static final Supplier<AttachmentType<CompoundTag>> DATA = Errands.ATTACHMENTS.register("containers",
            () -> AttachmentType.builder(() -> new CompoundTag()).serialize(CompoundTag.CODEC, t -> !t.isEmpty()).build());

    /** One kind of item seen: id, shown name, how many. */
    public record Kind(String id, String name, int count) {}

    /** One container as she last saw it: where, when (game time; day and clock for words), its slots, what was in it. */
    public record Seen(String dim, BlockPos pos, long time, long day, String clock, int slots, int free, List<Kind> kinds) {}

    private ContainerMemory() {}

    static void init() {} // loads the class, so the attachment is registered with the others

    /** Remembers what's in it now (she has just opened it). */
    public static void record(EntityMaid maid, String dim, BlockPos pos, IItemHandler h) {
        Map<String, Kind> kinds = new LinkedHashMap<>();
        for (int i = 0; i < h.getSlots(); i++) {
            ItemStack s = h.getStackInSlot(i);
            if (s.isEmpty()) continue;
            String id = MaidItems.id(s), name = s.getHoverName().getString(), key = id + "|" + name;
            Kind k = kinds.get(key);
            if (k == null && kinds.size() >= MAX_KINDS) continue;
            kinds.put(key, new Kind(id, name, (k == null ? 0 : k.count()) + s.getCount()));
        }
        List<Seen> all = new ArrayList<>(all(maid));
        all.removeIf(x -> x.dim().equals(dim) && x.pos().equals(pos));
        var server = maid.getServer();
        long now = maid.level().getGameTime();
        all.add(new Seen(dim, pos.immutable(), now, server == null ? 0 : Journal.today(server), Journal.clock(maid.level().getDayTime()), h.getSlots(),
                Containers.free(h), List.copyOf(kinds.values())));
        all.sort(Comparator.comparingLong(Seen::time));
        while (all.size() > MAX) all.removeFirst();
        save(maid, all);
    }

    public static List<Seen> all(EntityMaid maid) {
        if (!maid.hasData(DATA.get())) return List.of();
        List<Seen> out = new ArrayList<>();
        try {
            for (Tag x : maid.getData(DATA.get()).getList("seen", Tag.TAG_COMPOUND)) {
                CompoundTag t = (CompoundTag) x;
                int[] p = t.getIntArray("pos");
                List<Kind> kinds = new ArrayList<>();
                for (Tag k : t.getList("items", Tag.TAG_COMPOUND)) {
                    CompoundTag kt = (CompoundTag) k;
                    kinds.add(new Kind(kt.getString("id"), kt.getString("name"), kt.getInt("n")));
                }
                out.add(new Seen(t.getString("dim"), new BlockPos(p[0], p[1], p[2]), t.getLong("t"), t.getLong("day"), t.getString("clock"),
                        t.getInt("slots"), t.getInt("free"), kinds));
            }
        } catch (RuntimeException e) {
            MaidBrain.LOG.warn("Maid Brain: {}'s memory of containers couldn't be read; forgotten", maid.getName().getString());
            maid.removeData(DATA.get());
            return List.of();
        }
        return out;
    }

    private static void save(EntityMaid maid, List<Seen> all) {
        ListTag list = new ListTag();
        for (Seen s : all) {
            CompoundTag t = new CompoundTag();
            t.putString("dim", s.dim());
            t.putIntArray("pos", new int[]{s.pos().getX(), s.pos().getY(), s.pos().getZ()});
            t.putLong("t", s.time());
            t.putLong("day", s.day());
            t.putString("clock", s.clock());
            t.putInt("slots", s.slots());
            t.putInt("free", s.free());
            ListTag items = new ListTag();
            for (Kind k : s.kinds()) {
                CompoundTag kt = new CompoundTag();
                kt.putString("id", k.id());
                kt.putString("name", k.name());
                kt.putInt("n", k.count());
                items.add(kt);
            }
            t.put("items", items);
            list.add(t);
        }
        CompoundTag root = new CompoundTag();
        root.put("seen", list);
        maid.setData(DATA.get(), root);
    }

    /** The containers she remembers at a place (within its box). */
    public static List<Seen> at(EntityMaid maid, Places.Place place) {
        int r = local.maidbrain.MaidBrainConfig.CONTAINER_RADIUS.get(), h = local.maidbrain.MaidBrainConfig.CONTAINER_HEIGHT.get();
        BlockPos c = place.pos();
        return all(maid).stream().filter(s -> s.dim().equals(place.dim()) && Math.abs(s.pos().getX() - c.getX()) <= r
                && Math.abs(s.pos().getZ() - c.getZ()) <= r && Math.abs(s.pos().getY() - c.getY()) <= h).toList();
    }

    /** Whether, when she last looked, this container held the item. */
    public static boolean held(EntityMaid maid, String dim, BlockPos pos, String id) {
        for (Seen s : all(maid)) {
            if (s.dim().equals(dim) && s.pos().equals(pos)) return s.kinds().stream().anyMatch(k -> k.id().equals(id));
        }
        return false;
    }

    /** 0.26.2: whether, when she last looked, this container held any kind of an item class. */
    public static boolean heldClass(EntityMaid maid, String dim, BlockPos pos, String cls) {
        for (Seen s : all(maid)) {
            if (s.dim().equals(dim) && s.pos().equals(pos)) return s.kinds().stream().anyMatch(k -> ItemClass.holds(cls, k.id()));
        }
        return false;
    }

    /** All kinds at a place, summed over its containers she remembers (most first). */
    public static List<Kind> totals(List<Seen> seen) {
        Map<String, Kind> sum = new LinkedHashMap<>();
        for (Seen s : seen) {
            for (Kind k : s.kinds()) {
                String key = k.id() + "|" + k.name();
                Kind old = sum.get(key);
                sum.put(key, new Kind(k.id(), k.name(), (old == null ? 0 : old.count()) + k.count()));
            }
        }
        List<Kind> out = new ArrayList<>(sum.values());
        out.sort(Comparator.comparingInt(Kind::count).reversed());
        return out;
    }

    /** "day 3, 09:12 (2 hours ago)": when she last looked at the oldest of these. */
    public static String when(EntityMaid maid, List<Seen> seen) {
        Seen oldest = seen.stream().min(Comparator.comparingLong(Seen::time)).orElseThrow();
        long ago = Math.max(0, maid.level().getGameTime() - oldest.time()) / 1000;
        String a = ago == 0 ? "less than an hour ago" : ago < 48 ? ago + (ago == 1 ? " hour ago" : " hours ago") : (ago / 24) + " days ago";
        return "day " + oldest.day() + ", " + oldest.clock() + " (" + a + ")";
    }

    /** "34 Iron Ingot, 12 Bread and 3 more kinds". */
    public static String list(List<Kind> kinds, int max) {
        if (kinds.isEmpty()) return "nothing";
        List<String> parts = new ArrayList<>();
        for (Kind k : kinds.subList(0, Math.min(max, kinds.size()))) parts.add(k.count() + " " + k.name());
        if (kinds.size() > max) parts.add((kinds.size() - max) + " more kinds");
        return Errands.and(parts);
    }
}
