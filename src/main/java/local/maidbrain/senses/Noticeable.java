package local.maidbrain.senses;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import local.maidbrain.MaidBrain;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

import java.util.Locale;
import java.util.Optional;

/**
 * Step 8, layer 2 (seeing blocks; 0.17.9 brings the block census first): which blocks she notices, as what, and how
 * much she cares. A data map, {@code data/<namespace>/data_maps/block/noticeable.json}, keyed by block id or tag; the
 * pack can change it through {@code kubejs/data} and {@code /reload}. Blocks it doesn't name are judged by
 * {@link BlockKinds}' rules. A weight of 0 keeps a block out.
 *
 * @param weight 0 to 10; -1 (left out): the kind's own weight
 * @param state  the block property that shows what matters (open, lit, age, occupied, level...); left out: the kind's
 * @param area   whether neighbours of the same kind are one entry (a field, an infected patch); left out: the kind's
 * @param name   her word for it, when the block's own name won't do
 */
public record Noticeable(Kind kind, int weight, Optional<String> state, Optional<Boolean> area, Optional<String> name) {

    /** What she sees a block as; its usual weight, and whether a patch of it is one thing to her. */
    public enum Kind implements StringRepresentable {
        CONTAINER(5, false), WORKSTATION(4, false), BED(4, false), SEAT(3, false), DOOR(4, false), CROP(4, true),
        LIGHT(2, false), FIRE(9, true), MACHINE(4, false), INFECTION(9, true), EXPLOSIVE(8, false), PORTAL(6, false),
        SIGN(3, false), SPAWNER(7, false), LANDMARK(2, false), ORE(1, true),
        // 0.17.10, from the census review: natural glow (crystals, glowing fungi and vines), thrusters (firing or not,
        // and their exhaust side), hazards that aren't fire (radioactive ash), warning signs and markings (their meaning
        // is the entry's name)
        GLOW(1, true), THRUSTER(6, false), HAZARD(8, true), WARNING(5, false);

        public static final Codec<Kind> CODEC = StringRepresentable.fromEnum(Kind::values);

        public final int weight;
        public final boolean area;

        Kind(int weight, boolean area) {
            this.weight = weight;
            this.area = area;
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final Codec<Noticeable> CODEC = RecordCodecBuilder.create(i -> i.group(
            Kind.CODEC.fieldOf("kind").forGetter(Noticeable::kind),
            Codec.intRange(0, 10).optionalFieldOf("weight", -1).forGetter(Noticeable::weight),
            Codec.STRING.optionalFieldOf("state").forGetter(Noticeable::state),
            Codec.BOOL.optionalFieldOf("area").forGetter(Noticeable::area),
            Codec.STRING.optionalFieldOf("name").forGetter(Noticeable::name)
    ).apply(i, Noticeable::new));

    public static final DataMapType<Block, Noticeable> DATA = DataMapType.builder(MaidBrain.id("noticeable"), Registries.BLOCK, CODEC).build();

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterDataMapTypesEvent e) -> e.register(DATA));
    }
}
