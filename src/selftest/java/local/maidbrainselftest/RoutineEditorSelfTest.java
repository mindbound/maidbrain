package local.maidbrainselftest;

import static local.maidbrainselftest.RoutinePhase3SelfTest.read;
import static local.maidbrainselftest.SelfTest.check;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import local.maidbrain.routine.Checker;
import local.maidbrain.routine.Grid;
import local.maidbrain.routine.Layout;
import local.maidbrain.routine.LayoutKeep;
import local.maidbrain.routine.Problem;
import local.maidbrain.routine.Program;
import local.maidbrain.routine.ProgramJson;
import local.maidbrain.routine.Render;
import local.maidbrain.routine.Spec;
import local.maidbrain.routines.RoutineStore;
import local.maidbrain.routines.RoutineView;
import local.maidbrain.routines.SharedRoutines;

/**
 * 0.26.4, routines phase 3's parts 6 and 7: the editor (a crossing connector, the layout kept when steps are added or
 * removed in the JSON view) and sharing routines between worlds. The language parts without a world; sharing on Aya.
 */
final class RoutineEditorSelfTest {
    private RoutineEditorSelfTest() {}

    static final String THREE = """
            {"routine": "Three", "steps": [{"do": "go_to", "place": "Field"}, {"do": "look_around"}, {"do": "report", "text": "done"}]}""";

    static Program laid(String json) {
        Program p = read(json);
        if (!Layout.fit(p, 9)) throw new IllegalStateException("doesn't fit");
        return p;
    }

    static Program.Step step(Program p, String kind) {
        for (Program.Step s : p.allSteps()) if (s.kind.equals(kind)) return s;
        return null;
    }

    static String at(Program.Step s) {
        return s == null || s.at == null ? "-" : s.at[0] + "," + s.at[1];
    }

    static boolean hasConnectorAt(Program p, int[] at) {
        return p.connectors.stream().anyMatch(c -> Arrays.equals(c.at(), at));
    }

    static List<Problem> errors(Program p) {
        return Checker.check(p, RoutinePhase3SelfTest.LOOKUP).stream().filter(Problem::error).toList();
    }

    static void pure() {
        crossing();
        keep();
        stepsHash();
    }

    /** 0.26.5 (Planner's find in 0.26.4): a run's steps hash isn't moved by a called routine's notes or layout. */
    static void stepsHash() {
        java.util.Map<String, String> plain = RoutineCallsSelfTest.household("Put away", RoutineCallsSelfTest.PUT_AWAY);
        Program noted = read(RoutineCallsSelfTest.PUT_AWAY);
        noted.notes = new Program.Notes();
        noted.notes.achieves = "what it puts away is away";
        Layout.fit(noted, 9);
        java.util.Map<String, String> changed = RoutineCallsSelfTest.household("Put away", ProgramJson.write(noted));
        local.maidbrain.routine.Calls.Filled a = local.maidbrain.routine.Calls.fill(read(RoutineCallsSelfTest.TIDY), RoutineCallsSelfTest.routines(plain));
        local.maidbrain.routine.Calls.Filled b = local.maidbrain.routine.Calls.fill(read(RoutineCallsSelfTest.TIDY), RoutineCallsSelfTest.routines(changed));
        Program.Step ca = a.program().steps.getFirst(), cb = b.program().steps.getFirst();
        check("0.26.5 steps hash: a called routine given notes and cells: its own hash (call.hash) moves, its steps' (called_hash) and the run's steps hash don't",
                a.ok() && b.ok() && !ca.calledRoutineHash.equals(cb.calledRoutineHash) && ca.calledHash.equals(cb.calledHash)
                        && ProgramJson.stepsOnly(a.program()).equals(ProgramJson.stepsOnly(b.program()))
                        && ProgramJson.write(b.program()).contains("\"called_routine_hash\""),
                ca.calledRoutineHash + "/" + cb.calledRoutineHash + " " + ca.calledHash + "/" + cb.calledHash);
    }

    /** A wire across another in one cell. */
    static void crossing() {
        // Start (0,2) → crossing (1,2) → A (2,2); A's next down → turn (2,3) → turn (1,3) → up through the crossing → B (1,1)
        Grid g = new Grid();
        Grid.Piece start = new Grid.Piece(Grid.START, Grid.START);
        start.sides = Spec.usualStartSides();
        g.put(0, 2, start);
        Grid.Piece cross = new Grid.Piece(Grid.CONNECTOR, Grid.CONNECTOR);
        cross.sides = new String[]{Grid.WIRE, Grid.WIRE, Grid.WIRE, Grid.WIRE};
        g.put(1, 2, cross);
        Grid.Piece a = new Grid.Piece(Grid.STEP, "look_around");
        a.sides = new String[]{null, null, "next", "in"};
        g.put(2, 2, a);
        Grid.Piece t1 = new Grid.Piece(Grid.CONNECTOR, Grid.CONNECTOR);
        t1.sides = new String[]{Grid.WIRE, null, null, Grid.WIRE};
        g.put(2, 3, t1);
        Grid.Piece t2 = new Grid.Piece(Grid.CONNECTOR, Grid.CONNECTOR);
        t2.sides = new String[]{Grid.WIRE, Grid.WIRE, null, null};
        g.put(1, 3, t2);
        Grid.Piece bb = new Grid.Piece(Grid.STEP, "note");
        bb.sides = new String[]{"text", null, "in", null};
        g.put(1, 1, bb);
        Grid.Piece text = new Grid.Piece(Grid.VALUE, "const");
        text.sides = new String[]{null, null, "out", null};
        text.value = "after the crossing";
        g.put(1, 0, text);
        Grid.Read r = g.read("Crossing");
        List<String> lines = Render.lines(r.program());
        check("0.26.4 crossing: a wire across another in one cell reads straight through, both ways", r.problems().stream().noneMatch(Problem::error)
                && lines.equals(List.of("look around", "note \"after the crossing\"")), r.problems() + " " + lines);
        long here = r.program().connectors.stream().filter(c -> c.at()[0] == 1 && c.at()[1] == 2).count();
        check("0.26.4 crossing: ... it's two connectors in one cell (left to right, down to up), one piece", here == 2
                && r.program().pieces() == 1 + 2 + 1 + 3, here + " " + r.program().pieces());
        Program back = read(ProgramJson.write(r.program()));
        Grid again = Grid.of(back);
        check("0.26.4 crossing: ... written and read again, the grid has the crossing (a wire on every side) and reads the same",
                Grid.crossing(again.at(1, 2)) && Render.lines(again.read("Crossing").program()).equals(lines), again.at(1, 2) == null ? null : Arrays.toString(again.at(1, 2).sides));
        List<Problem> laidOut = Checker.check(back, RoutinePhase3SelfTest.LOOKUP).stream().filter(q -> q.message().contains("two pieces in one cell")).toList();
        check("0.26.4 crossing: ... the checker takes two crossing wires in one cell", laidOut.isEmpty(), laidOut);
        Program bad = read("""
                {"routine": "Bad", "start_at": [0, 1], "connectors": [{"at": [1, 1], "from": "left", "to": "right"}, {"at": [1, 1], "from": "left", "to": "up"}],
                 "steps": [{"do": "look_around", "at": [2, 1]}]}""");
        check("0.26.4 crossing: ... but not two wires that don't cross straight", Checker.check(bad, RoutinePhase3SelfTest.LOOKUP).stream()
                .anyMatch(q -> q.error() && q.message().contains("two pieces in one cell")), "");
    }

    /** The layout kept through steps added and removed. */
    static void keep() {
        Program old = laid(THREE);
        Program.Step go = step(old, "go_to"), look = step(old, "look_around"), rep = step(old, "report");

        Program removed = read("""
                {"routine": "Three", "steps": [{"do": "go_to", "place": "Field"}, {"do": "report", "text": "done"}]}""");
        boolean k1 = LayoutKeep.keep(old, removed, 9);
        check("0.26.4 layout kept: a step removed: the others keep their cells, a connector carries the wire through its cell",
                k1 && at(step(removed, "go_to")).equals(at(go)) && at(step(removed, "report")).equals(at(rep)) && hasConnectorAt(removed, look.at)
                        && errors(removed).isEmpty(), k1 + " " + at(step(removed, "go_to")) + " " + at(step(removed, "report")) + " " + ProgramJson.write(removed));

        Program appended = read("""
                {"routine": "Three", "steps": [{"do": "go_to", "place": "Field"}, {"do": "look_around"}, {"do": "report", "text": "done"},
                  {"do": "note", "text": "and a note"}]}""");
        boolean k2 = LayoutKeep.keep(old, appended, 9);
        Program.Step note = step(appended, "note");
        check("0.26.4 layout kept: a step added at the end: placed where the last one's wire goes, the rest as they were",
                k2 && at(step(appended, "go_to")).equals(at(go)) && at(step(appended, "look_around")).equals(at(look)) && at(step(appended, "report")).equals(at(rep))
                        && note != null && note.at != null && note.params.get("text").at != null && errors(appended).isEmpty(),
                k2 + " note at " + at(note) + " " + ProgramJson.write(appended));

        Program replaced = read("""
                {"routine": "Three", "steps": [{"do": "go_to", "place": "Field"}, {"do": "stay", "hours": 0.5}, {"do": "report", "text": "done"}]}""");
        boolean k3 = LayoutKeep.keep(old, replaced, 9);
        check("0.26.4 layout kept: a step replaced by another: the new one takes its cell, its hours beside it",
                k3 && at(step(replaced, "stay")).equals(at(look)) && step(replaced, "stay").params.get("hours").at != null && at(step(replaced, "report")).equals(at(rep))
                        && errors(replaced).isEmpty(), k3 + " " + ProgramJson.write(replaced));

        Program squeezed = read("""
                {"routine": "Three", "steps": [{"do": "go_to", "place": "Field"}, {"do": "look_around"}, {"do": "note", "text": "between"},
                  {"do": "report", "text": "done"}]}""");
        boolean k4 = LayoutKeep.keep(old, squeezed, 9);
        check("0.26.4 layout kept: a step added between two that touch: no room on the wire, so it isn't kept (laid out again)",
                !k4 && !squeezed.laidOut(), k4);

        Program valued = read("""
                {"routine": "Three", "steps": [{"do": "go_to", "place": "Field"}, {"do": "look_around"},
                  {"do": "report", "text": "done", "value": {"in_bag": "Wheat"}}, {"do": "note", "text": "end"}]}""");
        boolean k5 = LayoutKeep.keep(old, valued, 9);
        Program.Step rv = step(valued, "report");
        check("0.26.4 layout kept: a kept step given a new part: its value placed beside it, its text where it was",
                k5 && at(rv).equals(at(rep)) && rv.params.get("value").at != null && Arrays.equals(rv.params.get("text").at, rep.params.get("text").at)
                        && errors(valued).isEmpty(), k5 + " " + ProgramJson.write(valued));

        Program body = read("""
                {"routine": "Three", "steps": [{"do": "go_to", "place": "Field"}, {"do": "look_around"}, {"do": "report", "text": "done"},
                  {"do": "repeat", "times": 2, "steps": [{"do": "note", "text": "x"}]}]}""");
        check("0.26.4 layout kept: a new step with steps of its own: laid out again", !LayoutKeep.keep(old, body, 9), "");

        Program values = read("""
                {"routine": "Three", "steps": [{"do": "go_to", "place": "Field"}, {"do": "look_around"}, {"do": "report", "text": "done, really"}]}""");
        check("0.26.4 layout kept: only a value changed: everything stays (as since 0.17.4)", LayoutKeep.keep(old, values, 9)
                && at(step(values, "report")).equals(at(rep)), ProgramJson.write(values));
    }

    // ---- sharing between worlds, on Aya ------------------------------------------------------------------------

    static void clearShared() {
        try (java.util.stream.Stream<Path> fs = Files.isDirectory(SharedRoutines.folder()) ? Files.list(SharedRoutines.folder()) : java.util.stream.Stream.empty()) {
            for (Path f : fs.toList()) if (f.getFileName().toString().endsWith(".json")) Files.deleteIfExists(f);
        } catch (java.io.IOException e) {
            check("sharing: the shared folder clears", false, e);
        }
    }

    static void steps(ErrandSelfTest.Script u) {
        u.then("routines (0.26.4): crossing connector, layout kept: the language", 5, RoutineEditorSelfTest::pure, () -> true, () -> {});

        u.then("routines (0.26.4): sharing a routine writes it and the routines it calls; importing one brings in those this world lacks", 5, () -> {
            clearShared();
            var aya = RoutineSelfTest.aya;
            var server = ErrandSelfTest.server;
            java.util.UUID owner = ErrandSelfTest.owner;
            RoutineStore st = RoutineStore.get(server);
            SharedRoutines.Done shared = SharedRoutines.share(aya, "rt calls twice");
            Path main = SharedRoutines.folder().resolve("rt calls twice.json"), callee = SharedRoutines.folder().resolve("rt look again.json");
            String mainText = "";
            try {
                mainText = Files.isRegularFile(main) ? Files.readString(main, StandardCharsets.UTF_8) : "";
            } catch (java.io.IOException e) {
                mainText = e.toString();
            }
            check("routines (0.26.4): ... Share writes the routine and the one it calls (by the name it has now), and says so", shared.ok()
                    && Files.isRegularFile(main) && Files.isRegularFile(callee) && mainText.contains("\"routine\": \"rt look again\"")
                    && shared.text().contains("with \"rt look again\" (which it calls)"), shared.text() + " | " + mainText);
            check("routines (0.26.4): ... the editor's list of shared routines has both", RoutineView.state(aya).shared().containsAll(List.of("rt calls twice", "rt look again")),
                    RoutineView.state(aya).shared());
            SharedRoutines.Done again = SharedRoutines.share(aya, "rt calls twice");
            check("routines (0.26.4): ... sharing again replaces the files, and says so", again.ok() && again.text().contains("replaced the shared"), again.text());

            st.delete(owner, "rt look again");
            int was = st.find(owner, "rt calls twice").now().n();
            SharedRoutines.Done in = SharedRoutines.importShared(aya, "rt calls twice");
            RoutineStore.Entry look = st.find(owner, "rt look again");
            check("routines (0.26.5): ... importing it: the next version of the one of its name here (the user's choice), the routine it calls brought in under its own name",
                    in.ok() && in.name().equals("rt calls twice") && st.find(owner, "rt calls twice").now().n() == was + 1
                            && st.find(owner, "rt calls twice").versions().size() >= 2 && look != null && in.text().contains("as the next version of the one here")
                            && in.text().contains("with \"rt look again\" (which it calls)"), in.text() + " " + in.problems());
            SharedRoutines.Done in2 = SharedRoutines.importShared(aya, "rt calls twice");
            check("routines (0.26.5): ... importing it again: the same, so no new version; the one it calls is here now, left as it is", in2.ok()
                    && st.find(owner, "rt calls twice").now().n() == was + 1 && in2.text().contains("the same as the one here")
                    && in2.text().contains("Already here, left as they are: \"rt look again\""), in2.text());

            try {
                Files.writeString(SharedRoutines.folder().resolve("rt by hand.json"), "{\"steps\": [{\"do\": \"look_around\"}]}", StandardCharsets.UTF_8);
            } catch (java.io.IOException e) {
                check("routines (0.26.4): ... a file written by hand", false, e);
            }
            SharedRoutines.Done hand = SharedRoutines.importShared(aya, "rt by hand");
            check("routines (0.26.4): ... a .json put there by hand, without a routine name, is named by its file and imports", hand.ok() && st.find(owner, "rt by hand") != null,
                    hand.text());
            SharedRoutines.Done none = SharedRoutines.importShared(aya, "rt nothing like it");
            check("routines (0.26.4): ... one that isn't there: not imported, and said", !none.ok() && none.text().contains("no shared routine"), none.text());
            check("routines (0.26.4): ... a file name for a name Windows wouldn't take", SharedRoutines.fileName("a/b:c?. ").equals("a_b_c_.json"),
                    SharedRoutines.fileName("a/b:c?. "));
            clearShared();
        }, () -> true, () -> {});
    }
}
