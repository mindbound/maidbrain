package local.maidbrain.context;

import cn.blockforge.touhou_little_maid_personality.capability.IPersonalityData;
import cn.blockforge.touhou_little_maid_personality.capability.PersonalityCapabilities;
import cn.blockforge.touhou_little_maid_personality.emotion.MaidStats;
import cn.blockforge.touhou_little_maid_personality.emotion.MaidStatsStore;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import org.jetbrains.annotations.Nullable;

/**
 * Touhou Little Maid Personality 1.6.0, read for {@link MaidContext}: a maid's rolled traits and her five feelings toward
 * her master, written as Personality's own prompt does it (its English texts), but into TLM's per-message context
 * instead of her persona. Only loaded when Personality is installed.
 *
 * <p>The numbers come from Personality's public classes ({@code PersonalityCapabilities}, {@code MaidStatsStore}). The
 * words come from its package-private {@code ai.MaidPromptTextsEn} (trait name, description, speech style; one sentence
 * per feeling and band of 20), read by reflection; {@link #whyNot()} checks they're all there, so a Personality update
 * that moves them turns this part off with a log line instead of failing. The traits are picked as Personality's
 * {@code AIChatPromptManager.compose} does: the first roll, or the second if the first is none, and the second as a
 * secondary trait when both are set and differ.
 */
public final class PersonalityContext {
    public static final String MOD_ID = "touhou_little_maid_personality";
    static final String TEXTS = "cn.blockforge.touhou_little_maid_personality.ai.MaidPromptTextsEn";

    private static Method name, desc, style, stage;
    private static String[] dimensions;

    private PersonalityContext() {}

    /** Null when Personality's texts can be read, otherwise why not (then the Personality context stays off). */
    @Nullable
    public static synchronized String whyNot() {
        try {
            Class<?> texts = Class.forName(TEXTS);
            name = open(texts.getDeclaredMethod("name", int.class));
            desc = open(texts.getDeclaredMethod("desc", int.class));
            style = open(texts.getDeclaredMethod("style", int.class));
            stage = open(texts.getDeclaredMethod("stage", int.class, int.class));
            Field f = texts.getDeclaredField("DIMENSION_NAMES");
            f.setAccessible(true);
            dimensions = (String[]) f.get(null);
            if (dimensions.length != 5) return "Personality has " + dimensions.length + " feelings, not 5";
            name.invoke(null, 0);
            stage.invoke(null, 0, 0);
            return null;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            name = null;
            return "Personality's prompt texts not found (" + e + ")";
        }
    }

    private static Method open(Method m) {
        m.setAccessible(true);
        return m;
    }

    private static String text(Method m, Object... args) {
        try {
            Object o = m.invoke(null, args);
            return o == null ? "" : o.toString().strip();
        } catch (ReflectiveOperationException e) {
            return "";
        }
    }

    /** "Kuudere: <description> Speech: <style>", with a secondary trait if she has one; "none" without traits. */
    static String traits(EntityMaid maid) {
        if (name == null) return "unknown";
        IPersonalityData data = PersonalityCapabilities.of(maid).orElse(null);
        if (data == null) return "unknown";
        int first = data.getFirstRoll(), second = data.getSecondRoll();
        int p1 = first > 0 ? first : (second > 0 ? second : 0);
        int p2 = first > 0 && second > 0 && second != first ? second : 0;
        if (p1 <= 0) return "none";
        StringBuilder b = new StringBuilder();
        b.append(text(name, p1)).append(": ").append(sentence(text(desc, p1))).append(" Speech: ").append(sentence(text(style, p1)));
        if (p2 > 0) b.append(" Secondary trait, where it doesn't clash: ").append(text(name, p2)).append(": ").append(sentence(text(desc, p2)));
        return b.toString();
    }

    /** "Closeness 61: She clings to you, ..." for all five, 0 to 100. */
    static String feelings(EntityMaid maid) {
        if (name == null) return "unknown";
        MaidStats stats = MaidStatsStore.get(maid);
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < 5; i++) {
            int v = stats.get(i);
            if (i > 0) b.append(' ');
            b.append(dimensions[i]).append(' ').append(v).append(": ").append(sentence(text(stage, i, band(v))));
        }
        return b.toString();
    }

    /** Personality's bands: 0-19, 20-39, 40-59, 60-79, 80 and up. */
    static int band(int value) {
        return Math.max(0, Math.min(4, value / 20));
    }

    private static String sentence(String s) {
        s = s.strip();
        return s.isEmpty() || ".!?…".indexOf(s.charAt(s.length() - 1)) >= 0 ? s : s + ".";
    }

    /** For the self-test. */
    public static String traitsFor(EntityMaid maid) {
        return traits(maid);
    }

    /** For the self-test. */
    public static String feelingsFor(EntityMaid maid) {
        return feelings(maid);
    }
}
