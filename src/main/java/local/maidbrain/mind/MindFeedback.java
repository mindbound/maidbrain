package local.maidbrain.mind;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import local.maidbrain.MaidBrain;
import local.maidbrain.MaidBrainConfig;
import local.maidbrain.journal.Journal;
import local.maidbrain.net.Payloads;
import local.maidbrain.outcomes.Outcomes;
import local.maidbrain.routines.Runner;
import local.maidbrain.world.Errand;
import local.maidbrain.world.Errands;
import local.maidbrain.world.WorldTools;

/**
 * 0.25.1, roadmap step 12 phase 1's last part: her master's word on what she did, from the Mind tab (the design in the
 * roadmap tab "Her own initiative": good, bad or stop on an outcome, with an optional note, stored with the outcome).
 * <ul>
 *   <li>{@link #mark}: an outcome in her trace marked good or bad: a feedback line in her outcome log (for the sleep pass
 *   later), a line in her journal (so she knows now: the user's choice, 2026-12-02), a mark in her trace;</li>
 *   <li>{@link #stop}: what she's doing stops: her errand and those waiting (reported, "her master stopped her"), her
 *   routine for good (her task Idle, the user's choice); then she comes to her master or goes back to her usual ways.
 *   Every stop is also feedback: a line with verdict stop on what she was doing.</li>
 * </ul>
 */
public final class MindFeedback {
    private MindFeedback() {}

    /**
     * Marks the outcome of her trace event {@code seq} good or bad, with her master's {@code note} (may be empty). What
     * came of it: "marked", or why not ("gone": the event is no longer kept; "nothing to mark"; "no such verdict").
     */
    public static String mark(EntityMaid maid, long seq, String verdict, String note) {
        if (!verdict.equals("good") && !verdict.equals("bad")) return "no such verdict";
        Payloads.MindEvent e = MindTrace.event(maid.getUUID(), seq);
        if (e == null) return "gone";
        if (e.outcome().isEmpty() || e.kind().equals("mark")) return "nothing to mark";
        String n = note == null ? "" : note.strip().replace('\n', ' ');
        if (n.length() > Payloads.MindMark.MAX_NOTE) n = n.substring(0, Payloads.MindMark.MAX_NOTE);
        String what = e.kind().equals("routine") && !e.note().isEmpty() ? "the routine \"" + e.note() + "\": " + e.text() : e.text();
        Outcomes.feedback(maid, e.outcome(), what, verdict, n);
        if (MaidBrainConfig.JOURNAL.get()) Journal.add(maid, "told", Journal.SENSOR, journal(Errands.masterName(maid), e, verdict, n), verdict.equals("bad") ? 3 : 2, false);
        MindTrace.mark(maid, e.flow(), e.outcome(), verdict, what, n);
        MaidBrain.LOG.info("Maid Brain: {}'s master marked {} {}", maid.getName().getString(), e.outcome(), verdict);
        return "marked";
    }

    /**
     * Her journal's words for a mark (0.25.2: the outcome no longer in quotes around quotes): "Bob marked it good: in the
     * routine "Harvest Time", store all Wheat at bunker: done. Bob said: "Good work!"".
     */
    static String journal(String master, Payloads.MindEvent e, String verdict, String note) {
        String what = e.text();
        if (e.kind().equals("routine") && !e.note().isEmpty()) {
            what = what.startsWith("end: ") ? "the whole run of the routine \"" + e.note() + "\": " + what.substring(5) : "in the routine \"" + e.note() + "\", " + what;
        }
        if (what.endsWith(".")) what = what.substring(0, what.length() - 1);
        return master + " marked it " + verdict + ": " + what + (note.isEmpty() ? "" : ". " + master + " said: \"" + note + "\"");
    }

    /**
     * Stops what she's doing; {@code then}: "come" (she comes to her master) or "usual" (her usual ways). What came of
     * it: "stopped", "nothing to stop", or "no such fallback".
     */
    public static String stop(EntityMaid maid, String then) {
        if (!then.equals("come") && !then.equals("usual")) return "no such fallback";
        Errand cur = Errands.get(maid);
        boolean task = Runner.onTask(maid) || Runner.isTask(cur);
        String after = then.equals("come") ? "then she came to you" : "then back to her usual ways";
        if (cur == null && !task) {
            MindTrace.mark(maid, 0, "", "stop", "nothing to stop", "she wasn't doing anything");
            return "nothing to stop";
        }
        String id = cur == null ? "" : Outcomes.idOf(maid, cur);
        String what = cur == null ? "her routine \"" + Runner.taskRoutineNow(maid) + "\" (between runs)" : Errands.doingNow(maid) + " (" + Errands.summary(cur) + ")";
        Outcomes.endBy(maid, "master", "mind_stop");
        String routine = Runner.stopByMaster(maid, () -> Errands.stopByMaster(maid, new Errands.Why("mind_stop")));
        if (cur == null && MaidBrainConfig.JOURNAL.get()) // no errand, so no report: her journal hears of it here
            Journal.add(maid, "happened", Journal.SENSOR, Errands.masterName(maid) + " stopped her routine \"" + routine + "\" for good", 3, false);
        if (!id.isEmpty()) Outcomes.feedback(maid, id, what, "stop", after);
        String came = "";
        if (then.equals("come")) came = WorldTools.comeHere(maid, "", 0);
        boolean coming = came.isEmpty() || came.startsWith("You're coming") || came.startsWith("You're already following");
        MindTrace.mark(maid, 0, id, "stop", what, coming ? after : after + "; she couldn't come: " + came);
        MaidBrain.LOG.info("Maid Brain: {}'s master stopped her: {}; {}", maid.getName().getString(), what, after);
        return "stopped";
    }
}
