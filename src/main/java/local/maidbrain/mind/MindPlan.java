package local.maidbrain.mind;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import local.maidbrain.journal.Journal;
import local.maidbrain.net.Payloads.MindNode;
import local.maidbrain.world.Errand;
import local.maidbrain.world.ErrandTickets;
import local.maidbrain.world.Errands;
import local.maidbrain.world.Places;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.level.ChunkPos;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The Mind tab's Plan (0.13.0): her errand and those waiting, as rows (a tree, so plans with branches need no new
 * format): each errand with its steps, done, now, to come or skipped, the one she's on with its progress, and the raw
 * state behind each for Details.
 */
public final class MindPlan {
    private MindPlan() {}

    public static List<MindNode> rows(EntityMaid maid) {
        Errand current = Errands.get(maid);
        if (current == null) {
            String doing = maid.getBrain().getActiveNonCoreActivity().map(a -> a.getName()).orElse("idle");
            MindNode none = new MindNode("info", "none", "No errand now", maid.isHomeModeEnable() ? "keeping her home area" : "following you",
                    "activity " + doing, List.of());
            String routine = local.maidbrain.routines.Runner.describe(maid); // 0.17.0: her routine task between runs or outside her shift
            return routine == null ? List.of(none) : List.of(none, new MindNode("info", "waiting", routine, "", "routine task", List.of()));
        }
        List<Errand> queue = Errands.queue(maid);
        List<MindNode> out = new ArrayList<>();
        out.add(errand(maid, current, true, 0, !queue.isEmpty()));
        for (int i = 0; i < queue.size(); i++) out.add(errand(maid, queue.get(i), false, i + 1, i + 1 < queue.size()));
        return out;
    }

    /** "Asked at 14:02: “...”": the request her current errand came from, or "". */
    public static String asked(EntityMaid maid) {
        Errand e = Errands.get(maid);
        if (e == null || e.asked.isEmpty()) return "";
        return "Asked" + (e.askedAt == 0 ? "" : " at " + Journal.clock(e.askedAt)) + ": “" + e.asked + "”";
    }

    /** What's behind it, for Details: her brain, her loaded area. */
    public static List<String> facts(EntityMaid maid) {
        List<String> out = new ArrayList<>();
        var brain = maid.getBrain();
        String activity = brain.getActiveNonCoreActivity().map(a -> a.getName()).orElse("none");
        String walk = brain.getMemory(MemoryModuleType.WALK_TARGET).map(w -> pos(w.getTarget().currentBlockPosition())).orElse("none");
        String path = brain.getMemory(MemoryModuleType.PATH).map(p -> p.getNodeCount() + " nodes").orElse("none");
        out.add("Brain: activity " + activity + " · walk target " + walk + " · path " + path);
        if (maid.level() instanceof ServerLevel level) {
            ErrandTickets.Area a = ErrandTickets.get(level.getServer()).of(maid.getUUID());
            if (a != null) {
                ChunkPos c = new ChunkPos(a.chunk());
                out.add("Loaded area: 3×3 chunks around " + c.x + ", " + c.z + " (" + a.dim().replace("minecraft:", "") + "), moving with her");
            }
        }
        if (Errands.get(maid) != null) out.add("While on an errand: no following, no home area, TLM's teleport to you held");
        out.add(maid.isHomeModeEnable() ? "Home mode: on" : "Home mode: off (following)");
        return out;
    }

    static MindNode errand(EntityMaid maid, Errand e, boolean now, int place, boolean another) {
        String text = cap(Errands.summary(e));
        String note = now ? "now" : ordinal(place) + " in line";
        if (local.maidbrain.routines.Runner.isRoutine(e)) { // 0.17.0: "Routine: Morning harvest (her task)", where she is in it
            local.maidbrain.routines.Runner.Run r = local.maidbrain.routines.Runner.run(maid, e);
            if (r != null) {
                text = "Routine: " + r.name + (r.task ? " (her task)" : " (once)");
                local.maidbrain.routine.Program p = r.program();
                String where = p == null ? "" : local.maidbrain.routine.Interp.where(p, r.st);
                if (now && !where.isEmpty()) note = where;
            }
        }
        String raw = e.kind + (e.callId.isEmpty() ? "" : " · " + e.callId) + (now ? " · started " + clockOf(maid, e.started) : " · waiting")
                + (!now && !e.asked.isEmpty() ? " · asked: “" + e.asked + "”" : "");
        // what's skipped when another errand waits: coming back (RETURN last), or with to_master all from coming to her master on
        int tail = -1;
        if (e.toMaster) {
            for (int j = 0; j < e.steps.size() && tail < 0; j++) if (e.steps.get(j).type() == Errand.Type.GO_TO_MASTER) tail = j;
        } else if (!e.steps.isEmpty() && e.steps.getLast().type() == Errand.Type.RETURN) {
            tail = e.steps.size() - 1;
        }
        List<MindNode> steps = new ArrayList<>();
        for (int i = 0; i < e.steps.size(); i++) {
            Errand.Step s = e.steps.get(i);
            String state = !now ? "todo" : i < e.index ? "done" : i == e.index ? "now" : "todo";
            if (another && tail >= 0 && i >= tail && !state.equals("done")) state = "skipped";
            steps.add(step(maid, e, s, i, state));
        }
        return new MindNode("errand", now ? "now" : "waiting", text, note, raw, steps);
    }

    static MindNode step(EntityMaid maid, Errand e, Errand.Step s, int i, String state) {
        boolean now = state.equals("now");
        String text, note = "";
        switch (s.type()) {
            case GO_TO -> {
                text = "walk to " + s.label();
                if (!state.equals("done") && s.pos() != null && s.dim() != null) {
                    note = Places.whereFrom(new Places.Place(s.label(), s.dim(), s.pos(), "", "", 0), maid.level().dimension().location().toString(), maid.blockPosition())
                            + (now ? " to go" : "");
                }
            }
            case GO_TO_MASTER -> text = "walk to you";
            case GIVE -> text = "hand " + (s.label().isEmpty() ? "it" : s.label()) + " over";
            case WAIT -> {
                text = "stay at " + s.label();
                note = now && s.until() > 0 ? "until " + clockOf(maid, s.until()) : s.count() > 0 ? "for " + s.count() + " h" : "";
            }
            case RETURN -> text = e.homeMode ? "go back home" : "come back to you";
            case TAKE -> text = "take " + items(s) + " from the containers at " + s.label();
            case STORE -> text = "put " + items(s) + " into the containers at " + s.label();
            case LOOK -> text = "look into the containers at " + s.label();
            case ACCOMPANY -> {
                text = "stay near you";
                note = now && s.until() > 0 ? "until " + clockOf(maid, s.until()) : s.count() > 0 ? "for " + s.count() + " h" : "";
            }
            case FOLLOW -> text = "follow you from now on";
            case LOOK_AROUND -> {
                text = "look around";
                if (now) note = ordinal(Math.min(4, Errands.lookPhase(e) + 1)) + " of 4 quarter turns";
            }
            case RECOVER -> {
                text = s.pos() != null ? "recover at " + s.label() : "your master".equals(s.label()) ? "recover near you" : "recover where she ran to";
                note = now && s.until() > 0 ? "until healthy, at most until " + clockOf(maid, s.until()) : "at most " + s.count() + " min";
            }
            case SIT -> {
                text = "go back to where she sat and sit down";
                if (now) note = e.sitWaiting() ? "waiting: danger there" : s.pos() != null ? Math.round(Math.sqrt(maid.blockPosition().distSqr(s.pos()))) + " blocks to go" : "";
            }
            case FLEE -> {
                text = "run away from the danger";
                if (now && s.pos() != null) note = "hop " + s.count() + ", to " + s.pos().getX() + ", " + s.pos().getY() + ", " + s.pos().getZ();
            }
            default -> text = s.type().name().toLowerCase(Locale.ROOT).replace('_', ' ');
        }
        if (state.equals("skipped")) note = "skipped: going straight on";
        if (now && (s.type() == Errand.Type.TAKE || s.type() == Errand.Type.STORE || s.type() == Errand.Type.LOOK)) {
            String d = Errands.doingNow(maid);
            if (d != null) note = d;
        }
        StringBuilder raw = new StringBuilder(s.type().name());
        if (s.dim() != null) raw.append(" · ").append(s.dim());
        if (s.pos() != null) raw.append(" · ").append(pos(s.pos()));
        if (s.until() > 0) raw.append(" · until ").append(s.until());
        if (!s.items().isEmpty()) raw.append(" · ").append(s.items().size()).append(" kinds");
        if (now) raw.append(" · ").append(Errands.walkState(e)).append(" · for ").append((maid.level().getGameTime() - e.stepStarted) / 20).append(" s");
        if (state.equals("skipped")) raw.append(" · skip: queue not empty");
        return new MindNode("step", state, text, note, raw.toString(), List.of());
    }

    static String items(Errand.Step s) {
        if (s.items().isEmpty()) return s.item().isEmpty() ? "things" : s.item();
        List<String> out = new ArrayList<>();
        for (Errand.Item x : s.items()) out.add(x.describe());
        return String.join(", ", out);
    }

    static String clockOf(EntityMaid maid, long gameTime) {
        return Journal.clock(maid.level().getDayTime() + (gameTime - maid.level().getGameTime()));
    }

    static String pos(BlockPos p) {
        return p.getX() + " " + p.getY() + " " + p.getZ();
    }

    static String cap(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    static String ordinal(int n) {
        return n + (n % 100 >= 11 && n % 100 <= 13 ? "th" : switch (n % 10) {
            case 1 -> "st";
            case 2 -> "nd";
            case 3 -> "rd";
            default -> "th";
        });
    }
}
