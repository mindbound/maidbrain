package local.maidbrain.server;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import local.maidbrain.net.Payloads;
import local.maidbrain.report.ReportText;
import net.neoforged.fml.ModList;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.config.ModConfigs;
import org.jetbrains.annotations.Nullable;

/**
 * Notices about the setup that the player should know of, shown in the notices section under Maid Brain's screen.
 * Collected on the server (its configs are the ones that count) and sent with the maid list.
 *
 * <p>Errands off although switched on (a TLM version whose classes Maid Brain's hooks don't fit); the hand crank work
 * off (see {@link local.maidbrain.create.CrankSupport}); and Touhou Little Maid Personality's prompt injection ({@code [ai] promptInject} in
 * {@code touhou_little_maid_personality-common.toml}). While it's on, Personality writes its own block into every
 * maid's Custom Setting, above the player's persona, and setting files never apply.
 */
public final class Alerts {
    public static final String PERSONALITY = "touhou_little_maid_personality";
    public static final String PROMPT_INJECT = "personality_prompt_inject";

    /** Personality's {@code ai.promptInject} as loaded now; null when Personality or the value isn't there. A seam for the self-test. */
    public static Supplier<Boolean> promptInject = () -> readBool("ai.promptInject");
    /**
     * 0.26.8: Personality's {@code maid.followOptimization} (its follow movement: among other things it makes a maid in
     * follow mode jump gaps toward her master, also on an errand); null when Personality or the value isn't there. A seam.
     */
    public static Supplier<Boolean> followJumps = () -> readBool("maid.followOptimization");
    /** 0.26.9: Self-Talk's {@code welcome.enabled} (its greeting when a player joins); null when Self-Talk or the value isn't there. A seam. */
    public static final String SELF_TALK = "maid_self_talk", WELCOME_TWICE = "welcome_twice";
    public static Supplier<Boolean> selfTalkWelcome = () -> readBool(SELF_TALK, "welcome.enabled");

    private Alerts() {}

    public static List<Payloads.Alert> collect() {
        List<Payloads.Alert> out = new ArrayList<>();
        if (Boolean.TRUE.equals(promptInject.get())) {
            boolean ours = local.maidbrain.context.MaidContext.personalityActive;
            out.add(new Payloads.Alert(PROMPT_INJECT, ReportText.tr(ours
                    ? "maidbrain.alert.prompt_inject" : "maidbrain.alert.prompt_inject_no_context")));
        }
        String crank = crankWhyNot.get();
        if (crank != null) {
            out.add(new Payloads.Alert(CRANK, crank.startsWith("Maid Use Hand Crank") ? ReportText.tr("maidbrain.alert.crank_muhc")
                    : ReportText.tr("maidbrain.alert.crank_off", crank)));
        }
        try { // 0.26.9: both greet him
            if (local.maidbrain.MaidBrainConfig.WELCOME.get() && Boolean.TRUE.equals(selfTalkWelcome.get()))
                out.add(new Payloads.Alert(WELCOME_TWICE, ReportText.tr("maidbrain.alert.welcome_twice")));
        } catch (RuntimeException notLoaded) {
            // the config isn't loaded yet
        }
        String errands = errandsWhyNot.get();
        if (errands != null) out.add(new Payloads.Alert(ERRANDS, ReportText.tr("maidbrain.alert.errands_off", errands)));
        return out;
    }

    public static final String ERRANDS = "errands_off";
    /** Why errands are off although switched on (TLM changed), or null (swappable for the self-test). */
    public static Supplier<String> errandsWhyNot = () -> local.maidbrain.MaidBrainConfig.ERRANDS.get() ? local.maidbrain.world.ErrandSupport.whyNot() : null;

    public static final String CRANK = "crank_off";
    /** Why the hand crank work is off, or null when it's on or Create isn't installed (swappable for the self-test). */
    public static Supplier<String> crankWhyNot = () -> local.maidbrain.create.CrankSupport.noCreate() ? null : local.maidbrain.create.CrankSupport.whyNot();

    @Nullable
    static Boolean readBool(String path) {
        return readBool(PERSONALITY, path);
    }

    /** A common config's boolean of another mod, as loaded now; null when the mod or the value isn't there (0.26.9: any mod). */
    static Boolean readBool(String mod, String path) {
        if (!ModList.get().isLoaded(mod)) return null;
        try {
            for (ModConfig config : ModConfigs.getModConfigs(mod)) {
                if (config.getType() != ModConfig.Type.COMMON || config.getLoadedConfig() == null) continue;
                Object value = config.getLoadedConfig().config().get(path);
                if (value instanceof Boolean b) return b;
            }
        } catch (RuntimeException | LinkageError e) {
            return null;
        }
        return null;
    }
}
