package local.maidbrain.world;

import com.github.tartaricacid.touhoulittlemaid.ai.agent.context.GameContextRegister;
import local.maidbrain.MaidBrainConfig;
import local.maidbrain.context.MaidContext;

/**
 * Her world in the {@code <context>} block of every message (category {@value #CATEGORY}): the household's nearest
 * named places, with how far and which way, and her errand, if she's on one.
 */
public final class WorldContext {
    public static final String CATEGORY = "maidbrain_world";

    private WorldContext() {}

    public static void register(GameContextRegister register) {
        if (!MaidBrainConfig.ERRANDS.get() || !MaidBrainConfig.CONTEXT.get()) return;
        register.registerCategory(CATEGORY, "Maid Brain: her household's named places and her errand", true);
        if (MaidBrainConfig.CONTEXT_PLACES.get() > 0) {
            register.registerContext(CATEGORY, MaidContext.item("maidbrain_places", "Places she knows",
                    m -> WorldTools.placesLine(m, MaidBrainConfig.CONTEXT_PLACES.get())));
        }
        register.registerContext(CATEGORY, MaidContext.item("maidbrain_master_where", "Where her master is", WorldTools::masterLine)); // 0.13.1
        register.registerContext(CATEGORY, MaidContext.item("maidbrain_errand", "Her errand", m -> {
            String d = Errands.describe(m);
            return d == null ? "none" : d;
        }));
        if (MaidBrainConfig.ROUTINES.get()) register.registerContext(CATEGORY, MaidContext.item("maidbrain_routine", "Her routine", m -> { // 0.17.0
            String d = local.maidbrain.routines.Runner.describe(m);
            return d == null ? "none" : d;
        }));
    }
}
