package local.maidbrain.context;

import com.github.tartaricacid.touhoulittlemaid.ai.agent.context.AbstractMaidContext;
import com.github.tartaricacid.touhoulittlemaid.ai.agent.context.GameContextRegister;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import local.maidbrain.MaidBrain;
import local.maidbrain.MaidBrainConfig;
import local.maidbrain.report.ReportStore;
import local.maidbrain.report.ReportTriggers;
import local.maidbrain.server.MaidFood;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.fml.ModList;

/**
 * Maid Brain's lines in the {@code <context>} block TLM puts before every message to a maid (its "prompt" context
 * categories: always sent, so a few words each). TLM writes each category as one line of "- label: value" items.
 *
 * <ul>
 *   <li>{@value #CATEGORY}: the food she carries to heal with, her favorability, threats near her (the reports'
 *   threat mods and range) and her latest report, if recent.</li>
 *   <li>{@value #PERSONALITY_CATEGORY}, with Touhou Little Maid Personality: her traits and her five feelings toward
 *   her master, in Personality's own words ({@link PersonalityContext}). This replaces Personality's own prompt
 *   injection, which writes them into her persona.</li>
 * </ul>
 * Registered at startup from the common config ({@code context.enabled}, {@code context.personality}); the other
 * mods' context follows ({@link PackContext}, {@code context.pack}).
 */
public final class MaidContext {
    public static final String CATEGORY = "maidbrain";
    public static final String PERSONALITY_CATEGORY = "maidbrain_personality";

    private MaidContext() {}

    public static void register(GameContextRegister register) {
        if (!MaidBrainConfig.CONTEXT.get()) return;
        register.registerCategory(CATEGORY, "Maid Brain: her supplies, threats near her, her latest report, where she is, hazards she's seen and what she noticed lately", true);
        register.registerContext(CATEGORY, item("maidbrain_food", "Food she carries", MaidContext::food));
        register.registerContext(CATEGORY, item("maidbrain_favorability", "Favorability", MaidContext::favorability));
        register.registerContext(CATEGORY, item("maidbrain_threats", "Threats near her", MaidContext::threats));
        register.registerContext(CATEGORY, item("maidbrain_report", "Her latest report", MaidContext::latestReport));
        if (MaidBrainConfig.CONTEXT_SIGHT.get() && local.maidbrain.senses.BlockSight.enabled()) { // 0.19.0: what her eyes tell her
            register.registerContext(CATEGORY, item("maidbrain_place", "Where she is", MaidContext::place));
            register.registerContext(CATEGORY, item("maidbrain_hazards", "Hazards she's seen nearby", local.maidbrain.senses.Hazards::nearby));
        }
        if (local.maidbrain.senses.Events.enabled()) // 0.21.0: her recent events
            register.registerContext(CATEGORY, item("maidbrain_events", "What she noticed lately", local.maidbrain.senses.Events::lately));
        if (MaidBrainConfig.CONTEXT_SELF_TALK_HEARD.get() && local.maidbrain.server.SelfTalkLines.installed()) // 0.26.8
            register.registerContext(CATEGORY, item("maidbrain_self_talk", "Her self-talk", m -> SELF_TALK_HEARD));

        if (MaidBrainConfig.CONTEXT_PERSONALITY.get() && ModList.get().isLoaded(PersonalityContext.MOD_ID)) {
            String why = PersonalityContext.whyNot();
            if (why != null) MaidBrain.LOG.warn("Maid Brain: no Personality context ({})", why);
            else registerPersonality(register);
        }
        PackContext.register(register);
    }

    /**
     * 0.26.8, with Maid Self-Talk: whether her master hears her self-talk. Self-Talk's own prompt asks, with her master
     * near, for what she'd think and now and then mutter under her breath, and alone, for what she'd say out loud; the
     * game shows both as her bubbles. Claude's choice, the user having left it open (2026-12-07): heard when he's near.
     */
    public static final String SELF_TALK_HEARD = "what she says to herself (in <maid-self-chat>) is muttered half aloud; her master hears it when he's near";

    /** Whether the Personality line is registered (for the promptInject notice's wording). */
    public static volatile boolean personalityActive;

    private static void registerPersonality(GameContextRegister register) {
        personalityActive = true;
        register.registerCategory(PERSONALITY_CATEGORY, "Personality: her traits and feelings toward her master", true);
        register.registerContext(PERSONALITY_CATEGORY, item("maidbrain_traits", "Her personality", PersonalityContext::traits));
        register.registerContext(PERSONALITY_CATEGORY, item("maidbrain_feelings", "Her feelings toward her master", PersonalityContext::feelings));
        register.registerContext(PERSONALITY_CATEGORY, item("maidbrain_feelings_use", "Note",
                m -> "let her personality and feelings colour her words; never quote them"));
    }

    public static AbstractMaidContext item(String key, String label, Function<EntityMaid, String> value) {
        return new AbstractMaidContext(key, label) {
            @Override
            public String getValue(EntityMaid maid) {
                try {
                    return value.apply(maid);
                } catch (RuntimeException | LinkageError e) { // LinkageError: another mod's version changed under us
                    return "unknown";
                }
            }
        };
    }

    static String food(EntityMaid maid) {
        int n = MaidFood.count(maid);
        return n < 0 ? "unknown" : n == 0 ? "nothing to heal with" : n + " healing food item" + (n == 1 ? "" : "s");
    }

    static String favorability(EntityMaid maid) {
        return "level " + maid.getFavorabilityManager().getLevel() + " of 3 (" + maid.getFavorability() + " points)";
    }

    static String threats(EntityMaid maid) {
        if (local.maidbrain.senses.Tracks.fromSight(maid)) return threatsSeen(maid, MaidBrainConfig.THREAT_MODS.get());
        int range = MaidBrainConfig.THREAT_RANGE.get();
        List<LivingEntity> threats = new java.util.ArrayList<>(ReportTriggers.threatsNear(maid, MaidBrainConfig.THREAT_MODS.get(), range));
        if (threats.isEmpty()) return "none within " + range + " blocks";
        threats.sort(Comparator.comparingDouble(e -> e.distanceToSqr(maid)));
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (LivingEntity e : threats) counts.merge(e.getName().getString(), 1, Integer::sum);
        StringBuilder b = new StringBuilder();
        int shown = 0;
        for (var e : counts.entrySet()) {
            if (shown++ == 3) {
                b.append(" and more");
                break;
            }
            if (b.length() > 0) b.append(" and ");
            b.append(e.getValue()).append(' ').append(e.getKey());
        }
        int nearest = (int) Math.round(Math.sqrt(threats.getFirst().distanceToSqr(maid)));
        return b + ", the nearest " + nearest + " blocks away";
    }

    static String place(EntityMaid maid) {
        return maid.isSleeping() ? "asleep" : local.maidbrain.senses.PlaceLook.cached(maid).words();
    }

    /**
     * 0.20.0: the threats she has seen in the last minute or felt hit her, where she last saw them and when: "an Ogre,
     * last seen 15 blocks east of her 20 seconds ago, coming at her; a Husk, ..."; "none seen in the last minute".
     */
    public static String threatsSeen(EntityMaid maid, List<? extends String> mods) {
        long now = maid.level().getGameTime();
        List<local.maidbrain.senses.Tracks.Track> ts = local.maidbrain.senses.Tracks.threats(maid, mods, now, 1200);
        if (ts.isEmpty()) return local.maidbrain.senses.Hearing.enabled() ? "none seen or heard in the last minute" : "none seen in the last minute";
        List<String> parts = new java.util.ArrayList<>();
        for (local.maidbrain.senses.Tracks.Track t : ts.subList(0, Math.min(3, ts.size()))) parts.add(local.maidbrain.senses.Tracks.words(maid, t, now, false));
        return String.join("; ", parts) + (ts.size() > 3 ? "; and " + (ts.size() - 3) + " more" : "");
    }

    static String latestReport(EntityMaid maid) {
        MinecraftServer server = maid.getServer();
        UUID owner = maid.getOwnerUUID();
        if (server == null || owner == null) return "none";
        List<ReportStore.Entry> entries = ReportStore.get(server).of(owner, maid.getUUID());
        if (entries.isEmpty()) return "none";
        ReportStore.Entry last = entries.getLast();
        long age = maid.level().getGameTime() - last.gameTime();
        if (age > MaidBrainConfig.CONTEXT_REPORT_HOURS.get() * 1000L) return "none recently";
        long hours = age / 1000;
        String when = hours < 1 ? "just now" : hours == 1 ? "an hour ago" : hours + " hours ago";
        return last.text().getString() + " (" + when + ")";
    }

    /**
     * 0.22.0, for the game log ({@code mind.logTrace}): what her senses told her, as her context has it now (the lines
     * that go with each request; computed again, as TLM does when it builds the request): "Where she is: …; Threats near
     * her: …; Hazards she's seen nearby: …; What she noticed lately: …; Her latest report: …". Only the lines that are on.
     */
    public static String logLines(EntityMaid maid) {
        List<String> parts = new java.util.ArrayList<>();
        try {
            if (!MaidBrainConfig.CONTEXT.get()) return "";
            boolean sight = MaidBrainConfig.CONTEXT_SIGHT.get() && local.maidbrain.senses.BlockSight.enabled();
            if (sight) parts.add("Where she is: " + item(place(maid)));
            parts.add("Threats near her: " + item(threats(maid)));
            if (sight) parts.add("Hazards she's seen nearby: " + item(local.maidbrain.senses.Hazards.nearby(maid)));
            if (local.maidbrain.senses.Events.enabled()) parts.add("What she noticed lately: " + item(local.maidbrain.senses.Events.lately(maid)));
            parts.add("Her latest report: " + item(latestReport(maid)));
        } catch (RuntimeException | LinkageError e) {
            parts.add("(context: " + e + ")");
        }
        return String.join("; ", parts);
    }

    private static String item(String v) {
        return v == null ? "unknown" : v;
    }

    /** For the self-test: a value TLM would put into the context line, by key. */
    public static String valueFor(String key, EntityMaid maid) {
        return switch (key) {
            case "maidbrain_food" -> food(maid);
            case "maidbrain_favorability" -> favorability(maid);
            case "maidbrain_threats" -> threats(maid);
            case "maidbrain_report" -> latestReport(maid);
            case "maidbrain_place" -> place(maid);
            case "maidbrain_hazards" -> local.maidbrain.senses.Hazards.nearby(maid);
            case "maidbrain_events" -> local.maidbrain.senses.Events.lately(maid);
            case "maidbrain_self_talk" -> SELF_TALK_HEARD;
            default -> throw new IllegalArgumentException(key);
        };
    }
}
