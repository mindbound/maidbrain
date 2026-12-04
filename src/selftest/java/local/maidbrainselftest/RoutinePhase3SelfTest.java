package local.maidbrainselftest;

import static local.maidbrainselftest.ErrandSelfTest.level;
import static local.maidbrainselftest.ErrandSelfTest.owner;
import static local.maidbrainselftest.ErrandSelfTest.server;
import static local.maidbrainselftest.SelfTest.check;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import local.maidbrain.outcomes.OutcomeFiles;
import local.maidbrain.routine.Checker;
import local.maidbrain.routine.Diff;
import local.maidbrain.routine.Grid;
import local.maidbrain.routine.Interp;
import local.maidbrain.routine.Layout;
import local.maidbrain.routine.Problem;
import local.maidbrain.routine.Program;
import local.maidbrain.routine.ProgramJson;
import local.maidbrain.routine.Render;
import local.maidbrain.routine.Spec;
import local.maidbrain.routines.GameWorld;
import local.maidbrain.routines.RoutineStore;
import local.maidbrain.routines.RoutineTools;
import local.maidbrain.routines.Runner;
import local.maidbrain.world.Errands;
import local.maidbrain.world.Places;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * 0.26.0, routines phase 3's first part (Planner's spec planner/routines-phase3-spec.md, the user's go 2026-12-03): a
 * Try block, why the last step failed, a routine's notes, the belief sensors, Work as with an until (on an Until piece of
 * its own, the user's choice A). First the language without a world (reading and writing, the checks, the grid and its
 * layout, the interpreter on a made-up world), then in the world on Aya (script U's).
 */
final class RoutinePhase3SelfTest {
    private RoutinePhase3SelfTest() {}

    // ---- the language, no world ----------------------------------------------------------------------------------

    /** A made-up world for the interpreter: her memory of places as fixed numbers. */
    static final class FakeEnv implements Interp.Env {
        double ripe = 3, crops = 12, seenAgo = 0.03, room = 128, lookedAgo = 2;
        boolean known = true;

        public double inBag(String item) { return 0; }
        public double inContainers(String item, String place) { return 0; }
        public double hostilesInSight() { return 0; }
        public double health() { return 20; }
        public double food() { return 0; }
        public double time() { return 8; }
        public boolean raining() { return false; }
        public String season() { return "Autumn"; }
        public boolean masterNear() { return false; }
        public double favorability() { return 3; }
        public boolean containersKnown(String place) { return known; }
        public double lookedInAgo(String place) { return lookedAgo; }
        public double roomAt(String item, String place) { return room; }
        public double ripeAt(String place) { return ripe; }
        public double cropsAt(String place) { return crops; }
        public double cropsSeenAgo(String place) { return seenAgo; }
    }

    static Program read(String json) {
        ProgramJson.Read r = ProgramJson.read(json);
        if (r.program() == null || r.problems().stream().anyMatch(Problem::error)) throw new IllegalStateException("can't read: " + r.problems());
        return r.program();
    }

    /** Runs a routine on the made-up world: each action ends as {@code ends} says (by its Render line: null worked, else the failure's key); what happened, a line each. */
    static List<String> trace(Program p, Interp.Env env, java.util.function.Function<String, String> ends) {
        Interp.State st = Interp.State.start();
        List<String> out = new ArrayList<>();
        for (int i = 0; i < 400; i++) {
            st.values = 0;
            Interp.Next n = Interp.next(p, st, env);
            String caught = st.caught;
            st.caught = null;
            if (caught != null) out.add("caught by " + caught + " (" + st.lastWhy + ")");
            switch (n) {
                case Interp.Action a -> {
                    String line = Render.step(a.step());
                    String key = ends.apply(line);
                    out.add(line + (key == null ? "" : " FAILED " + key));
                    Interp.actionEnded(st, key == null, key == null ? null : "it failed", key);
                }
                case Interp.Say s -> out.add((s.report() ? "report " : "note ") + s.text() + (s.value() == null ? "" : " = " + s.value()));
                case Interp.Passed ps -> out.add("passed " + Render.step(ps.step()) + ": " + ps.why());
                case Interp.PlaceStep ps -> out.add("place " + ps.name());
                case Interp.Done d -> {
                    out.add(d.stopped() ? "stopped" : "done");
                    return out;
                }
                case Interp.Failed f -> {
                    out.add("failed: " + f.why());
                    return out;
                }
                case Interp.Later l -> {}
            }
        }
        out.add("(no end)");
        return out;
    }

    static List<String> lines(List<Problem> ps, boolean errors) {
        return ps.stream().filter(p -> p.error() == errors).map(Problem::line).toList();
    }

    /** A lookup for the checks: two places, Wheat, Farm. */
    static final Checker.Lookup LOOKUP = new Checker.Lookup() {
        public String place(String name) {
            return name.equalsIgnoreCase("Field") || name.equalsIgnoreCase("bunker") || name.equalsIgnoreCase("storage room") ? name : null;
        }

        public List<String> places() { return List.of("Field", "bunker", "storage room"); }
        public boolean item(String name) { return name.equalsIgnoreCase("Wheat") || name.equalsIgnoreCase("Wheat Seeds"); }
        public String task(String name) { return name.equalsIgnoreCase("Farm") ? "Farm" : null; }
        public List<String> tasks() { return List.of("Farm"); }
        public String taskProblem(String task) { return null; }
        public boolean containersKnown(String place) { return true; }
        public boolean seenAt(String item, String place) { return true; }
        public int grid() { return 9; }
        public int itemClass(String name) { return name.equals("#c:seeds") ? 5 : name.equals("#c:empty") ? 0 : -1; } // 0.26.2
        public List<String> itemClasses() { return List.of("#c:seeds", "#c:crops", "#c:empty"); }
    };

    /** Planner's example (section 9): the lead's Harvest Time, guarded. */
    static final String GUARDED = """
            {"routine": "Harvest Time, guarded",
             "notes": {"achieves": "The Field's ripe Wheat is in the bunker, and the seeds she borrowed are back.",
                       "applies_when": {">=": [{"ripe_at": "Field"}, 1]},
                       "assumes": ["the storage room holds Wheat Seeds"],
                       "from": {"by": "master"}},
             "steps": [
              {"do": "try",
               "steps": [{"do": "take", "items": {"item": "Wheat Seeds", "count": 16}, "place": "storage room"}],
               "else":  [{"do": "report", "text": "No seeds to borrow; harvesting without", "value": {"last_step_why": []}}]},
              {"do": "go_to", "place": "Field"},
              {"do": "work_as", "task": "Farm", "hours": 0.5, "until": {"=": [{"ripe_at": "Field"}, 0]}},
              {"do": "try",
               "steps": [{"do": "store", "items": {"item": "Wheat", "count": "all"}, "place": "bunker"}],
               "else":  [{"do": "if", "when": {"=": [{"last_step_why": []}, "no_room"]},
                          "then": [{"do": "store", "items": {"item": "Wheat", "count": "all"}, "place": "storage room"}],
                          "else": [{"do": "report", "text": "Couldn't store the Wheat", "value": {"last_step_why": []}}]}]},
              {"do": "store", "items": {"item": "taken"}, "place": "storage room"}]}""";

    static void pure() {
        // reading and writing
        Program g = read(GUARDED);
        List<Problem> ps = Checker.check(g, LOOKUP);
        check("phase 3: Planner's example (section 9) reads and checks with no errors", lines(ps, true).isEmpty(), lines(ps, true));
        String once = ProgramJson.write(g);
        String twice = ProgramJson.write(read(once));
        check("phase 3: ... and comes out of writing and reading again the same (notes, try, else, until)", once.equals(twice)
                && once.contains("\"notes\"") && once.contains("\"applies_when\"") && once.contains("\"do\": \"try\"") && once.contains("\"until\""), once);
        check("phase 3: notes kept: achieves, applies_when, assumes, from", g.notes != null && g.notes.achieves.startsWith("The Field's") && g.notes.appliesWhen != null
                && g.notes.assumes.size() == 1 && "master".equals(g.notes.fromBy), g.notes);
        check("phase 3: the lines read try, else and until", Render.lines(g).equals(List.of(
                "try", "  take 16 Wheat Seeds from storage room", "else", "  report \"No seeds to borrow; harvesting without\" with last_step_why()",
                "go to Field", "work as Farm until ripe_at(\"Field\") = 0 (at most ½ h)", "try", "  store all Wheat at bunker", "else",
                "  if last_step_why() = \"no_room\"", "    store all Wheat at storage room", "  else", "    report \"Couldn't store the Wheat\" with last_step_why()",
                "store what she took at storage room")), Render.lines(g));
        check("phase 3: pieces: a Try and its Else count, the Until piece counts, the notes don't", g.pieces() == piecesOf(g), g.pieces() + " vs " + piecesOf(g));

        // the notes' form
        List<String> bad = ProgramJson.read("""
                {"routine": "n", "notes": {"achieves": 3, "applies_whan": true, "assumes": "x", "from": {"by": "bob", "who": "me"},
                 "at": [0, 0]}, "steps": [{"do": "look_around"}]}""").problems().stream().map(Problem::line).toList();
        check("phase 3: notes: achieves is text, an unknown key (did you mean), assumes a list, from.by one of three, an unknown part of from, no cells",
                bad.size() == 6 && bad.stream().anyMatch(l -> l.contains("achieves is text")) && bad.stream().anyMatch(l -> l.contains("did you mean applies_when"))
                        && bad.stream().anyMatch(l -> l.contains("assumes is a list")) && bad.stream().anyMatch(l -> l.contains("by is master, maid or planner"))
                        && bad.stream().anyMatch(l -> l.contains("unknown part \"who\" of from")) && bad.stream().anyMatch(l -> l.contains("notes have no place in the grid")), bad);
        List<String> notAt = ProgramJson.read("""
                {"routine": "n", "notes": {"applies_when": {"value": true, "at": [1, 1]}}, "steps": [{"do": "look_around"}]}""").problems().stream().map(Problem::line).toList();
        check("phase 3: notes: a cell inside applies_when is an error", notAt.stream().anyMatch(l -> l.contains("notes have no place in the grid")), notAt);

        // the checks (section 6)
        Program c = read("""
                {"routine": "checks", "notes": {"applies_when": {"and": [{">=": [{"ripe_at": "Feild"}, 1]}, {"last_step_worked": []}]}, "achieves": "%s"},
                 "steps": [
                  {"do": "if", "when": {"last_step_worked": []}, "then": [{"do": "look_around"}]},
                  {"do": "try", "steps": [{"do": "note", "text": "nothing to fail"}]},
                  {"do": "go_to", "place": "Field"},
                  {"do": "if", "when": {"=": [{"last_step_why": []}, "no_rom"]}, "then": [{"do": "look_around"}]},
                  {"do": "work_as", "task": "Farm", "hours": 0.5, "until": true},
                  {"do": "work_as", "task": "Farm", "hours": 0.5, "until": {"last_step_worked": []}},
                  {"do": "if", "when": {"<": [{"room_at": ["all", "bunker"]}, 5]}, "then": [{"do": "look_around"}]},
                  {"do": "if", "when": {">": [{"crops_seen_ago": "Nowhere"}, 1]}, "then": [{"do": "look_around"}]},
                  {"do": "try", "steps": [{"do": "look_around"}], "else": []}]}""".formatted("x".repeat(401)));
        List<Problem> cp = Checker.check(c, LOOKUP);
        List<String> errs = lines(cp, true), warns = lines(cp, false);
        check("phase 3 checks: errors: achieves past 400, room_at with all, a belief sensor's place that isn't there",
                errs.size() == 3 && errs.stream().anyMatch(l -> l.contains("notes › achieves") && l.contains("longer than 400"))
                        && errs.stream().anyMatch(l -> l.contains("\"all\""))
                        && errs.stream().anyMatch(l -> l.contains("\"Nowhere\" isn't one of your household's places")), errs);
        check("phase 3 checks: warnings: no step before the first, nothing in a Try can fail, a reason that's no key (did you mean),"
                        + " until never changes, until reads the step before, applies_when's place (a warning in notes) and its last step, an empty else",
                warns.stream().anyMatch(l -> l.startsWith("steps 1 › when") && l.contains("no step has ended yet"))
                        && warns.stream().anyMatch(l -> l.contains("nothing in it can fail"))
                        && warns.stream().anyMatch(l -> l.contains("never true") && l.contains("did you mean no_room"))
                        && warns.stream().anyMatch(l -> l.startsWith("steps 5 › until") && l.contains("never changes"))
                        && warns.stream().anyMatch(l -> l.startsWith("steps 6 › until") && l.contains("reads the step before"))
                        && warns.stream().anyMatch(l -> l.contains("notes › applies_when") && l.contains("\"Feild\" isn't one of your household's places"))
                        && warns.stream().anyMatch(l -> l.contains("notes › applies_when") && l.contains("reads the step before"))
                        && warns.stream().anyMatch(l -> l.contains("else is empty")), warns);
        List<String> needs = lines(Checker.check(read("""
                {"routine": "t", "steps": [{"do": "try", "else": [{"do": "look_around"}]}, {"do": "work_as", "task": "Farm", "hours": 1, "until": 4}]}"""), LOOKUP), true);
        check("phase 3 checks: a Try needs its steps; until is true or false", needs.stream().anyMatch(l -> l.contains("try needs its steps"))
                && needs.stream().anyMatch(l -> l.contains("until") && l.contains("true or false")), needs);

        // the grid: laid out, read back from the grid, the same routine
        Program laid = read(GUARDED);
        boolean fits9 = Layout.fit(laid, 9);
        boolean fits = fits9 || Layout.fit(laid, 30);
        SelfTest.LOG.info("[SELFTEST] phase 3: Planner's example laid out {} × {} ({} her 9 × 9 grid)", Layout.size(laid)[0], Layout.size(laid)[1], fits9 ? "fits" : "too big for");
        Grid grid = Grid.of(laid);
        Grid.Read back = grid.read(laid.name);
        back.program().notes = laid.notes;
        check("phase 3 grid: Planner's example is laid out, with Try, Else and Until pieces", fits
                && grid.cells.values().stream().filter(q -> q.type.equals(Grid.UNTIL)).count() == 1
                && grid.cells.values().stream().filter(q -> q.type.equals(Grid.ELSE)).count() == 3
                && grid.cells.values().stream().filter(q -> q.type.equals(Grid.STEP) && q.name.equals("try")).count() == 2, Layout.size(laid)[0] + " × " + Layout.size(laid)[1]);
        check("phase 3 grid: ... and reads back from the grid as the same routine, with no problems", back.problems().isEmpty() && back.unreached().isEmpty()
                && ProgramJson.stepsOnly(back.program()).equals(ProgramJson.stepsOnly(g)), back.problems() + "\n" + ProgramJson.stepsOnly(back.program()));
        check("phase 3 grid: the steps alone (steps_hash's text) don't change with the layout or the notes", ProgramJson.stepsOnly(laid).equals(ProgramJson.stepsOnly(g)),
                ProgramJson.stepsOnly(laid));
        Grid stray = Grid.of(laid);
        long untilKey = stray.cells.entrySet().stream().filter(en -> en.getValue().type.equals(Grid.UNTIL)).findFirst().orElseThrow().getKey();
        Grid.Piece until = stray.cells.remove(untilKey);
        stray.put(20, 20, until);
        stray.put(19, 20, stepPiece("look_around"));
        Grid.Piece start = stray.cells.values().stream().filter(q -> q.type.equals(Grid.START)).findFirst().orElseThrow();
        List<String> strayProblems = stray.read("x").problems().stream().map(Problem::message).toList();
        check("phase 3 grid: an Until away from a Work as isn't reached (and a Work as without it has no until)", start != null
                && strayProblems.stream().anyMatch(m -> m.contains("not reached")), strayProblems);
        String fromGrid = ProgramJson.write(read(ProgramJson.write(laid)));
        check("phase 3 grid: the Until piece's cell is in the JSON (until_at) and read back", fromGrid.contains("\"until_at\"") && read(fromGrid).allSteps().stream()
                .anyMatch(s -> s.untilAt != null), fromGrid);

        // the interpreter
        FakeEnv env = new FakeEnv();
        List<String> t1 = trace(read("""
                {"routine": "t1", "steps": [
                  {"do": "try", "steps": [{"do": "go_to", "place": "nowhere"}, {"do": "note", "text": "never"}],
                   "else": [{"do": "report", "text": "why", "value": {"last_step_why": []}}]},
                  {"do": "if", "when": {"last_step_worked": []}, "then": [{"do": "note", "text": "worked"}], "else": [{"do": "note", "text": "still false"}]},
                  {"do": "look_around"},
                  {"do": "report", "text": "after", "value": {"last_step_why": []}}]}"""), env, l -> l.equals("go to nowhere") ? "no_way" : null);
        check("phase 3 interp: a Try takes a failed step: the rest of its steps left, its else run, the run goes on; last_step_worked stays false, last_step_why gives the key, \"\" once a step worked",
                t1.equals(List.of("go to nowhere FAILED no_way", "caught by try (no_way)", "report why = no_way", "note still false", "look around", "report after = ", "done")), t1);
        List<String> t2 = trace(read("""
                {"routine": "t2", "steps": [
                  {"do": "try", "steps": [{"do": "take", "items": {"item": "Wheat", "count": 1}, "place": "bunker"},
                     {"do": "if", "when": {"=": [{"last_step_why": []}, "bag_full"]}, "then": [{"do": "note", "text": "if took it"}]},
                     {"do": "go_to", "place": "Field"}],
                   "else": [{"do": "note", "text": "else"}]}]}"""), env, l -> l.startsWith("take") ? "bag_full" : null);
        check("phase 3 interp: the piece right after takes it first (an If reading last_step_why), the Try's steps go on",
                t2.equals(List.of("take 1 Wheat from bunker FAILED bag_full", "caught by if (bag_full)", "note if took it", "go to Field", "done")), t2);
        List<String> t3 = trace(read("""
                {"routine": "t3", "steps": [
                  {"do": "try", "steps": [
                     {"do": "try", "steps": [{"do": "look_in", "place": "bunker"}], "else": [{"do": "go_to", "place": "Field"}]},
                     {"do": "note", "text": "never"}],
                   "else": [{"do": "note", "text": "outer else"}]},
                  {"do": "repeat", "times": 2, "steps": [{"do": "try", "steps": [{"do": "look_around"}, {"do": "note", "text": "never 2"}]}]},
                  {"do": "note", "text": "end"}]}"""), env, l -> l.startsWith("look in") ? "no_containers" : l.startsWith("go to") ? "no_way" : l.startsWith("look around") ? "too_long" : null);
        check("phase 3 interp: a failure in an else is the next Try's out; a Try without else in a loop just goes on",
                t3.equals(List.of("look in bunker FAILED no_containers", "caught by try (no_containers)", "go to Field FAILED no_way", "caught by try (no_way)", "note outer else",
                        "look around FAILED too_long", "caught by try (too_long)", "look around FAILED too_long", "caught by try (too_long)", "note end", "done")), t3);
        List<String> t4 = trace(read("""
                {"routine": "t4", "steps": [
                  {"do": "try", "steps": [{"do": "stay", "hours": {"/": [1, {"-": [{"health": []}, 20]}]}}, {"do": "note", "text": "never"}],
                   "else": [{"do": "report", "text": "bad", "value": {"last_step_why": []}}]},
                  {"do": "try", "steps": [{"do": "stop"}], "else": [{"do": "note", "text": "never 2"}]}]}"""), env, l -> null);
        check("phase 3 interp: a value that can't be worked out inside a Try is a failure it takes (bad_value); a Stop inside a Try stops the run",
                t4.equals(List.of("caught by try (bad_value)", "report bad = bad_value", "stopped")), t4);
        List<String> t5 = trace(read("""
                {"routine": "t5", "steps": [{"do": "try", "steps": [{"do": "repeat", "times": 100, "steps": [{"do": "look_around"}]}], "else": [{"do": "note", "text": "never"}]}]}"""),
                env, l -> null);
        check("phase 3 interp: the run's own limits aren't a Try's (64 rounds)", t5.getLast().startsWith("failed:") && t5.getLast().contains("64") && !t5.contains("note never"),
                t5.getLast());
        List<String> t6 = trace(read("""
                {"routine": "t6", "steps": [{"do": "go_to", "place": "Field"}, {"do": "note", "text": "never"}]}"""), env, l -> "no_way");
        check("phase 3 interp: outside a Try a failure ends the run as before", t6.equals(List.of("go to Field FAILED no_way", "failed: it failed")), t6);
        env.ripe = 0;
        List<String> t7 = trace(read("""
                {"routine": "t7", "steps": [{"do": "work_as", "task": "Farm", "hours": 0.5, "until": {"=": [{"ripe_at": "Field"}, 0]}},
                  {"do": "work_as", "task": "Farm", "hours": 0.5, "until": {">": [{"crops_seen_ago": "Field"}, 1]}},
                  {"do": "report", "text": "memory", "value": {"+": [{"crops_at": "Field"}, {"room_at": ["Wheat", "bunker"]}, {"looked_in_ago": "bunker"}]}},
                  {"do": "if", "when": {"containers_known": "bunker"}, "then": [{"do": "note", "text": "known"}]}]}"""), env, l -> null);
        check("phase 3 interp: until already true as Work as begins: passed, no work; the belief sensors give her memory's numbers",
                t7.equals(List.of("passed work as Farm until ripe_at(\"Field\") = 0 (at most ½ h): already true: no work",
                        "work as Farm until crops_seen_ago(\"Field\") > 1 (at most ½ h)", "report memory = 142", "note known", "done")), t7);
        Interp.State ws = Interp.State.start();
        Program waitT = read("""
                {"routine": "w", "steps": [{"do": "look_around"}]}""");
        ws.values = 0;
        Interp.next(waitT, ws, env);
        Interp.actionEnded(ws, false, "x", null);
        check("phase 3 interp: a failure without a key reads \"step\"", ws.lastWhy.equals("step") && !ws.lastWorked, ws.lastWhy);

        // History's summary: only the notes
        Program n2 = read(GUARDED);
        n2.notes.achieves = "Something else";
        check("phase 3: History says a version that differs only in its notes so", Diff.summary(ProgramJson.write(g), ProgramJson.write(n2)).equals("only its notes"),
                Diff.summary(ProgramJson.write(g), ProgramJson.write(n2)));
        check("phase 3: every reason key the log writes is one last_step_why knows", Spec.WHY_KEYS.keySet().containsAll(List.of("no_way", "too_long", "other_dim",
                "no_way_master", "master_gone", "master_other_dim", "master_not_near", "nothing_left", "no_containers", "nothing_found", "bag_full", "no_room",
                "work_off", "work_task_gone", "work_cant", "place_gone", "carries_none", "bad_value", "timeout")), Spec.WHY_KEYS.keySet());

        // 0.26.1 (Planner's ask): a failed run says the key of what failed: the failed step's, bad_value, or limit
        check("0.26.1 interp: a run that a step's failure ends fails with that step's key",
                failedKey(read("""
                        {"routine": "k", "steps": [{"do": "go_to", "place": "Field"}, {"do": "look_around"}]}"""), env, line -> line.startsWith("go to") ? "no_way" : null).equals("no_way"),
                failedKey(read("""
                        {"routine": "k", "steps": [{"do": "go_to", "place": "Field"}, {"do": "look_around"}]}"""), env, line -> line.startsWith("go to") ? "no_way" : null));
        check("0.26.1 interp: ... one whose failure got through a Try's else too (the else's own failure)",
                failedKey(read("""
                        {"routine": "k", "steps": [{"do": "try", "steps": [{"do": "go_to", "place": "Field"}], "else": [{"do": "take", "items": {"item": "Stick", "count": 1}, "place": "Field"}]}]}"""),
                        env, line -> line.startsWith("go to") ? "no_way" : line.startsWith("take") ? "nothing_found" : null).equals("nothing_found"), "");
        check("0.26.1 interp: a value that can't be worked out outside a Try: bad_value",
                failedKey(read("""
                        {"routine": "k", "steps": [{"do": "stay", "hours": {"/": [1, {"in_bag": "Diamond"}]}}]}"""), env, line -> null).equals("bad_value"), "");
        check("0.26.1 interp: the rounds' limit: limit",
                failedKey(read("""
                        {"routine": "k", "steps": [{"do": "repeat", "times": 100, "steps": [{"do": "note", "text": "round"}]}]}"""), env, line -> null).equals("limit"), "");
        classesChecked();
    }

    /** 0.26.2: the checker on item classes (made-up tags: #c:seeds with 5 items, #c:empty with none). */
    static void classesChecked() {
        List<Problem> ok = Checker.check(read("""
                {"routine": "c", "steps": [{"do": "take", "items": {"item": "#c:seeds", "count": 8}, "place": "storage room"},
                  {"do": "if", "when": {"<": [{"in_bag": "#c:seeds"}, 16]}, "then": [{"do": "store", "items": {"item": "#c:seeds", "count": "all"}, "place": "bunker"}]}]}"""), LOOKUP);
        check("0.26.2 checker: a class where an item's name goes (Take, Store, in_bag): no problems", ok.isEmpty(), ok);
        List<Problem> typo = Checker.check(read("""
                {"routine": "c", "steps": [{"do": "take", "items": {"item": "#c:sedes", "count": 8}, "place": "storage room"}]}"""), LOOKUP);
        check("0.26.2 checker: no such item tag: an error, with the nearest", typo.stream().anyMatch(q -> q.error() && q.message().contains("no such item tag")
                && q.message().contains("#c:seeds")), typo);
        List<Problem> empty = Checker.check(read("""
                {"routine": "c", "steps": [{"do": "take", "items": {"item": "#c:empty", "count": 8}, "place": "storage room"}]}"""), LOOKUP);
        check("0.26.2 checker: a tag with nothing in it: a warning only", empty.stream().noneMatch(Problem::error)
                && empty.stream().anyMatch(q -> q.message().contains("nothing is in #c:empty")), empty);
        List<Problem> room = Checker.check(read("""
                {"routine": "c", "steps": [{"do": "if", "when": {">": [{"room_at": ["#c:seeds", "bunker"]}, 0]}, "then": [{"do": "look_around"}]}]}"""), LOOKUP);
        check("0.26.2 checker: a class in room_at: an error", room.stream().anyMatch(q -> q.error() && q.message().contains("room_at")), room);
    }

    /** 0.26.1: the key a run fails with on the made-up world ("" when it doesn't fail). */
    static String failedKey(Program p, Interp.Env env, java.util.function.Function<String, String> ends) {
        Interp.State st = Interp.State.start();
        for (int i = 0; i < 400; i++) {
            st.values = 0;
            Interp.Next n = Interp.next(p, st, env);
            st.caught = null;
            if (n instanceof Interp.Failed f) return f.key();
            if (n instanceof Interp.Done) return "";
            if (n instanceof Interp.Action a) {
                String key = ends.apply(Render.step(a.step()));
                Interp.actionEnded(st, key == null, key == null ? null : "it failed", key);
            }
        }
        return "(no end)";
    }

    static Grid.Piece stepPiece(String kind) {
        Grid.Piece p = new Grid.Piece(Grid.STEP, kind);
        p.sides = Spec.usualSides(kind);
        return p;
    }

    /** Pieces counted by hand: Start, each step, each Else, each Until, each value piece. */
    static int piecesOf(Program p) {
        int n = 1 + p.connectors.size();
        for (Program.Step s : p.allSteps()) {
            n++;
            if (s.blocks.containsKey("else")) n++;
            if (s.kind.equals("work_as") && s.params.containsKey("until")) n++;
            for (Program.Value v : s.params.values()) {
                List<Program.Value> vs = new ArrayList<>();
                Program.values(v, vs);
                n += vs.size();
            }
        }
        return n;
    }

    // ---- in the world, on Aya ----------------------------------------------------------------------------------

    static long since;

    /** Her outcome log's lines from {@link #since} on. */
    static List<JsonObject> outcomeLines() {
        OutcomeFiles.flush();
        Path f = OutcomeFiles.file(server, RoutineSelfTest.aya.getUUID());
        List<JsonObject> out = new ArrayList<>();
        try {
            if (Files.isRegularFile(f)) for (String l : Files.readAllLines(f, StandardCharsets.UTF_8)) {
                if (l.isBlank()) continue;
                JsonObject o = JsonParser.parseString(l).getAsJsonObject();
                if (o.has("t") && o.get("t").getAsLong() >= since) out.add(o);
            }
        } catch (Exception e) {
            check("phase 3: her outcome log reads", false, e);
        }
        return out;
    }

    @Nullable
    static JsonObject step(List<JsonObject> lines, String op) {
        for (JsonObject o : lines) if ("step".equals(str(o, "kind")) && op.equals(str(o, "op"))) return o;
        return null;
    }

    static String str(JsonObject o, String k) {
        return o != null && o.has(k) && o.get(k).isJsonPrimitive() ? o.get(k).getAsString() : "";
    }

    static void run(String name, String json) {
        RoutineSelfTest.save(name, json);
        Runner.runOnce(RoutineSelfTest.aya, name, RoutineStore.get(server).find(owner, name).now().json());
    }

    static final ItemStack[] bagWas = new ItemStack[64];
    static final int[] seedsWas = new int[4];
    static java.util.Map<String, Integer> givePick = java.util.Map.of();

    /** How many of an item Aya carries (bag, backpacks, hands). */
    static int held(net.minecraft.world.item.Item item) {
        int n = 0;
        for (var h : local.maidbrain.world.MaidItems.held(RoutineSelfTest.aya)) if (h.stack().is(item)) n += h.stack().getCount();
        return n;
    }
    static double untilHour;

    static void steps(ErrandSelfTest.Script u) {
        u.then("routines (0.26.0): try, why, notes, belief sensors, until: the language", 5, RoutinePhase3SelfTest::pure, () -> true, () -> {});

        u.then("routines (0.26.0): a Try takes a failed step; the step's line says so", 600, () -> {
            RoutineSelfTest.begin();
            since = level.getGameTime();
            run("rt try", """
                    {"steps": [{"do": "try", "steps": [{"do": "go_to", "place": "rt nether"}, {"do": "note", "text": "rt never noted"}],
                                "else": [{"do": "report", "text": "rt caught", "value": {"last_step_why": []}}]},
                      {"do": "look_around"}]}""");
        }, () -> Errands.get(RoutineSelfTest.aya) == null && (!RoutineSelfTest.since("errand_done").isEmpty() || !RoutineSelfTest.since("errand_failed").isEmpty()), () -> {
            check("routines (0.26.0): ... its else reports why (other_dim), the run goes on and ends done",
                    RoutineSelfTest.since("routine_report").stream().anyMatch(t -> t.contains("rt caught") && t.contains("other_dim"))
                            && RoutineSelfTest.since("errand_failed").isEmpty() && RoutineSelfTest.journal("rt never noted").isEmpty(), RoutineSelfTest.since("routine_report"));
            List<JsonObject> ls = outcomeLines();
            JsonObject go = step(ls, "go_to");
            check("routines (0.26.0): ... the failed step's line: failed, why other_dim, caught by try", go != null && str(go, "outcome").equals("failed")
                    && str(go, "caught").equals("try") && go.getAsJsonObject("why").get("key").getAsString().equals("other_dim"), go);
            JsonObject runLine = ls.stream().filter(o -> str(o, "kind").equals("run")).findFirst().orElse(null);
            check("routines (0.26.0): ... the run line has steps_hash beside hash", runLine != null && str(runLine, "steps_hash").length() == 8
                    && !str(runLine, "steps_hash").equals(str(runLine, "hash")), runLine);
        });

        u.then("routines (0.26.0): an If right after takes it before the Try", 600, () -> {
            RoutineSelfTest.begin();
            since = level.getGameTime();
            run("rt try if", """
                    {"steps": [{"do": "try", "steps": [{"do": "go_to", "place": "rt nether"},
                                  {"do": "if", "when": {"=": [{"last_step_why": []}, "other_dim"]}, "then": [{"do": "report", "text": "rt if took it"}]}],
                                "else": [{"do": "report", "text": "rt else took it"}]}]}""");
        }, () -> Errands.get(RoutineSelfTest.aya) == null && !RoutineSelfTest.since("errand_done").isEmpty(), () -> {
            check("routines (0.26.0): ... the If's then, not the Try's else", RoutineSelfTest.since("routine_report").stream().anyMatch(t -> t.contains("rt if took it"))
                    && RoutineSelfTest.since("routine_report").stream().noneMatch(t -> t.contains("rt else took it")), RoutineSelfTest.since("routine_report"));
            JsonObject go = step(outcomeLines(), "go_to");
            check("routines (0.26.0): ... caught by if", go != null && str(go, "caught").equals("if"), go);
        });

        u.then("routines (0.26.0): her bag full: a Take that gets none says bag_full, not nothing_found", 900, () -> {
            RoutineSelfTest.begin();
            var inv = RoutineSelfTest.aya.getAvailableBackpackInv();
            for (int i = 0; i < inv.getSlots() && i < bagWas.length; i++) {
                bagWas[i] = inv.getStackInSlot(i).copy();
                inv.extractItem(i, 64, false);
                inv.insertItem(i, new ItemStack(Items.DIRT, 64), false);
            }
            run("rt full", """
                    {"steps": [{"do": "try", "steps": [{"do": "take", "items": {"item": "Stick", "count": 1}, "place": "rt shed"}],
                                "else": [{"do": "report", "text": "rt full why", "value": {"last_step_why": []}}]}]}""");
        }, () -> Errands.get(RoutineSelfTest.aya) == null && !RoutineSelfTest.since("errand_done").isEmpty(), () -> {
            var inv = RoutineSelfTest.aya.getAvailableBackpackInv();
            for (int i = 0; i < inv.getSlots() && i < bagWas.length; i++) {
                inv.extractItem(i, 64, false);
                if (bagWas[i] != null && !bagWas[i].isEmpty()) inv.insertItem(i, bagWas[i], false);
            }
            check("routines (0.26.0): ... bag_full", RoutineSelfTest.since("routine_report").stream().anyMatch(t -> t.contains("rt full why") && t.contains("bag_full")),
                    RoutineSelfTest.since("routine_report"));
        });

        u.then("routines (0.26.0): Work as until, already true: passed, no work, and a line that says so", 600, () -> {
            RoutineSelfTest.begin();
            since = level.getGameTime();
            run("rt until passed", """
                    {"steps": [{"do": "work_as", "task": "Farm", "hours": 0.5, "until": {">=": [{"health": []}, 1]}}, {"do": "report", "text": "rt passed"}]}""");
        }, () -> Errands.get(RoutineSelfTest.aya) == null && !RoutineSelfTest.since("errand_done").isEmpty(), () -> {
            JsonObject w = step(outcomeLines(), "work_as");
            check("routines (0.26.0): ... its line: done, passed, until, ended until, worked 0", w != null && str(w, "outcome").equals("done") && str(w, "passed").equals("true")
                    && str(w, "until").equals("true") && str(w, "ended").equals("until") && w.get("worked").getAsInt() == 0, w);
            boolean knows = local.maidbrain.outcomes.Outcomes.crops(RoutineSelfTest.aya, RoutineSelfTest.aya.blockPosition(), level.getGameTime()) != null;
            check("routines (0.26.1): ... and what she remembered as it held, as a begun one has it: the crops she knows there, the weather",
                    w != null && w.has("weather") && w.has("crops") == knows, knows + " " + w);
        });

        u.then("routines (0.26.1): a run that a failed step ends: its line's why is the step's", 600, () -> {
            RoutineSelfTest.begin();
            since = level.getGameTime();
            run("rt fails", """
                    {"steps": [{"do": "go_to", "place": "rt nether"}, {"do": "note", "text": "rt never noted either"}]}""");
        }, () -> Errands.get(RoutineSelfTest.aya) == null && !RoutineSelfTest.since("errand_failed").isEmpty(), () -> {
            List<JsonObject> ls = outcomeLines();
            JsonObject go = step(ls, "go_to");
            JsonObject runLine = ls.stream().filter(o -> str(o, "kind").equals("run") && str(o, "routine").equals("rt fails")).findFirst().orElse(null);
            check("routines (0.26.1): ... the run failed, its why other_dim as the step line has it (not routine and a sentence)", go != null && runLine != null
                    && str(runLine, "outcome").equals("failed") && runLine.has("why") && go.has("why") && runLine.get("why").equals(go.get("why"))
                    && runLine.getAsJsonObject("why").get("key").getAsString().equals("other_dim"), runLine + " | " + go);
        });

        u.then("routines (0.26.1): a run that a bad value ends: its line's why is bad_value", 600, () -> {
            RoutineSelfTest.begin();
            since = level.getGameTime();
            run("rt bad value", """
                    {"steps": [{"do": "stay", "hours": {"/": [1, {"in_bag": "Diamond"}]}}]}""");
        }, () -> Errands.get(RoutineSelfTest.aya) == null && !RoutineSelfTest.since("errand_failed").isEmpty(), () -> {
            JsonObject runLine = outcomeLines().stream().filter(o -> str(o, "kind").equals("run") && str(o, "routine").equals("rt bad value")).findFirst().orElse(null);
            check("routines (0.26.1): ... failed, why bad_value with the sentence", runLine != null && str(runLine, "outcome").equals("failed")
                    && runLine.getAsJsonObject("why").get("key").getAsString().equals("bad_value")
                    && runLine.getAsJsonObject("why").getAsJsonArray("args").size() == 1, runLine);
            check("routines (0.26.1): ... and her track record words it (no bare key)", local.maidbrain.outcomes.TrackRecord.whyWords(runLine.getAsJsonObject("why")).length() > 0
                    && !local.maidbrain.outcomes.TrackRecord.whyWords(runLine.getAsJsonObject("why")).contains("maidbrain."),
                    local.maidbrain.outcomes.TrackRecord.whyWords(runLine.getAsJsonObject("why")));
            // 0.26.1: 0.26.0's new keys had no words: her track record showed the bare key for a step that failed with one
            List<String> bare = new ArrayList<>();
            for (String k : List.of("place_gone", "carries_none", "bad_step", "bad_value", "limit", "step", "timeout", "bag_full", "work_task_gone", "work_cant", "nothing_left")) {
                JsonObject w = new JsonObject();
                w.addProperty("key", k);
                com.google.gson.JsonArray a = new com.google.gson.JsonArray();
                a.add("rt words");
                a.add("rt more");
                w.add("args", a);
                String said = local.maidbrain.outcomes.TrackRecord.whyWords(w);
                if (said.isBlank() || said.contains("maidbrain.")) bare.add(k + ": " + said);
            }
            check("routines (0.26.1): ... every key a routine step or run fails with has words", bare.isEmpty(), bare);
        });

        u.then("routines (0.26.2): the classes the skill names are there, and hold items", 5, () -> {
            List<String> bad = new ArrayList<>();
            for (String c : List.of("#c:seeds", "#c:crops", "#c:foods", "#minecraft:logs", "#minecraft:planks", "#c:ores", "#c:ingots")) {
                if (local.maidbrain.world.ItemClass.size(c) <= 0) bad.add(c + " " + local.maidbrain.world.ItemClass.size(c));
            }
            check("routines (0.26.2): ... all seven", bad.isEmpty(), bad);
            check("routines (0.26.2): ... and the server's checker knows a class (and not a made-up one)", local.maidbrain.world.ItemClass.size("#c:seeds") > 0
                    && local.maidbrain.world.ItemClass.size("#c:no_such_tag") < 0 && local.maidbrain.world.ItemClass.holds("#c:seeds", new ItemStack(Items.WHEAT_SEEDS))
                    && !local.maidbrain.world.ItemClass.holds("#c:seeds", new ItemStack(Items.WHEAT)), "");
        }, () -> true, () -> {});

        u.then("routines (0.26.2): a Take of a class: the kind there is most of first, then the next; the line says what she got", 900, () -> {
            RoutineSelfTest.begin();
            since = level.getGameTime();
            net.minecraft.core.BlockPos chest = RoutineSelfTest.shed.offset(1, 0, 1);
            RoutineSelfTest.fill(chest, Items.STICK, 0);
            var c = RoutineSelfTest.chest(chest);
            c.setItem(0, new ItemStack(Items.BEETROOT_SEEDS, 5));
            c.setItem(1, new ItemStack(Items.WHEAT_SEEDS, 12));
            c.setItem(2, new ItemStack(Items.MELON_SEEDS, 3));
            c.setItem(3, new ItemStack(Items.STICK, 5));
            // 0.26.3 (Planner's find in 0.26.2): a second chest with seeds she doesn't know of; the first, which she
            // remembers holding them, has enough, so she opens only that one
            var h = net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK;
            var handler = level.getCapability(h, chest, null);
            if (handler != null) local.maidbrain.world.ContainerMemory.record(RoutineSelfTest.aya, level.dimension().location().toString(), chest, handler);
            net.minecraft.core.BlockPos second = RoutineSelfTest.shed.offset(-1, 0, -1);
            level.setBlock(second, net.minecraft.world.level.block.Blocks.CHEST.defaultBlockState(), 3);
            RoutineSelfTest.chest(second).setItem(0, new ItemStack(Items.WHEAT_SEEDS, 8));
            seedsWas[0] = held(Items.WHEAT_SEEDS);
            seedsWas[1] = held(Items.BEETROOT_SEEDS);
            seedsWas[2] = held(Items.MELON_SEEDS);
            run("rt class take", """
                    {"steps": [{"do": "take", "items": {"item": "#c:seeds", "count": 14}, "place": "rt shed"}]}""");
        }, () -> Errands.get(RoutineSelfTest.aya) == null && (!RoutineSelfTest.since("errand_done").isEmpty() || !RoutineSelfTest.since("errand_failed").isEmpty()), () -> {
            int w = held(Items.WHEAT_SEEDS) - seedsWas[0], b = held(Items.BEETROOT_SEEDS) - seedsWas[1], m = held(Items.MELON_SEEDS) - seedsWas[2];
            check("routines (0.26.2): ... 14 in all: the 12 Wheat Seeds, then 2 Beetroot Seeds (most first), no Melon Seeds", w == 12 && b == 2 && m == 0, w + " " + b + " " + m);
            JsonObject t = step(outcomeLines(), "take");
            JsonObject k = t == null || !t.has("kinds") ? null : t.getAsJsonArray("kinds").get(0).getAsJsonObject();
            check("routines (0.26.2): ... its kinds entry: the class, asked 14, moved 14, found 20, got by real item", k != null && str(k, "item").equals("#c:seeds")
                    && k.get("asked").getAsInt() == 14 && k.get("moved").getAsInt() == 14 && k.get("found").getAsInt() == 20
                    && k.getAsJsonObject("got").get("minecraft:wheat_seeds").getAsInt() == 12 && k.getAsJsonObject("got").get("minecraft:beetroot_seeds").getAsInt() == 2
                    && k.getAsJsonObject("got").size() == 2, t);
            check("routines (0.26.3): ... and she opened only the chest she knew held them, which had enough (0.26.2 opened every one there)",
                    t != null && t.has("opened") && t.get("opened").getAsInt() == 1, t);
            net.minecraft.core.BlockPos second = RoutineSelfTest.shed.offset(-1, 0, -1);
            RoutineSelfTest.chest(second).clearContent();
            level.setBlock(second, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
            Interp.Env env = GameWorld.env(RoutineSelfTest.aya);
            check("routines (0.26.2): ... in_bag of the class is all its kinds she carries", env.inBag("#c:seeds") == local.maidbrain.world.MaidItems.countClass(RoutineSelfTest.aya, "#c:seeds")
                    && env.inBag("#c:seeds") >= 14, env.inBag("#c:seeds"));
            check("routines (0.26.2): ... in_containers of the class at the shed, from her look: the 6 seeds left", env.inContainers("#c:seeds", "rt shed") == 6,
                    env.inContainers("#c:seeds", "rt shed"));
        });

        u.then("routines (0.26.2): a Store of all of a class: every kind of it in her bag goes, one line for the class", 900, () -> {
            RoutineSelfTest.begin();
            since = level.getGameTime();
            seedsWas[3] = Errands.inBagClass(RoutineSelfTest.aya, "#c:seeds").values().stream().mapToInt(Integer::intValue).sum();
            run("rt class store", """
                    {"steps": [{"do": "store", "items": {"item": "#c:seeds", "count": "all"}, "place": "rt shed"}]}""");
        }, () -> Errands.get(RoutineSelfTest.aya) == null && (!RoutineSelfTest.since("errand_done").isEmpty() || !RoutineSelfTest.since("errand_failed").isEmpty()), () -> {
            int left = Errands.inBagClass(RoutineSelfTest.aya, "#c:seeds").values().stream().mapToInt(Integer::intValue).sum();
            JsonObject t = step(outcomeLines(), "store");
            JsonObject k = t == null || !t.has("kinds") ? null : t.getAsJsonArray("kinds").get(0).getAsJsonObject();
            int got = 0;
            if (k != null && k.has("got")) for (var en : k.getAsJsonObject("got").entrySet()) got += en.getValue().getAsInt();
            check("routines (0.26.2): ... none of the class left in her bag, all of it in the line's one entry (moved = what she had, got summed)",
                    seedsWas[3] > 0 && left == 0 && t != null && t.getAsJsonArray("kinds").size() == 1 && k != null && str(k, "item").equals("#c:seeds")
                            && k.get("moved").getAsInt() == seedsWas[3] && got == seedsWas[3], seedsWas[3] + " " + left + " " + t);
            net.minecraft.core.BlockPos chest = RoutineSelfTest.shed.offset(1, 0, 1);
            RoutineSelfTest.fill(chest, Items.STICK, 0);
            RoutineSelfTest.chest(chest).setItem(0, new ItemStack(Items.STICK, 5));
        });

        u.then("routines (0.26.2): a Hand over of a class: the kinds she carries, the most first", 3000, () -> {
            RoutineSelfTest.begin();
            since = level.getGameTime();
            RoutineSelfTest.aya.getMaidInv().setStackInSlot(3, new ItemStack(Items.WHEAT_SEEDS, 6));
            RoutineSelfTest.aya.getMaidInv().setStackInSlot(4, new ItemStack(Items.BEETROOT_SEEDS, 4));
            givePick = local.maidbrain.world.ItemClass.pick(local.maidbrain.world.MaidItems.classKinds(RoutineSelfTest.aya, "#c:seeds", null), 8);
            SelfTest.p.getInventory().clearContent();
            SelfTest.p.moveTo(RoutineSelfTest.shed.getX() - 3.5, RoutineSelfTest.shed.getY(), RoutineSelfTest.shed.getZ() + 0.5, 0, 0);
            run("rt class give", """
                    {"steps": [{"do": "hand_over", "items": {"item": "#c:seeds", "count": 8}}]}""");
        }, () -> Errands.get(RoutineSelfTest.aya) == null && (!RoutineSelfTest.since("errand_done").isEmpty() || !RoutineSelfTest.since("errand_failed").isEmpty()), () -> {
            java.util.Map<String, Integer> got = new java.util.TreeMap<>();
            for (ItemStack st : SelfTest.p.getInventory().items) if (!st.isEmpty()) got.merge(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(st.getItem()).toString(), st.getCount(), Integer::sum);
            check("routines (0.26.2): ... her master got 8 seeds, the kinds she had most of first (6 Wheat Seeds and 2 Beetroot Seeds)",
                    givePick.equals(java.util.Map.of("minecraft:wheat_seeds", 6, "minecraft:beetroot_seeds", 2)) && got.equals(new java.util.TreeMap<>(givePick)), givePick + " " + got);
            JsonObject t = step(outcomeLines(), "hand_over");
            JsonObject k = t == null || !t.has("kinds") ? null : t.getAsJsonArray("kinds").get(0).getAsJsonObject();
            check("routines (0.26.2): ... one kinds entry for the class: asked 8, moved 8, got by real item", t != null && t.getAsJsonArray("kinds").size() == 1 && k != null
                    && str(k, "item").equals("#c:seeds") && k.get("asked").getAsInt() == 8 && k.get("moved").getAsInt() == 8 && k.getAsJsonObject("got").size() == 2, t);
            SelfTest.p.getInventory().clearContent();
            SelfTest.p.moveTo(ErrandSelfTest.base.getX() - 3 + 0.5, ErrandSelfTest.base.getY(), ErrandSelfTest.base.getZ() - 3 + 0.5, 0, 0);
            RoutineSelfTest.aya.getMaidInv().setStackInSlot(3, ItemStack.EMPTY);
            RoutineSelfTest.aya.getMaidInv().setStackInSlot(4, ItemStack.EMPTY);
        });

        u.then("routines (0.26.0): Work as until that comes true while she works: the step ends then, done", 1500, () -> {
            RoutineSelfTest.begin();
            since = level.getGameTime();
            double h = Math.floorMod(level.getDayTime() + 6000, 24000) / 1000.0;
            untilHour = h + 0.15; // about 150 ticks on (a game hour is 1000 ticks)
            if (untilHour >= 23.9) untilHour = -1; // across midnight: the check below says so
            run("rt until", """
                    {"steps": [{"do": "work_as", "task": "Farm", "hours": 0.5, "until": {">=": [{"time": []}, %s]}}, {"do": "report", "text": "rt until done"}]}"""
                    .formatted(untilHour < 0 ? "0" : String.valueOf(untilHour)));
        }, () -> Errands.get(RoutineSelfTest.aya) == null && !RoutineSelfTest.since("errand_done").isEmpty(), () -> {
            JsonObject w = step(outcomeLines(), "work_as");
            if (untilHour < 0) {
                check("routines (0.26.0): ... (near midnight: passed at once)", w != null && str(w, "ended").equals("until"), w);
                return;
            }
            check("routines (0.26.0): ... ended until, after about 150 of its 500 ticks worked", w != null && str(w, "outcome").equals("done") && str(w, "ended").equals("until")
                    && str(w, "until").equals("true") && w.get("worked").getAsInt() >= 100 && w.get("worked").getAsInt() <= 260, w);
        });

        u.then("routines (0.26.0): the belief sensors read her memory of a place", 5, () -> {
            Interp.Env env = GameWorld.env(RoutineSelfTest.aya);
            double room = env.roomAt("Stick", "rt shed"), ago = env.lookedInAgo("rt shed");
            check("routines (0.26.0): ... the shed she has looked into: containers known, looked into hours ago (not never), room for sticks in it",
                    env.containersKnown("rt shed") && ago >= 0 && ago < Spec.NEVER && room >= 64, env.containersKnown("rt shed") + " " + ago + " " + room);
            check("routines (0.26.0): ... a place with no containers she knows (in another dimension): none, never, no room", !env.containersKnown("rt nether")
                    && env.lookedInAgo("rt nether") == Spec.NEVER && env.roomAt("Stick", "rt nether") == 0, env.lookedInAgo("rt nether"));
            Places.get(server).mark(owner, new Places.Place("rt patch", "minecraft:overworld", RoutineSelfTest.cropIn, "", "test", 1));
            double crops = env.cropsAt("rt patch"), ripe = env.ripeAt("rt patch"), seen = env.cropsSeenAgo("rt patch");
            check("routines (0.26.0): ... crops at the patch: ripe no more than all, and an age only when she knows some", ripe <= crops && (crops == 0) == (seen == Spec.NEVER),
                    crops + " " + ripe + " " + seen);
            check("routines (0.26.0): ... a place in another dimension: no crops, never seen", env.cropsAt("rt nether") == 0 && env.cropsSeenAgo("rt nether") == Spec.NEVER, "");
        }, () -> true, () -> {});

        u.then("routines (0.26.1): Work as until, already true at a patch she knows: its line has the crops she remembered", 900, () -> {
            RoutineSelfTest.begin();
            since = level.getGameTime();
            run("rt until passed at patch", """
                    {"steps": [{"do": "go_to", "place": "rt patch"}, {"do": "work_as", "task": "Farm", "hours": 0.5, "until": {">=": [{"health": []}, 1]}}]}""");
        }, () -> Errands.get(RoutineSelfTest.aya) == null && (!RoutineSelfTest.since("errand_done").isEmpty() || !RoutineSelfTest.since("errand_failed").isEmpty()), () -> {
            JsonObject w = step(outcomeLines(), "work_as");
            check("routines (0.26.1): ... passed, with crops (all she knows there, as a begun one's)", w != null && str(w, "passed").equals("true") && w.has("crops")
                    && w.getAsJsonObject("crops").get("total").getAsInt() > 0, w);
        });

        u.then("routines (0.26.0): notes are kept through her draft, and from follows who wrote the steps", 5, () -> {
            RoutineSelfTest.save("rt notes", """
                    {"notes": {"achieves": "rt achieved", "from": {"by": "planner", "goal": "g-1", "model": "m-1"}}, "steps": [{"do": "look_around"}]}""");
            Program p = ProgramJson.read(RoutineStore.get(server).find(owner, "rt notes").now().json()).program();
            check("routines (0.26.0): ... a new routine keeps the from it comes with", p.notes != null && "planner".equals(p.notes.fromBy) && "g-1".equals(p.notes.fromGoal), p.notes);
            RoutineTools.draft(RoutineSelfTest.aya, "rt notes", """
                    {"steps": [{"do": "look_around"}, {"do": "note", "text": "rt her step"}]}""");
            p = ProgramJson.read(RoutineStore.get(server).find(owner, "rt notes").now().json()).program();
            check("routines (0.26.0): ... her draft without notes keeps them, and its changed steps are hers (from by maid, no goal)", p.notes != null
                    && "rt achieved".equals(p.notes.achieves) && "maid".equals(p.notes.fromBy) && p.notes.fromGoal == null, p.notes);
            RoutineSelfTest.save("rt notes", """
                    {"notes": {"achieves": "rt achieved again"}, "steps": [{"do": "look_around"}, {"do": "note", "text": "rt her step"}]}""");
            p = ProgramJson.read(RoutineStore.get(server).find(owner, "rt notes").now().json()).program();
            check("routines (0.26.0): ... her master's save of the same steps with other notes: who wrote the steps stays", p.notes != null
                    && "rt achieved again".equals(p.notes.achieves) && "maid".equals(p.notes.fromBy), p.notes);
        }, () -> true, () -> {});
    }
}
