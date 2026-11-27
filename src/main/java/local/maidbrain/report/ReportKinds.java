package local.maidbrain.report;

import java.util.Set;

/**
 * 0.21.4: which reports are alarms (something wrong, or something to act on) and which are news (an errand done, a
 * routine's report). Her master's screen marks alarms with ⚠ and news with ✉, so the warning sign means something.
 */
public final class ReportKinds {
    /** Hurt, hungry, a threat or hazard seen, a death, an errand or routine that failed or stopped, her fleeing. */
    static final Set<String> ALARMS = Set.of("hurt_half", "hurt_quarter", "no_food", "threat", "hazard", "death", "tombstone",
            "errand_failed", "routine_stopped", "safety", ToolMarkup.KIND);

    private ReportKinds() {}

    /** An alarm; anything else (errands arrived, done or called off, routine reports, favorability, shift over) is news. */
    public static boolean alarm(String kind) {
        return kind != null && ALARMS.contains(kind);
    }

    /** "⚠" for an alarm, "✉" for news. */
    public static String glyph(String kind) {
        return alarm(kind) ? "⚠" : "✉";
    }
}
