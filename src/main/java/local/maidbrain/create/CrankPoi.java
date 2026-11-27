package local.maidbrain.create;

import com.google.common.collect.ImmutableSet;
import java.util.Set;
import local.maidbrain.MaidBrain;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The cranks a maid can turn, as a point of interest, so the world keeps an index of where they are (as Maid Use Hand
 * Crank 1.6.2 does): Create's hand crank, and Create Connected's crank wheels when that mod is installed. Looked up by
 * id, so Maid Brain needs neither mod to load.
 */
public final class CrankPoi {
    static final String[] BLOCKS = {"create:hand_crank", "create_connected:crank_wheel", "create_connected:large_crank_wheel"};
    private static final DeferredRegister<PoiType> POI_TYPES = DeferredRegister.create(Registries.POINT_OF_INTEREST_TYPE, MaidBrain.MODID);
    public static final DeferredHolder<PoiType, PoiType> HAND_CRANK = POI_TYPES.register("hand_crank", () -> new PoiType(states(), 1, 1));

    private CrankPoi() {}

    public static void register(IEventBus modBus) {
        POI_TYPES.register(modBus);
    }

    static Set<BlockState> states() {
        ImmutableSet.Builder<BlockState> out = ImmutableSet.builder();
        for (String id : BLOCKS) {
            Block block = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id));
            if (block != Blocks.AIR) out.addAll(block.getStateDefinition().getPossibleStates());
        }
        return out.build();
    }
}
