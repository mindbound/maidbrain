package local.maidbrain.senses;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import local.maidbrain.MaidBrain;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.Optional;

/**
 * 0.22.0, hearing (step 8, layer 3): what a sound is to her. Worked out from the sound's name ("entity.zombie.ambient":
 * a creature; "block.stone.break": a block breaking; "block.wooden_door.open": a door), and from a data map,
 * {@code data/<namespace>/data_maps/sound_event/audible.json}, keyed by sound id, for the sounds the name doesn't tell
 * (a mod's grenade, a raid horn, a creeper's fuse). The pack can change it through {@code kubejs/data} and {@code /reload}.
 *
 * @param kind  what kind of sound it is
 * @param alarm how alarming: 0 low, 1 medium, 2 high; -1 (left out): the kind's own
 * @param words her words for it when she hears it clearly ("a Creeper hissing"); left out: worked out
 * @param range how far it carries, in blocks; left out: the game's (16, or 16 × volume when louder)
 */
public record Audible(Kind kind, int alarm, Optional<String> words, Optional<Float> range) {

    /** What she hears a sound as. */
    public enum Kind implements StringRepresentable {
        /** A creature's own sounds (its voice, hurt, attack): she can tell the creature when she hears it clearly. */
        CREATURE(0),
        /** Footsteps, landing, things bumping: someone or something moving. */
        STEPS(0),
        /** A block broken. */
        BREAK(0),
        /** A block placed. */
        PLACE(0),
        /** A door, trapdoor or gate opening or closing. */
        DOOR(0),
        /** A chest, barrel or other container opening or closing. */
        CONTAINER(0),
        EXPLOSION(2),
        GUNSHOT(2),
        CANNON(2),
        THUNDER(0),
        /** A note block (and other music the server plays). */
        NOTE(0),
        /** A bell, a horn: something meant to be heard. */
        ALARM(1),
        /** Something she can't place. */
        OTHER(0),
        /** Left out: she doesn't hear it as anything (the data map's way to silence a sound). */
        IGNORE(0);

        public static final Codec<Kind> CODEC = StringRepresentable.fromEnum(Kind::values);

        public final int alarm;

        Kind(int alarm) {
            this.alarm = alarm;
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    static final Codec<Integer> ALARM_CODEC = Codec.STRING.xmap(s -> switch (s.toLowerCase(Locale.ROOT)) {
        case "low" -> 0;
        case "medium" -> 1;
        case "high" -> 2;
        default -> -1;
    }, a -> a <= 0 ? "low" : a == 1 ? "medium" : "high");

    public static final Codec<Audible> CODEC = RecordCodecBuilder.create(i -> i.group(
            Kind.CODEC.fieldOf("kind").forGetter(Audible::kind),
            ALARM_CODEC.optionalFieldOf("alarm", -1).forGetter(Audible::alarm),
            Codec.STRING.optionalFieldOf("words").forGetter(Audible::words),
            Codec.floatRange(1, 512).optionalFieldOf("range").forGetter(Audible::range)
    ).apply(i, Audible::new));

    public static final DataMapType<SoundEvent, Audible> DATA = DataMapType.builder(MaidBrain.id("audible"), Registries.SOUND_EVENT, CODEC).build();

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterDataMapTypesEvent e) -> e.register(DATA));
    }

    /** The data map's entry for a sound, if any. */
    @Nullable
    public static Audible of(Holder<SoundEvent> sound) {
        try {
            return sound.getData(DATA);
        } catch (RuntimeException e) {
            return null; // a direct holder (an unregistered sound) has no data
        }
    }

    /** Worked out once per sound name: [made by a living thing, not] (a sound's name doesn't change). */
    static final java.util.Map<ResourceLocation, Kind[]> KINDS = new java.util.concurrent.ConcurrentHashMap<>();
    static final java.util.Map<String, String> VERBS = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * 0.23.2: Scorched Guns' fire sounds ({@code item.<gun>.fire}, {@code fire_2}, {@code enchanted_fire},
     * {@code silenced_fire}): a gunshot. A player's shot also sends the game's shot event, but a mob's or a maid's
     * (Scorched Guns' AI shooters, its maid layer) sends only this sound, which her ears took for the shooter making a
     * noise ("a Pillager making noise"; found answering Planner's scene request, 2026-11-28). A charge-up
     * ({@code pre_fire}) or a jetpack's thrust is a noise, not a shot. Null: not one of them.
     */
    @Nullable
    static Kind gunSound(ResourceLocation id) {
        if (!id.getNamespace().equals("scguns")) return null;
        String p = id.getPath().toLowerCase(Locale.ROOT);
        if (!p.startsWith("item.")) return null;
        String last = p.substring(p.lastIndexOf('.') + 1);
        if (last.equals("pre_fire") || p.startsWith("item.jetpack.")) return Kind.OTHER;
        return last.equals("fire") || last.matches("fire_\\d+") || last.equals("enchanted_fire") || last.equals("silenced_fire") ? Kind.GUNSHOT : null;
    }

    /** 0.23.2: a Scorched Guns fire sound of a silenced gun. */
    static boolean silencedSound(ResourceLocation id) {
        return id.getNamespace().equals("scguns") && id.getPath().endsWith(".silenced_fire");
    }

    /** What a sound is, from its name and who made it (null: a sound at a spot). */
    public static Kind classify(ResourceLocation id, @Nullable Entity source) {
        int i = source instanceof LivingEntity ? 0 : 1;
        Kind[] k = KINDS.computeIfAbsent(id, x -> new Kind[2]);
        if (k[i] == null) k[i] = classifyNow(id, source);
        return k[i];
    }

    static Kind classifyNow(ResourceLocation id, @Nullable Entity source) {
        String p = id.getPath().toLowerCase(Locale.ROOT);
        Kind gun = gunSound(id);
        if (gun != null) return gun;
        if (p.startsWith("ambient.") || p.startsWith("music") || p.startsWith("weather.") || p.startsWith("ui.")) return Kind.IGNORE;
        if (p.contains("explode") || p.contains("explosion") || p.contains("detonat") || p.contains("blast")) return Kind.EXPLOSION;
        if (p.equals("entity.lightning_bolt.thunder") || p.contains("thunder")) return Kind.THUNDER;
        if (p.contains("note_block")) return Kind.NOTE;
        if (p.contains("bell") || p.contains("horn")) return Kind.ALARM;
        boolean openClose = p.endsWith(".open") || p.endsWith(".close") || p.endsWith("_open") || p.endsWith("_close");
        if (openClose && (p.contains("door") || p.contains("gate"))) return Kind.DOOR;
        if (openClose && (p.contains("chest") || p.contains("barrel") || p.contains("shulker") || p.contains("crate") || p.contains("cabinet")
                || p.contains("drawer") || p.contains("locker"))) return Kind.CONTAINER;
        if (p.endsWith(".step") || p.endsWith("_step") || p.endsWith(".fall") || p.endsWith(".land") || p.contains("footstep")) return Kind.STEPS;
        if (p.startsWith("block.")) {
            if (p.endsWith(".break")) return Kind.BREAK;
            if (p.endsWith(".place")) return Kind.PLACE;
            if (p.endsWith(".hit")) return source instanceof LivingEntity ? Kind.STEPS : Kind.OTHER;
            return Kind.OTHER;
        }
        if (source instanceof LivingEntity) return Kind.CREATURE;
        return Kind.OTHER;
    }

    /** A creature's sound as she'd put it, from the last part of its name: "groaning", "hissing", "dying"... */
    public static String verb(ResourceLocation id, @Nullable Entity source) {
        String who = source instanceof com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid ? "m" : source instanceof Enemy ? "e" : "o";
        return VERBS.computeIfAbsent(who + id, x -> verbNow(id, source));
    }

    static String verbNow(ResourceLocation id, @Nullable Entity source) {
        String p = id.getPath().toLowerCase(Locale.ROOT);
        String last = p.substring(p.lastIndexOf('.') + 1);
        if (last.contains("door")) return last.contains("break") || last.contains("crash") ? "breaking a door down" : "banging on a door"; // 0.22.1
        if (last.contains("death") || last.contains("die")) return "dying";
        if (last.contains("hurt") || last.contains("pain")) return "crying out";
        if (last.contains("attack") || last.contains("bite") || last.contains("swing") || last.contains("strike")) return "attacking";
        if (last.contains("shoot") || last.contains("throw")) return "shooting";
        if (last.contains("step") || last.contains("walk")) return "walking";
        if (last.contains("eat")) return "eating";
        if (last.contains("roar")) return "roaring";
        if (last.contains("hiss") || last.contains("primed") || last.contains("fuse")) return "hissing";
        if (last.contains("growl")) return "growling";
        if (last.contains("scream") || last.contains("shriek")) return "screaming";
        String type = p.startsWith("entity.") && p.indexOf('.', 7) > 0 ? p.substring(7, p.indexOf('.', 7)) : "";
        if (source instanceof com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid) return "talking";
        if (type.contains("zombie") || type.equals("husk") || type.equals("drowned")) return "groaning";
        if (type.contains("skeleton") || type.equals("stray") || type.equals("bogged")) return "rattling";
        if (type.contains("spider")) return "hissing";
        if (type.equals("cow") || type.equals("mooshroom")) return "mooing";
        if (type.equals("sheep") || type.equals("goat") || type.equals("llama")) return "bleating";
        if (type.equals("pig") || type.equals("hoglin")) return "grunting";
        if (type.equals("chicken")) return "clucking";
        if (type.equals("wolf")) return "barking";
        if (type.equals("cat") || type.equals("ocelot")) return "meowing";
        if (type.contains("horse") || type.equals("donkey") || type.equals("mule")) return "neighing";
        if (type.contains("villager") || type.contains("trader") || type.contains("pillager") || type.contains("vindicator") || type.contains("evoker")
                || type.contains("witch") || type.contains("piglin")) return "muttering";
        if (type.equals("enderman")) return "warbling";
        if (source instanceof Enemy) return "growling";
        return "making noise";
    }
}
