package local.maidbrainselftest;

import static local.maidbrainselftest.ErrandSelfTest.level;
import static local.maidbrainselftest.ErrandSelfTest.owner;
import static local.maidbrainselftest.ErrandSelfTest.server;
import static local.maidbrainselftest.RoutinePhase3SelfTest.lines;
import static local.maidbrainselftest.RoutinePhase3SelfTest.outcomeLines;
import static local.maidbrainselftest.RoutinePhase3SelfTest.read;
import static local.maidbrainselftest.RoutinePhase3SelfTest.str;
import static local.maidbrainselftest.RoutinePhase3SelfTest.trace;
import static local.maidbrainselftest.SelfTest.check;

import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import local.maidbrain.routine.Calls;
import local.maidbrain.routine.Checker;
import local.maidbrain.routine.Grid;
import local.maidbrain.routine.Layout;
import local.maidbrain.routine.Problem;
import local.maidbrain.routine.Program;
import local.maidbrain.routine.ProgramJson;
import local.maidbrain.routine.Render;
import local.maidbrain.routine.Spec;
import local.maidbrain.routines.RoutineStore;
import local.maidbrain.routines.RoutineTools;
import local.maidbrain.routines.Runner;
import local.maidbrain.world.Errands;

/**
 * 0.26.3, routines phase 3's fifth part (Planner's spec planner/routines-calls-and-classes-spec.md, section 2): a routine
 * calls another (Call, with), takes values ({@code takes}, {@code {"arg"}}), and Return ends the routine it stands in
 * (Stop still ends the run). First without a world (reading and writing, the checks, filling calls in and running them on
 * a made-up world, the grid), then on Aya.
 */
final class RoutineCallsSelfTest {
    private RoutineCallsSelfTest() {}

    // ---- the language, no world ----------------------------------------------------------------------------------

    /** Planner's example routine (section 2), and others it's called with or calls. */
    static final String PUT_AWAY = """
            {"routine": "Put away",
             "takes": [{"name": "what", "type": "item"}, {"name": "where", "type": "place"}],
             "steps": [
              {"do": "try",
               "steps": [{"do": "store", "items": {"item": {"arg": "what"}, "count": "all"}, "place": {"arg": "where"}}],
               "else":  [{"do": "report", "text": "Couldn't put it away", "value": {"last_step_why": []}}]}]}""";

    static final String TIDY = """
            {"routine": "Tidy", "steps": [
              {"do": "call", "routine": "Put away", "with": {"what": "#c:seeds", "where": "storage room"}},
              {"do": "call", "routine": "Put away", "with": {"what": "Wheat", "where": "bunker"}},
              {"do": "report", "text": "tidied"}]}""";

    /** The routines a made-up household has, by name (any case). */
    static Calls.Routines routines(Map<String, String> all) {
        return name -> {
            for (Map.Entry<String, String> en : all.entrySet()) if (en.getKey().equalsIgnoreCase(name.trim())) return new Calls.Found(en.getKey(), en.getValue());
            return null;
        };
    }

    /** Phase 3's lookup with these routines. */
    static Checker.Lookup lookup(Map<String, String> all) {
        Checker.Lookup b = RoutinePhase3SelfTest.LOOKUP;
        Calls.Routines rs = routines(all);
        return new Checker.Lookup() {
            public String place(String name) { return b.place(name); }
            public List<String> places() { return b.places(); }
            public boolean item(String name) { return b.item(name); }
            public String task(String name) { return b.task(name); }
            public List<String> tasks() { return b.tasks(); }
            public String taskProblem(String task) { return null; }
            public boolean containersKnown(String place) { return true; }
            public boolean seenAt(String item, String place) { return true; }
            public int grid() { return 9; }
            public int itemClass(String name) { return b.itemClass(name); }
            public List<String> itemClasses() { return b.itemClasses(); }
            public Calls.Found routine(String name) { return rs.find(name); }
            public List<String> routineNames() { return new ArrayList<>(all.keySet()); }
        };
    }

    static Map<String, String> household(String... nameJson) {
        Map<String, String> m = new LinkedHashMap<>();
        for (int i = 0; i + 1 < nameJson.length; i += 2) m.put(nameJson[i], nameJson[i + 1]);
        return m;
    }

    /** The routine filled in (it must be), then run on the made-up world: what happened, a line each. */
    static List<String> run(String json, Map<String, String> all, java.util.function.Function<String, String> ends) {
        Calls.Filled f = Calls.fill(read(json), routines(all));
        if (!f.ok()) return List.of("not filled: " + f.key() + ": " + f.why());
        return trace(f.program(), new RoutinePhase3SelfTest.FakeEnv(), ends);
    }

    static void pure() {
        // reading and writing
        Program put = read(PUT_AWAY);
        check("0.26.3: Put away reads: two takes, an item arg with a count, a place arg", put.takes.size() == 2 && put.takes.get(0).equals(new Program.Take("what", Spec.Type.ITEM))
                && put.takes.get(1).type() == Spec.Type.PLACE, put.takes);
        String once = ProgramJson.write(put), twice = ProgramJson.write(read(once));
        check("0.26.3: ... and comes out of writing and reading again the same (takes, {\"item\": {\"arg\"}}, {\"arg\"})", once.equals(twice) && once.contains("\"takes\"")
                && once.contains("{\"arg\": \"what\"}") && once.contains("\"place\": {\"arg\": \"where\"}"), once);
        Program tidy = read(TIDY);
        String t1 = ProgramJson.write(tidy), t2 = ProgramJson.write(read(t1));
        check("0.26.3: a caller reads and writes the same: call, routine, with", t1.equals(t2) && t1.contains("\"do\": \"call\"") && t1.contains("\"with\": {\"what\": \"#c:seeds\""), t1);
        check("0.26.3: the lines: call NAME (k: v, ...)", Render.lines(tidy).equals(List.of("call Put away (what: #c:seeds, where: storage room)",
                "call Put away (what: Wheat, where: bunker)", "report \"tidied\"")), Render.lines(tidy));
        List<String> badTakes = ProgramJson.read("""
                {"takes": [{"name": "What", "type": "item"}, {"name": "n", "type": "colour"}, {"name": "a", "type": "number", "size": 1}], "steps": []}""")
                .problems().stream().map(Problem::line).toList();
        check("0.26.3: takes: a name in capitals, an unknown type, an unknown part: errors", badTakes.stream().anyMatch(l -> l.contains("a name is 1 to 16"))
                && badTakes.stream().anyMatch(l -> l.contains("the type is one of")) && badTakes.stream().anyMatch(l -> l.contains("unknown part \"size\"")), badTakes);
        List<String> three = ProgramJson.read("""
                {"takes": [{"name": "a", "type": "number"}, {"name": "b", "type": "number"}, {"name": "c", "type": "number"}], "steps": []}""")
                .problems().stream().map(Problem::line).toList();
        check("0.26.3: takes: a third: an error", three.stream().anyMatch(l -> l.contains("at most 2")), three);

        // the editor's takes text
        List<Problem> tp = new ArrayList<>();
        List<Program.Take> tt = ProgramJson.takesText("what: item, where place", tp);
        check("0.26.3: the editor's takes: \"what: item, where place\" reads, and writes back as \"what: item, where: place\"", tp.isEmpty() && tt.size() == 2
                && ProgramJson.takesWords(tt).equals("what: item, where: place"), tp + " " + tt);
        tp.clear();
        tt = ProgramJson.takesText("Bad Name: item, x: colour, a: number, a: text", tp);
        check("0.26.3: ... a bad name, a bad type, one twice: three problems, the good one kept", tp.size() == 3 && tt.size() == 1, tp);

        checks();
        runs();
        grid();
    }

    static void checks() {
        Map<String, String> hh = household("Put away", PUT_AWAY, "Tidy", TIDY,
                "Give up", """
                        {"steps": [{"do": "if", "when": {"last_step_worked": []}, "then": [{"do": "stop"}]}, {"do": "look_around"}]}""",
                "Count", """
                        {"takes": [{"name": "n", "type": "number"}], "steps": [{"do": "repeat", "times": {"arg": "n"}, "steps": [{"do": "note", "text": "round"}]}]}""",
                "Ping", """
                        {"steps": [{"do": "call", "routine": "Pong"}]}""",
                "Pong", """
                        {"steps": [{"do": "call", "routine": "Ping"}]}""");
        Checker.Lookup lk = lookup(hh);
        List<Problem> ok = Checker.check(read(TIDY), lk);
        check("0.26.3 checker: Tidy calling Put away twice: no problems", ok.isEmpty(), ok);
        List<Problem> put = Checker.check(read(PUT_AWAY), lk);
        check("0.26.3 checker: Put away by itself: no problems", put.isEmpty(), put);

        Program bad = read("""
                {"routine": "Bad calls", "steps": [
                  {"do": "call", "routine": "Put awya", "with": {"what": "Wheat", "where": "bunker"}},
                  {"do": "call", "routine": "Put away", "with": {"what": "Wheat"}},
                  {"do": "call", "routine": "Put away", "with": {"what": "Wheat", "where": "bunker", "how": 3}},
                  {"do": "call", "routine": "Put away", "with": {"what": "Wheat", "where": "Nowhere"}},
                  {"do": "call", "routine": "Put away", "with": {"what": "all", "where": "bunker"}},
                  {"do": "call", "routine": "Count", "with": {"n": "three"}},
                  {"do": "call", "routine": "Put away", "with": {"what": {"arg": "it"}, "where": "bunker"}}]}""");
        List<String> errs = lines(Checker.check(bad, lk), true);
        check("0.26.3 checker: errors: no such routine (the nearest named), a value not given, one it doesn't take, no such place, \"all\" as an item, text for a number, an arg it doesn't take",
                errs.size() >= 7 && errs.stream().anyMatch(l -> l.contains("no routine is called \"Put awya\"") && l.contains("Put away"))
                        && errs.stream().anyMatch(l -> l.contains("doesn't give where")) && errs.stream().anyMatch(l -> l.contains("takes no how"))
                        && errs.stream().anyMatch(l -> l.contains("Nowhere")) && errs.stream().anyMatch(l -> l.contains("not \"all\""))
                        && errs.stream().anyMatch(l -> l.contains("with › n")) && errs.stream().anyMatch(l -> l.contains("as its name")), errs);

        List<Problem> round = Checker.check(named(hh.get("Ping"), "Ping"), lk);
        check("0.26.3 checker: Ping calls Pong calls Ping: an error naming the round", round.stream().anyMatch(q -> q.error() && q.message().contains("Ping calls Pong calls Ping")), round);
        List<Problem> self = Checker.check(read("""
                {"routine": "Me", "steps": [{"do": "call", "routine": "Me"}]}"""), lookup(household()));
        check("0.26.3 checker: a routine calling itself: an error even where the lookup has no routines (the editor's)", self.stream().anyMatch(q -> q.error() && q.message().contains("itself")), self);

        List<Problem> stop = Checker.check(read("""
                {"routine": "Uses Give up", "steps": [{"do": "call", "routine": "Give up"}, {"do": "report", "text": "after"}]}"""), lk);
        check("0.26.3 checker: calling a routine with a Stop: a warning (it ends this run too)", stop.stream().noneMatch(Problem::error)
                && stop.stream().anyMatch(q -> q.message().contains("a Stop in Give up ends this run too")), stop);
        List<Problem> takesStop = Checker.check(read("""
                {"routine": "Taker", "takes": [{"name": "n", "type": "number"}, {"name": "x", "type": "text"}],
                 "steps": [{"do": "if", "when": {">": [{"arg": "n"}, 2]}, "then": [{"do": "stop"}]}, {"do": "return"}, {"do": "note", "text": "late"}]}"""), lk);
        check("0.26.3 checker: in a routine that takes values: a Stop warns, a take never read warns, a step after a Return is never reached",
                takesStop.stream().noneMatch(Problem::error) && takesStop.stream().anyMatch(q -> q.message().contains("a Stop here ends the caller's run"))
                        && takesStop.stream().anyMatch(q -> q.message().contains("never used") && q.message().contains("\"x\""))
                        && takesStop.stream().anyMatch(q -> q.message().contains("never reached") && q.message().contains("return")), takesStop);
        List<Problem> argType = Checker.check(read("""
                {"routine": "Typed", "takes": [{"name": "n", "type": "number"}], "steps": [{"do": "go_to", "place": {"arg": "n"}}]}"""), lk);
        check("0.26.3 checker: a number arg where a place goes: an error", argType.stream().anyMatch(Problem::error), argType);
        List<Problem> passOn = Checker.check(read("""
                {"routine": "Pass on", "takes": [{"name": "it", "type": "item"}, {"name": "n", "type": "number"}],
                 "steps": [{"do": "call", "routine": "Put away", "with": {"what": {"arg": "it"}, "where": "bunker"}},
                           {"do": "call", "routine": "Count", "with": {"n": {"+": [{"arg": "n"}, 1]}}}]}"""), lk);
        check("0.26.3 checker: passing its own item on, and a number worked out from its own: no problems", passOn.isEmpty(), passOn);
    }

    static void runs() {
        Map<String, String> hh = household("Put away", PUT_AWAY, "Tidy", TIDY,
                "Early", """
                        {"steps": [{"do": "if", "when": true, "then": [{"do": "repeat", "times": 3, "steps": [{"do": "return"}]}]}, {"do": "note", "text": "never"}]}""",
                "Give up", """
                        {"steps": [{"do": "note", "text": "giving up"}, {"do": "stop"}]}""",
                "Fails", """
                        {"takes": [{"name": "where", "type": "place"}], "steps": [{"do": "go_to", "place": {"arg": "where"}}, {"do": "note", "text": "not after the failure"}]}""",
                "Count", """
                        {"takes": [{"name": "n", "type": "number"}, {"name": "say", "type": "text"}],
                         "steps": [{"do": "repeat", "times": {"arg": "n"}, "steps": [{"do": "note", "text": {"arg": "say"}}]}]}""",
                "Rounds", """
                        {"steps": [{"do": "repeat", "times": 2, "steps": [{"do": "call", "routine": "Loops"}]}]}""",
                "Loops", """
                        {"steps": [{"do": "repeat", "times": 2, "steps": [{"do": "report", "text": "round", "value": {"loop_count": []}}]}]}""");

        List<String> tidy = run(TIDY, hh, l -> null);
        check("0.26.3 run: Tidy: Put away's store twice, each with what it was given, then Tidy's own report", tidy.equals(List.of(
                "store all #c:seeds at storage room", "store all Wheat at bunker", "report tidied", "done")), tidy);
        List<String> caught = run(TIDY, hh, l -> l.contains("Wheat") ? "no_room" : null);
        check("0.26.3 run: a failure inside: the called routine's own Try takes it first, and Tidy goes on", caught.equals(List.of(
                "store all #c:seeds at storage room", "store all Wheat at bunker FAILED no_room", "caught by try (no_room)",
                "report Couldn't put it away = no_room", "report tidied", "done")), caught);
        List<String> outside = run("""
                {"steps": [{"do": "try", "steps": [{"do": "call", "routine": "Fails", "with": {"where": "Field"}}],
                            "else": [{"do": "report", "text": "caught outside", "value": {"last_step_why": []}}]}, {"do": "note", "text": "after"}]}""", hh,
                l -> l.startsWith("go to") ? "no_way" : null);
        check("0.26.3 run: ... one the called routine doesn't take: the Try round the Call", outside.equals(List.of(
                "go to Field FAILED no_way", "caught by try (no_way)", "report caught outside = no_way", "note after", "done")), outside);
        List<String> early = run("""
                {"steps": [{"do": "try", "steps": [{"do": "call", "routine": "Early"}], "else": [{"do": "note", "text": "else"}]}, {"do": "note", "text": "went on"}]}""", hh, l -> null);
        check("0.26.3 run: a Return in a loop of a called routine ends that routine only, isn't a failure (no else), and the caller goes on",
                early.equals(List.of("note went on", "done")), early);
        List<String> rootReturn = run("""
                {"steps": [{"do": "note", "text": "one"}, {"do": "return"}, {"do": "note", "text": "two"}]}""", hh, l -> null);
        check("0.26.3 run: a Return in the routine that was run: the run ends, done (not stopped)", rootReturn.equals(List.of("note one", "done")), rootReturn);
        List<String> stop = run("""
                {"steps": [{"do": "call", "routine": "Give up"}, {"do": "note", "text": "not after stop"}]}""", hh, l -> null);
        check("0.26.3 run: a Stop in a called routine ends the whole run", stop.equals(List.of("note giving up", "stopped")), stop);
        List<String> count = run("""
                {"steps": [{"do": "call", "routine": "Count", "with": {"n": {"+": [1, 2]}, "say": "hi"}}]}""", hh, l -> null);
        check("0.26.3 run: a number and a text given: worked out at the call, read inside", count.equals(List.of("note hi", "note hi", "note hi", "done")), count);
        List<String> loops = run("""
                {"steps": [{"do": "call", "routine": "Rounds"}]}""", hh, l -> null);
        check("0.26.3 run: loop_count inside a called routine is of its own loops", loops.equals(List.of("report round = 1", "report round = 2",
                "report round = 1", "report round = 2", "done")), loops);

        // filling in
        Calls.Filled gone = Calls.fill(read("""
                {"steps": [{"do": "call", "routine": "Nobody"}]}"""), routines(hh));
        check("0.26.3 fill: a called routine that isn't there: routine_gone", !gone.ok() && "routine_gone".equals(gone.key()), gone);
        Calls.Filled mismatch = Calls.fill(read("""
                {"steps": [{"do": "call", "routine": "Put away", "with": {"what": "Wheat"}}]}"""), routines(hh));
        check("0.26.3 fill: a call that doesn't give what it takes: bad_call, saying what", !mismatch.ok() && "bad_call".equals(mismatch.key())
                && mismatch.why().contains("gives what") && mismatch.why().contains("takes what, where"), mismatch);
        Calls.Filled takes = Calls.fill(read(PUT_AWAY), routines(hh));
        check("0.26.3 fill: a routine that takes values, run by itself: bad_call", !takes.ok() && "bad_call".equals(takes.key()), takes);
        Map<String, String> loop = household("Ping", """
                {"steps": [{"do": "call", "routine": "Pong"}]}""", "Pong", """
                {"steps": [{"do": "note", "text": "x"}, {"do": "call", "routine": "Ping"}]}""");
        Calls.Filled round = Calls.fill(named(loop.get("Ping"), "Ping"), routines(loop));
        check("0.26.3 fill: a round: bad_call naming it", !round.ok() && "bad_call".equals(round.key()) && round.why().contains("Ping calls Pong calls Ping"), round);
        StringBuilder big = new StringBuilder("{\"steps\": [");
        for (int i = 0; i < 70; i++) big.append(i == 0 ? "" : ", ").append("{\"do\": \"note\", \"text\": \"n\"}");
        big.append("]}");
        Map<String, String> bigs = household("Big", big.toString());
        Calls.Filled limit = Calls.fill(read("""
                {"steps": [{"do": "call", "routine": "Big"}, {"do": "call", "routine": "Big"}, {"do": "call", "routine": "Big"}]}"""), routines(bigs));
        check("0.26.3 fill: three calls of a 71-piece routine: past 200 pieces filled in: limit", !limit.ok() && "limit".equals(limit.key()), limit);
        Calls.Filled filled = Calls.fill(read(TIDY), routines(hh));
        Program.Step first = filled.program().steps.getFirst();
        check("0.26.3 fill: a filled call keeps its routine and with, has the called steps and their hash; written, it says called_hash",
                filled.ok() && first.called().equals("Put away") && first.blocks.get("steps").size() == 1 && first.calledHash != null && first.calledHash.length() == 8
                        && ProgramJson.write(filled.program()).contains("\"called_hash\""), filled);
        List<String> filledLines = new ArrayList<>(); // the place given is written into the called steps
        for (Program.Step s : filled.program().allSteps()) if (s.kind.equals("store")) filledLines.add(Render.step(s));
        check("0.26.3 fill: ... its names written in", filledLines.equals(List.of("store all #c:seeds at storage room", "store all Wheat at bunker")), filledLines);
        List<Problem> again = Checker.check(read("""
                {"steps": [{"do": "call", "routine": "Tidy", "steps": [{"do": "look_around"}]}]}"""), lookup(hh));
        check("0.26.3 checker: a call with steps written but no called_hash: an error (a filled-in routine isn't for saving)", again.stream().anyMatch(Problem::error), again);
    }

    static void grid() {
        Program tidy = read(TIDY);
        check("0.26.3 grid: Tidy is laid out on a 9 × 9 grid", Layout.fit(tidy, 9), "");
        Program.Step c = tidy.steps.getFirst();
        check("0.26.3 grid: a Call's usual sides: what it gives above and below, the flow left and right", java.util.Arrays.equals(c.sides,
                new String[]{"with.what", "next", "with.where", "in"}) || c.sides[0] != null && c.sides[0].startsWith("with."), java.util.Arrays.toString(c.sides));
        Grid g = Grid.of(tidy);
        Grid.Piece cp = g.at(c.at[0], c.at[1]);
        check("0.26.3 grid: the Call piece holds its routine as a setting", cp != null && "Put away".equals(cp.value), cp == null ? null : cp.value);
        Grid.Read back = g.read("Tidy");
        check("0.26.3 grid: read back from the grid: the same routine", back.problems().stream().noneMatch(Problem::error)
                && noLayout(back.program()).equals(noLayout(read(TIDY))), back.problems() + " " + noLayout(back.program()));
        boolean usual = java.util.Arrays.equals(c.sides, Spec.usualCallSides(List.of("what", "where")));
        check("0.26.3 grid: written with its cells, a Call with its usual sides writes no sides", !usual || !ProgramJson.write(tidy).contains("\"sides\": {\"up\": \"with.what"),
                ProgramJson.write(tidy));

        Program put = read(PUT_AWAY);
        check("0.26.3 grid: Put away is laid out", Layout.fit(put, 9), "");
        Grid pg = Grid.of(put);
        boolean argItem = false, argPlace = false;
        for (Grid.Piece p : pg.cells.values()) {
            if (p.name.equals(Grid.ITEM) && "{what}".equals(p.value)) argItem = true;
            if (p.name.equals(Grid.ARG) && "where".equals(p.value)) argPlace = true;
        }
        check("0.26.3 grid: its item piece says {what}, its place is an arg piece that says where", argItem && argPlace, pg.cells.values().stream().map(p -> p.name + "=" + p.value).toList());
        Grid.Read pb = pg.read("Put away");
        pb.program().takes.addAll(put.takes);
        check("0.26.3 grid: ... and reads back the same (the editor keeps takes beside the grid)", noLayout(pb.program()).equals(noLayout(read(PUT_AWAY))),
                noLayout(pb.program()) + " vs " + noLayout(read(PUT_AWAY)));

        // a Call piece placed by hand: its routine set, a side for each value
        Grid h = new Grid();
        Grid.Piece start = new Grid.Piece(Grid.START, Grid.START);
        start.sides = Spec.usualStartSides();
        h.put(0, 1, start);
        Grid.Piece call = new Grid.Piece(Grid.STEP, "call");
        call.sides = Spec.usualCallSides(List.of("what", "where"));
        call.value = "Put away";
        h.put(1, 1, call);
        Grid.Piece what = new Grid.Piece(Grid.VALUE, Grid.ITEM);
        what.sides = Spec.usualItemSides(false);
        what.value = "#c:seeds";
        h.put(1, 0, what);
        Grid.Piece where = new Grid.Piece(Grid.VALUE, "const");
        where.sides = new String[]{"out", null, null, null};
        where.value = "storage room";
        h.put(1, 2, where);
        Grid.Read hr = h.read("By hand");
        Program.Step hs = hr.program().steps.isEmpty() ? null : hr.program().steps.getFirst();
        check("0.26.3 grid: a Call by hand reads: its routine, what (an item piece) and where (a text piece)", hs != null && hs.called().equals("Put away")
                && hs.with().keySet().equals(java.util.Set.of("what", "where")) && hs.with().get("where") instanceof Program.Const, hr.problems() + " " + (hs == null ? null : Render.step(hs)));
        List<Problem> hp = Checker.check(hr.program(), lookup(household("Put away", PUT_AWAY)));
        check("0.26.3 grid: ... and checks with no problems (an item piece is a name for what)", hp.isEmpty(), hp);
        Grid.Piece ret = new Grid.Piece(Grid.STEP, "return");
        ret.sides = Spec.usualSides("return");
        h.put(2, 1, ret);
        Program withReturn = h.read("By hand").program();
        check("0.26.3 grid: a Return piece after it reads as return", withReturn.steps.size() == 2 && withReturn.steps.get(1).kind.equals("return"), Render.lines(withReturn));
    }

    static Program named(String json, String name) {
        Program p = read(json);
        p.name = name;
        return p;
    }

    static void runSaved(String name) {
        Runner.runOnce(RoutineSelfTest.aya, name, RoutineStore.get(server).find(owner, name).now().json());
    }

    static String noLayout(Program p) {
        Program copy = ProgramJson.read(ProgramJson.write(p)).program();
        copy.clearLayout();
        copy.name = "";
        return ProgramJson.write(copy);
    }

    // ---- in the world, on Aya ----------------------------------------------------------------------------------

    static String why(JsonObject run) {
        return run != null && run.has("why") && run.get("why").isJsonObject() ? str(run.getAsJsonObject("why"), "key") : "";
    }

    static JsonObject runLine(List<JsonObject> lines, String routine) {
        return lines.stream().filter(o -> str(o, "kind").equals("run") && str(o, "routine").equals(routine)).findFirst().orElse(null);
    }

    static boolean ended() {
        return Errands.get(RoutineSelfTest.aya) == null && (!RoutineSelfTest.since("errand_done").isEmpty() || !RoutineSelfTest.since("errand_failed").isEmpty());
    }

    static void steps(ErrandSelfTest.Script u) {
        u.then("routines (0.26.3): calls, takes, arg, Return: the language", 5, RoutineCallsSelfTest::pure, () -> true, () -> {});

        u.then("routines (0.26.3): a routine called twice, each time with what it was given; the log says where each step came from", 1500, () -> {
            RoutineSelfTest.begin();
            RoutinePhase3SelfTest.since = level.getGameTime();
            RoutineSelfTest.save("rt look", """
                    {"takes": [{"name": "where", "type": "place"}, {"name": "label", "type": "text"}],
                     "steps": [{"do": "look_in", "place": {"arg": "where"}}, {"do": "report", "text": {"arg": "label"}}]}""");
            RoutineSelfTest.save("rt calls twice", """
                    {"steps": [{"do": "call", "routine": "rt look", "with": {"where": "rt shed", "label": "rt first"}},
                               {"do": "call", "routine": "rt look", "with": {"where": "rt shed", "label": "rt second"}},
                               {"do": "report", "text": "rt after"}]}""");
            runSaved("rt calls twice");
        }, RoutineCallsSelfTest::ended, () -> {
            List<String> said = RoutineSelfTest.since("routine_report").stream().filter(t -> t.contains("rt first") || t.contains("rt second") || t.contains("rt after")).toList();
            check("routines (0.26.3): ... rt first, rt second, rt after, in that order, and done", said.size() == 3 && said.get(0).contains("rt first")
                    && said.get(1).contains("rt second") && said.get(2).contains("rt after") && RoutineSelfTest.since("errand_failed").isEmpty(), said);
            List<JsonObject> ls = outcomeLines();
            List<JsonObject> looks = ls.stream().filter(o -> str(o, "kind").equals("step") && str(o, "op").equals("look_in")).toList();
            JsonObject call0 = looks.isEmpty() || !looks.getFirst().has("call") ? null : looks.getFirst().getAsJsonObject("call");
            check("routines (0.26.3): ... each look_in line has call: the routine, its steps_hash, its line there", looks.size() == 2 && call0 != null
                    && str(call0, "routine").equals("rt look") && str(call0, "steps_hash").length() == 8 && call0.has("line"), looks);
            JsonObject call1 = looks.size() < 2 || !looks.get(1).has("call") ? null : looks.get(1).getAsJsonObject("call");
            String own = local.maidbrain.outcomes.Outcomes.hash(RoutineStore.get(server).find(owner, "rt look").now().json());
            check("routines (0.26.4): ... and call.hash, the called routine's own hash as saved, the same for both calls (Planner's ask)",
                    call0 != null && call1 != null && str(call0, "hash").equals(own) && str(call1, "hash").equals(own), own + " " + looks);
            JsonObject run = runLine(ls, "rt calls twice");
            JsonObject def = ls.stream().filter(o -> str(o, "kind").equals("def") && str(o, "routine").equals("rt calls twice")).findFirst().orElse(null);
            check("routines (0.26.3): ... its def line has expanded (what ran) and steps_hash, the run line's steps_hash is that", run != null && def != null
                    && def.has("expanded") && str(def, "expanded").contains("called_hash") && str(def, "steps_hash").equals(str(run, "steps_hash")), def + " | " + run);
        });

        u.then("routines (0.26.3): a step that fails in a called routine: a Try round the Call takes it", 900, () -> {
            RoutineSelfTest.begin();
            RoutineSelfTest.save("rt go there", """
                    {"takes": [{"name": "where", "type": "place"}], "steps": [{"do": "go_to", "place": {"arg": "where"}}, {"do": "note", "text": "rt not after failing"}]}""");
            RoutineSelfTest.save("rt try round call", """
                    {"steps": [{"do": "try", "steps": [{"do": "call", "routine": "rt go there", "with": {"where": "rt nether"}}],
                                "else": [{"do": "report", "text": "rt caught outside", "value": {"last_step_why": []}}]}]}""");
            runSaved("rt try round call");
        }, RoutineCallsSelfTest::ended, () -> check("routines (0.26.3): ... caught, other_dim, the run done", RoutineSelfTest.since("routine_report").stream()
                .anyMatch(t -> t.contains("rt caught outside") && t.contains("other_dim")) && RoutineSelfTest.since("errand_failed").isEmpty()
                && RoutineSelfTest.journal("rt not after failing").isEmpty(), RoutineSelfTest.since("routine_report")));

        u.then("routines (0.26.3): Return ends the called routine and the caller goes on; a Stop in one ends the run", 900, () -> {
            RoutineSelfTest.begin();
            RoutineSelfTest.save("rt early", """
                    {"steps": [{"do": "if", "when": true, "then": [{"do": "return"}]}, {"do": "note", "text": "rt never after return"}]}""");
            RoutineSelfTest.save("rt give up", """
                    {"steps": [{"do": "stop"}]}""");
            RoutineSelfTest.save("rt return then stop", """
                    {"steps": [{"do": "call", "routine": "rt early"}, {"do": "report", "text": "rt went on"}, {"do": "call", "routine": "rt give up"},
                               {"do": "report", "text": "rt not after stop"}]}""");
            runSaved("rt return then stop");
        }, RoutineCallsSelfTest::ended, () -> {
            List<String> r = RoutineSelfTest.since("routine_report");
            check("routines (0.26.3): ... rt went on, not rt never after return, not rt not after stop", r.stream().anyMatch(t -> t.contains("rt went on"))
                    && r.stream().noneMatch(t -> t.contains("rt not after stop")) && RoutineSelfTest.journal("rt never after return").isEmpty(), r);
        });

        u.then("routines (0.26.3): a caller whose called routine is gone, or no longer fits: it doesn't start, and says why; saves warn", 900, () -> {
            RoutineSelfTest.begin();
            RoutinePhase3SelfTest.since = level.getGameTime();
            RoutineSelfTest.save("rt callee", """
                    {"steps": [{"do": "look_around"}]}""");
            RoutineSelfTest.save("rt caller", """
                    {"steps": [{"do": "call", "routine": "rt callee"}]}""");
            RoutineTools.Saved changed = RoutineTools.save(RoutineSelfTest.aya, "rt callee", """
                    {"takes": [{"name": "n", "type": "number"}], "steps": [{"do": "repeat", "times": {"arg": "n"}, "steps": [{"do": "look_around"}]}]}""", RoutineStore.YOU);
            check("routines (0.26.3): ... a change that the call no longer fits: saved, with a warning naming the caller", changed.saved() && changed.text().contains("\"rt caller\"")
                    && changed.text().contains("won't start"), changed.text());
            String refused = RoutineTools.run(RoutineSelfTest.aya, "rt callee", "once");
            check("routines (0.26.3): ... a routine that takes values can't be run by itself (routine_run)", refused.startsWith("Not started") && refused.contains("takes values"), refused);
            runSaved("rt caller");
        }, () -> Errands.get(RoutineSelfTest.aya) == null && !RoutineSelfTest.since("errand_failed").isEmpty(), () -> {
            JsonObject run = runLine(outcomeLines(), "rt caller");
            check("routines (0.26.3): ... the caller doesn't start: failed, bad_call", run != null && str(run, "outcome").equals("failed") && why(run).equals("bad_call"), run);
        });

        u.then("routines (0.26.3): ... and when the called routine is deleted: routine_gone", 900, () -> {
            RoutineSelfTest.begin();
            RoutinePhase3SelfTest.since = level.getGameTime();
            String warn = RoutineTools.callersWarning(RoutineSelfTest.aya, "rt callee", null);
            check("routines (0.26.3): ... deleting it would warn, naming the caller", warn != null && warn.contains("\"rt caller\""), warn);
            RoutineStore.get(server).delete(owner, "rt callee");
            runSaved("rt caller");
        }, () -> Errands.get(RoutineSelfTest.aya) == null && !RoutineSelfTest.since("errand_failed").isEmpty(), () -> {
            JsonObject run = runLine(outcomeLines(), "rt caller");
            check("routines (0.26.3): ... failed, routine_gone", run != null && str(run, "outcome").equals("failed") && why(run).equals("routine_gone"), run);
            List<String> bare = new ArrayList<>();
            for (String k : List.of("routine_gone", "bad_call")) {
                JsonObject w = new JsonObject();
                w.addProperty("key", k);
                com.google.gson.JsonArray a = new com.google.gson.JsonArray();
                a.add("rt words");
                w.add("args", a);
                String said = local.maidbrain.outcomes.TrackRecord.whyWords(w);
                if (said.isBlank() || said.contains("maidbrain.")) bare.add(k + ": " + said);
            }
            check("routines (0.26.3): ... routine_gone and bad_call have words in her track record", bare.isEmpty(), bare);
        });

        u.then("routines (0.26.3): renamed, a called routine is still found, and shown by its new name; routine_read filled in", 5, () -> {
            boolean renamed = RoutineStore.get(server).rename(owner, "rt look", "rt look again");
            String read = RoutineTools.read(RoutineSelfTest.aya, "rt calls twice");
            check("routines (0.26.3): ... the caller's JSON names it as it's called now", renamed && read.contains("\"routine\": \"rt look again\""), read);
            String filled = RoutineTools.readFilled(RoutineSelfTest.aya, "rt calls twice");
            check("routines (0.26.3): ... routine_read filled in: the called steps with the place written in, and their hash", filled.contains("called_hash")
                    && filled.contains("\"do\": \"look_in\"") && filled.contains("\"place\": \"rt shed\""), filled);
        }, () -> true, () -> {});
    }
}
