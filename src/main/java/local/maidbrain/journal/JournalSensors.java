package local.maidbrain.journal;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import local.maidbrain.MaidBrain;
import local.maidbrain.MaidBrainConfig;
import net.minecraft.network.chat.Component;

import java.util.Map;

/**
 * Maid Brain's sensors in her journal: what she reports, she also writes down, in the reports' fixed text, where she
 * is; errands too (arrived, done, failed, stopped). Not "shift over" (her diary covers the day). What she isn't set to report (maidbrain-common.toml, reports), she
 * doesn't journal either.
 */
public final class JournalSensors {
    /** Report kind → journal kind and importance. */
    private static final Map<String, Object[]> KINDS = Map.ofEntries(
            Map.entry("hurt_half", new Object[]{"happened", 3}),
            Map.entry("hurt_quarter", new Object[]{"happened", 4}),
            Map.entry("no_food", new Object[]{"happened", 2}),
            Map.entry("threat", new Object[]{"saw", 3}),
            Map.entry("hazard", new Object[]{"saw", 4}),
            Map.entry("death", new Object[]{"happened", 5}),
            Map.entry("tombstone", new Object[]{"happened", 4}),
            Map.entry("favorability", new Object[]{"felt", 3}),
            Map.entry("errand_arrived", new Object[]{"happened", 1}),
            Map.entry("errand_done", new Object[]{"happened", 2}),
            Map.entry("errand_failed", new Object[]{"happened", 3}),
            Map.entry("errand_cancelled", new Object[]{"happened", 2}),
            Map.entry("safety", new Object[]{"happened", 4}),
            Map.entry("routine_report", new Object[]{"happened", 2}),
            Map.entry("routine_stopped", new Object[]{"happened", 3}),
            Map.entry("routine_changed", new Object[]{"happened", 2}),
            Map.entry("welcome", new Object[]{"happened", 1})); // 0.26.9: her master came back

    private JournalSensors() {}

    public static void onReport(EntityMaid maid, String kind, Component text) {
        if (!MaidBrainConfig.JOURNAL.get() || !MaidBrainConfig.JOURNAL_SENSORS.get()) return;
        Object[] k = KINDS.get(kind);
        if (k == null) return;
        try {
            Journal.add(maid, (String) k[0], Journal.SENSOR, text.getString(), (Integer) k[1], true);
        } catch (RuntimeException e) {
            MaidBrain.LOG.warn("Maid Brain: couldn't write a report into {}'s journal", maid.getName().getString(), e);
        }
    }
}
