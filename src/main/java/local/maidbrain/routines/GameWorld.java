package local.maidbrain.routines;

import com.google.gson.JsonObject;

import com.github.tartaricacid.touhoulittlemaid.api.event.MaidTaskEnableEvent;
import com.github.tartaricacid.touhoulittlemaid.api.task.IMaidTask;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.entity.task.TaskManager;
import com.mojang.datafixers.util.Pair;
import local.maidbrain.routine.Checker;
import local.maidbrain.routine.Interp;
import local.maidbrain.routine.Spec;
import local.maidbrain.world.ContainerMemory;
import local.maidbrain.world.Errands;
import local.maidbrain.world.MaidItems;
import local.maidbrain.world.Places;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * What a routine's checks and sensors know about a maid's world (0.17.0): the household's places, the items there are,
 * her tasks and whether she can do them now, the containers she knows; and the sensors' values.
 */
public final class GameWorld {
    private GameWorld() {}

    /** The checks' view of her world. */
    public static Checker.Lookup lookup(EntityMaid maid) {
        return new Lookup(maid);
    }

    /** The sensors, for her. */
    public static Interp.Env env(EntityMaid maid) {
        return new Env(maid);
    }

    /** A task by name: its shown name, its id, or the id's path ("farm", "hand crank"). */
    @Nullable
    public static IMaidTask task(EntityMaid maid, String name) {
        String q = norm(name);
        if (q.isEmpty()) return null;
        for (IMaidTask t : TaskManager.getNotHiddenTaskList(maid)) {
            ResourceLocation id = t.getUid();
            if (q.equals(norm(id.toString())) || q.equals(norm(id.getPath())) || q.equals(norm(taskName(t)))) return t;
        }
        return null;
    }

    /** A task's shown name ("Farm"), or its id's path when there's no translation (a dedicated server). */
    public static String taskName(IMaidTask t) {
        String key = "task." + t.getUid().getNamespace() + "." + t.getUid().getPath();
        String s = t.getName().getString();
        if (s.equals(key) || s.isBlank()) {
            String p = t.getUid().getPath().replace('_', ' ');
            return Character.toUpperCase(p.charAt(0)) + p.substring(1);
        }
        return s;
    }

    /** Why she can't take this task now (TLM's own check), or null when she can. */
    @Nullable
    public static String taskProblem(EntityMaid maid, IMaidTask task) {
        if (task == TaskManager.getIdleTask()) return null;
        List<Pair<String, Predicate<EntityMaid>>> desc = new ArrayList<>();
        if (NeoForge.EVENT_BUS.post(new MaidTaskEnableEvent(task, maid, desc)).isCanceled() || !task.isEnable(maid)) {
            if (desc.isEmpty()) desc.addAll(task.getEnableConditionDesc(maid));
            List<String> needs = new ArrayList<>();
            for (Pair<String, Predicate<EntityMaid>> p : desc) {
                if (p.getSecond().test(maid)) continue;
                String key = "task.%s.%s.enable_condition.%s".formatted(task.getUid().getNamespace(), task.getUid().getPath(), p.getFirst());
                String s = Component.translatable(key).getString();
                needs.add(s.equals(key) ? p.getFirst().replace('_', ' ') : s);
            }
            return needs.isEmpty() ? "TLM won't let her take it now" : "she needs: " + String.join(", ", needs);
        }
        return null;
    }

    static String norm(String s) {
        return s == null ? "" : s.toLowerCase(Locale.ROOT).replaceAll("[\\s_]+", " ").trim();
    }

    private record Lookup(EntityMaid maid) implements Checker.Lookup {
        @Nullable
        UUID owner() {
            return maid.getOwnerUUID();
        }

        @Nullable
        Places places0() {
            return maid.level() instanceof ServerLevel level ? Places.get(level.getServer()) : null;
        }

        @Override
        @Nullable
        public String place(String name) {
            Places p = places0();
            if (p == null || owner() == null) return null;
            Places.Place found = p.find(owner(), name);
            // A routine keeps its names: only the place's own name (case, spaces and a leading "the" aside), not the
            // loose matches errands take ("shedd" for "shed"), which could mean another place once one is added.
            return found == null || !Places.key(found.name()).equals(Places.key(name)) ? null : found.name();
        }

        @Override
        public List<String> places() {
            Places p = places0();
            if (p == null || owner() == null) return List.of();
            return p.all(owner()).stream().map(Places.Place::name).toList();
        }

        @Override
        public boolean item(String name) {
            return MaidItems.exists(name);
        }

        @Override
        public int itemClass(String name) {
            return local.maidbrain.world.ItemClass.size(name); // 0.26.2
        }

        @Override
        @Nullable
        public local.maidbrain.routine.Calls.Found routine(String name) { // 0.26.3
            return Runner.routines(maid).find(name);
        }

        @Override
        public List<String> routineNames() {
            if (!(maid.level() instanceof ServerLevel level) || owner() == null) return List.of();
            return RoutineStore.get(level.getServer()).all(owner()).stream().map(RoutineStore.Entry::name).toList();
        }

        @Override
        public List<String> itemClasses() {
            return local.maidbrain.world.ItemClass.names();
        }

        @Override
        @Nullable
        public String task(String name) {
            IMaidTask t = GameWorld.task(maid, name);
            return t == null ? null : taskName(t);
        }

        @Override
        public List<String> tasks() {
            return TaskManager.getNotHiddenTaskList(maid).stream().filter(t -> !t.getUid().equals(RoutineTask.UID)).map(GameWorld::taskName).toList();
        }

        @Override
        @Nullable
        public String taskProblem(String task) {
            IMaidTask t = GameWorld.task(maid, task);
            return t == null ? null : GameWorld.taskProblem(maid, t);
        }

        Places.Place placeOf(String name) {
            Places p = places0();
            return p == null || owner() == null ? null : p.find(owner(), name);
        }

        @Override
        public boolean containersKnown(String place) {
            Places.Place p = placeOf(place);
            return p != null && !ContainerMemory.at(maid, p).isEmpty();
        }

        @Override
        public boolean seenAt(String item, String place) {
            Places.Place p = placeOf(place);
            if (p == null) return false;
            return countAt(maid, p, item) > 0;
        }

        @Override
        public int grid() {
            return Spec.grid(maid.getFavorabilityManager().getLevel());
        }
    }

    /** How many of an item she remembers in the containers at a place: the kinds that fit the name best, added up. */
    static int countAt(EntityMaid maid, Places.Place p, String item) {
        int sum = 0;
        for (int n : kindsAt(maid, p, item).values()) sum += n;
        return sum;
    }

    /**
     * 0.26.6: the kinds {@link #countAt} adds up, by item id, with how many of each she remembers there (a class: all its
     * kinds; a name: the kinds that fit it best). For a run's begin line.
     */
    public static Map<String, Integer> kindsAt(EntityMaid maid, Places.Place p, String item) {
        Map<String, Integer> out = new LinkedHashMap<>();
        if (local.maidbrain.world.ItemClass.is(item)) { // 0.26.2: a class: all its kinds, from her memory of each container
            for (ContainerMemory.Kind k : ContainerMemory.totals(ContainerMemory.at(maid, p))) {
                if (local.maidbrain.world.ItemClass.holds(item, k.id())) out.merge(k.id(), k.count(), Integer::sum);
            }
            return out;
        }
        String q = MaidItems.norm(item);
        int best = 0;
        for (ContainerMemory.Kind k : ContainerMemory.totals(ContainerMemory.at(maid, p))) {
            int sc = MaidItems.score(BuiltInRegistries.ITEM.get(ResourceLocation.parse(k.id())), k.name(), q);
            if (sc < 60) continue;
            if (sc > best) {
                best = sc;
                out.clear();
            }
            if (sc == best) out.merge(k.id(), k.count(), Integer::sum);
        }
        if (best > 0 && best < 90 && MaidItems.namesAnItem(item)) return new LinkedHashMap<>(); // 0.21.3: an item's exact name: that item only
        return out;
    }

    /** 0.26.6: what {@code room_at} gives, with the item id it worked out: null when the place or the item isn't known. */
    @Nullable
    public static Map.Entry<String, Long> roomAt(EntityMaid maid, @Nullable Places.Place p, String item) {
        net.minecraft.world.item.Item it = MaidItems.resolveAny(item);
        if (p == null || it == null) return null;
        String id = BuiltInRegistries.ITEM.getKey(it).toString();
        int stack = Math.max(1, it.getDefaultMaxStackSize());
        long room = 0;
        for (ContainerMemory.Seen x : ContainerMemory.at(maid, p)) {
            room += (long) x.free() * stack;
            for (ContainerMemory.Kind k : x.kinds()) {
                if (!k.id().equals(id) || k.count() <= 0) continue;
                int left = k.count() % stack;
                if (left > 0) room += stack - left; // its remembered stacks' room (as if they were filled one by one)
            }
        }
        return Map.entry(id, room);
    }

    private record Env(EntityMaid maid) implements Interp.Env {
        @Override
        public double inBag(String item) {
            if (local.maidbrain.world.ItemClass.is(item)) return MaidItems.countClass(maid, item); // 0.26.2: all its kinds she carries
            return MaidItems.find(maid, item) instanceof MaidItems.Found f ? f.kind().count() : 0;
        }

        @Override
        public double inContainers(String item, String place) {
            if (!(maid.level() instanceof ServerLevel level) || maid.getOwnerUUID() == null) return 0;
            Places.Place p = Places.get(level.getServer()).find(maid.getOwnerUUID(), place);
            return p == null ? 0 : countAt(maid, p, item);
        }

        @Override
        public double hostilesInSight() {
            if (local.maidbrain.senses.Tracks.glancesOn() && local.maidbrain.senses.BlockSight.enabled()) { // 0.20.0: her latest glances
                return local.maidbrain.senses.Tracks.hostilesInSight(maid, maid.level().getGameTime());
            }
            int n = 0;
            for (local.maidbrain.senses.Sight.Seen s : local.maidbrain.senses.Sight.glance(maid, maid.getYHeadRot(), maid.getXRot())) if (s.hostile()) n++;
            return n;
        }

        @Override
        public double health() {
            return maid.getHealth();
        }

        @Override
        public double food() {
            return local.maidbrain.server.MaidFood.count(maid);
        }

        @Override
        public double time() {
            long t = Math.floorMod(maid.level().getDayTime() + 6000, 24000);
            return t / 1000.0;
        }

        @Override
        public boolean raining() {
            return local.maidbrain.senses.Weather.here(maid).wet(); // 0.17.1: rain, snow or hail she sees or hears
        }

        @Override
        public String season() {
            return local.maidbrain.context.PackContext.seasonName(maid);
        }

        @Override
        public boolean placeExists(String place) {
            if (maid.getServer() == null || maid.getOwnerUUID() == null || place == null || place.isBlank()) return false;
            return local.maidbrain.world.Places.get(maid.getServer()).find(maid.getOwnerUUID(), place) != null;
        }

        @Override
        public boolean masterNear() {
            LivingEntity owner = Errands.masterOf.apply(maid);
            return owner instanceof Player && owner.level() == maid.level() && owner.distanceTo(maid) <= 16;
        }

        @Override
        public double favorability() {
            return maid.getFavorabilityManager().getLevel();
        }

        // 0.26.0 (Planner's spec, section 4): her memory of a place, each as her outcome log writes it

        @Nullable
        Places.Place place(String name) {
            if (maid.getServer() == null || maid.getOwnerUUID() == null || name == null || name.isBlank()) return null;
            return Places.get(maid.getServer()).find(maid.getOwnerUUID(), name);
        }

        @Override
        public boolean containersKnown(String place) {
            Places.Place p = place(place);
            return p != null && !ContainerMemory.at(maid, p).isEmpty();
        }

        @Override
        public double lookedInAgo(String place) {
            Places.Place p = place(place);
            List<ContainerMemory.Seen> seen = p == null ? List.of() : ContainerMemory.at(maid, p);
            if (seen.isEmpty()) return Spec.NEVER;
            long oldest = Long.MAX_VALUE;
            for (ContainerMemory.Seen x : seen) oldest = Math.min(oldest, x.time());
            return Math.max(0, maid.level().getGameTime() - oldest) / 1000.0;
        }

        @Override
        public double roomAt(String item, String place) {
            Map.Entry<String, Long> r = GameWorld.roomAt(maid, place(place), item);
            return r == null ? 0 : r.getValue();
        }

        @Nullable
        JsonObject crops(String place) {
            Places.Place p = place(place);
            if (p == null || !p.dim().equals(maid.level().dimension().location().toString())) return null;
            return local.maidbrain.outcomes.Outcomes.crops(maid, p.pos(), maid.level().getGameTime());
        }

        @Override
        public double ripeAt(String place) {
            JsonObject c = crops(place);
            return c == null ? 0 : c.get("ripe").getAsInt();
        }

        @Override
        public double cropsAt(String place) {
            JsonObject c = crops(place);
            return c == null ? 0 : c.get("total").getAsInt();
        }

        @Override
        public double cropsSeenAgo(String place) {
            JsonObject c = crops(place);
            return c == null ? Spec.NEVER : c.get("age").getAsLong() / 1000.0;
        }
    }
}
