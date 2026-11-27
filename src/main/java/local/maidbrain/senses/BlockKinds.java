package local.maidbrain.senses;

import local.maidbrain.MaidBrain;
import local.maidbrain.senses.Noticeable.Kind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.AbstractCauldronBlock;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.BeaconBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.BrewingStandBlock;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CartographyTableBlock;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.ConduitBlock;
import net.minecraft.world.level.block.CrafterBlock;
import net.minecraft.world.level.block.CraftingTableBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.EnchantingTableBlock;
import net.minecraft.world.level.block.EndGatewayBlock;
import net.minecraft.world.level.block.EndPortalBlock;
import net.minecraft.world.level.block.EndPortalFrameBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.GrindstoneBlock;
import net.minecraft.world.level.block.JukeboxBlock;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.LoomBlock;
import net.minecraft.world.level.block.MagmaBlock;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.SignBlock;
import net.minecraft.world.level.block.SpawnerBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.StonecutterBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.TrialSpawnerBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.neoforged.neoforge.common.Tags;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * What she'd see a block as (step 8, layer 2): the {@link Noticeable} data map first, then rules by kind of block, so
 * the pack's mods are covered without naming each. {@code #maidbrain:noticeable/ignored} keeps any block out. The
 * block census ({@code /maidbrain census blocks}, 0.17.9) lists the result for every block in the pack.
 */
public final class BlockKinds {
    /** A block as she'd see it: its kind, how much she cares, the property that shows its state, whether a patch is one
     *  thing, and why (the data map or which rule). */
    public record Result(Kind kind, int weight, @Nullable String state, boolean area, String why, @Nullable String name) {
        public Result(Kind kind, int weight, @Nullable String state, boolean area, String why) {
            this(kind, weight, state, area, why, null);
        }
    }

    public static final TagKey<Block> IGNORED = TagKey.create(Registries.BLOCK, MaidBrain.id("noticeable/ignored"));
    /** A block counts as a light when some state of it gives at least this much light (a torch 14, a lit candle 3 to
     *  12, glow lichen 7, a brown mushroom 1). */
    public static final int LIGHT_MIN = 8;
    /** 0.17.10: natural glow (glow lichen, glowing moss and fungi, crystals) counts from this much light, as a patch. */
    public static final int GLOW_MIN = 6;
    /** 0.17.10: names of lights someone made (the census review): these count however little light they give. */
    static final java.util.regex.Pattern MADE_LIGHT = java.util.regex.Pattern.compile(
            "lamp|lantern|light|torch|candle|bulb|campfire|fire_?bowl|sconce|froglight|glowstone|end_rod|chandelier|brazier|beacon|neon|spotlight|jack_o");
    /** States looked at per block for its light; a block with more is judged by these. */
    static final int STATES_LOOKED_AT = 256;

    private static final Map<Block, Optional<Result>> CACHE = new ConcurrentHashMap<>();

    private BlockKinds() {}

    /** Forgets what was worked out (tags or data maps were reloaded). */
    public static void clear() {
        CACHE.clear();
    }

    @Nullable
    public static Result of(Block b) {
        return CACHE.computeIfAbsent(b, x -> Optional.ofNullable(classify(x))).orElse(null);
    }

    /** Worked out afresh (the census uses this). */
    @Nullable
    public static Result classify(Block b) {
        BlockState st = b.defaultBlockState();
        if (st.is(IGNORED)) return null;
        Noticeable n = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getResourceKey(b).map(k -> net.minecraft.core.registries.BuiltInRegistries.BLOCK.getData(Noticeable.DATA, k)).orElse(null);
        if (n != null) {
            int w = n.weight() < 0 ? n.kind().weight : n.weight();
            if (w == 0) return null;
            return new Result(n.kind(), w, n.state().orElseGet(() -> stateOf(n.kind(), st)), n.area().orElse(n.kind().area), "data map", n.name().orElse(null));
        }
        return rule(b, st);
    }

    @Nullable
    static Result rule(Block b, BlockState st) {
        if (b instanceof BaseFireBlock) return r(Kind.FIRE, st, "fire");
        if (st.getFluidState().is(FluidTags.LAVA)) return r(Kind.FIRE, st, "lava");
        if (b instanceof MagmaBlock) return new Result(Kind.FIRE, 3, null, true, "magma");
        if (b instanceof CampfireBlock) return r(Kind.LIGHT, st, "campfire");
        if (b instanceof DoorBlock || b instanceof TrapDoorBlock || b instanceof FenceGateBlock) return r(Kind.DOOR, st, "door, gate or trapdoor");
        if (local.maidbrain.doors.Doors.kind(st) != local.maidbrain.doors.Doors.Kind.NONE) return r(Kind.DOOR, st, "door (0.15.0's rules)");
        if (b instanceof BedBlock || st.is(BlockTags.BEDS)) return r(Kind.BED, st, "bed");
        if (b instanceof SignBlock) return r(Kind.SIGN, st, "sign");
        if (b instanceof SpawnerBlock || b instanceof TrialSpawnerBlock) return r(Kind.SPAWNER, st, "spawner");
        if (b instanceof NetherPortalBlock || b instanceof EndPortalBlock || b instanceof EndGatewayBlock || b instanceof EndPortalFrameBlock
                || st.is(BlockTags.PORTALS)) return r(Kind.PORTAL, st, "portal");
        if (b instanceof TntBlock) return r(Kind.EXPLOSIVE, st, "TNT");
        boolean potOrSapling = b instanceof FlowerPotBlock || b instanceof SaplingBlock || path(b).matches(".*(potted|sapling|propagule).*");
        if (!potOrSapling && (b instanceof CropBlock || b instanceof StemBlock || b instanceof SweetBerryBushBlock || b instanceof CocoaBlock
                || b instanceof NetherWartBlock)) {
            return r(Kind.CROP, st, "crop");
        }
        if (!potOrSapling && b instanceof BushBlock && b instanceof BonemealableBlock && age(st) != null) {
            return r(Kind.CROP, st, "plant that ages");
        }
        if (b instanceof AbstractFurnaceBlock || b instanceof CraftingTableBlock || b instanceof AnvilBlock || b instanceof BrewingStandBlock
                || b instanceof EnchantingTableBlock || b instanceof StonecutterBlock || b instanceof LoomBlock || b instanceof CartographyTableBlock
                || b instanceof GrindstoneBlock || b instanceof CrafterBlock) {
            return r(Kind.WORKSTATION, st, "workstation");
        }
        if (b instanceof BellBlock || b instanceof LecternBlock || b instanceof JukeboxBlock || b instanceof ComposterBlock || b instanceof BeehiveBlock
                || b instanceof AbstractCauldronBlock || b instanceof RespawnAnchorBlock || b instanceof BeaconBlock || b instanceof ConduitBlock) {
            return r(Kind.LANDMARK, st, "landmark");
        }
        if (st.is(Tags.Blocks.ORES)) return r(Kind.ORE, st, "ore (#c:ores)");
        if (storage(b, st)) return r(Kind.CONTAINER, st, "storage (her errands' rule)");
        int light = maxLight(b);
        if (light > 0 && madeLight(b)) return r(Kind.LIGHT, st, "a light someone made");
        boolean device = b instanceof EntityBlock;
        if (light >= GLOW_MIN && !device) return r(Kind.GLOW, st, "glows");
        if (light >= LIGHT_MIN) return r(Kind.LIGHT, st, "gives light");
        return null;
    }

    static Result r(Kind k, BlockState st, String why) {
        return new Result(k, k.weight, stateOf(k, st), k.area, why);
    }

    /** The property that shows what matters for this kind, when the block has one. */
    @Nullable
    static String stateOf(Kind k, BlockState st) {
        List<String> wanted = switch (k) {
            case DOOR -> List.of("open");
            case CROP -> List.of("age");
            case BED -> List.of("occupied");
            case LIGHT, WORKSTATION, FIRE, MACHINE -> List.of("lit", "powered", "active", "running");
            case LANDMARK -> List.of("has_book", "has_record", "level", "honey_level", "charges");
            case EXPLOSIVE -> List.of("unstable", "lit", "armed", "primed");
            case CONTAINER -> List.of("open");
            case THRUSTER -> List.of("powered", "lit", "active", "firing");
            case GLOW -> List.of("lit", "berries");
            case WARNING -> List.of("lit", "powered");
            default -> List.of();
        };
        for (String w : wanted) {
            for (Property<?> p : st.getProperties()) if (p.getName().equals(w)) return w;
        }
        return null;
    }

    /** The block's id path, as names are judged (light blue and light gray aren't lights, lightning isn't either). */
    static String path(Block b) {
        return BuiltInRegistries.BLOCK.getKey(b).getPath();
    }

    /** Named like a light someone made (the census review's list). */
    static boolean madeLight(Block b) {
        return MADE_LIGHT.matcher(path(b).replaceAll("light_(blue|gray)", "lb").replace("lightning", "")).find();
    }

    @Nullable
    static IntegerProperty age(BlockState st) {
        for (Property<?> p : st.getProperties()) if (p instanceof IntegerProperty ip && p.getName().equals("age")) return ip;
        return null;
    }

    /** The most light any state of it gives (of the first {@link #STATES_LOOKED_AT} states). */
    public static int maxLight(Block b) {
        int max = 0, n = 0;
        for (BlockState s : b.getStateDefinition().getPossibleStates()) {
            try {
                max = Math.max(max, s.getLightEmission(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO));
            } catch (RuntimeException ignored) { // a mod's state that needs a world to say
            }
            if (++n >= STATES_LOOKED_AT) break;
        }
        return max;
    }

    /** Storage as her errands count it (a TLM chest type, a shulker box, or {@code #maidbrain:storage}). */
    static boolean storage(Block b, BlockState st) {
        BlockEntity be = newEntity(b, st);
        return be != null && local.maidbrain.world.Containers.isStorage(be);
    }

    /** A block entity of this block, made at the origin without a world, to look at its type; null if it has none. */
    @Nullable
    public static BlockEntity newEntity(Block b, BlockState st) {
        if (!(b instanceof EntityBlock eb)) return null;
        try {
            return eb.newBlockEntity(BlockPos.ZERO, st);
        } catch (Throwable t) { // some need a world to be made
            return null;
        }
    }
}
