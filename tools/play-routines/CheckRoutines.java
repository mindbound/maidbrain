import local.maidbrain.routine.Calls;
import local.maidbrain.routine.Checker;
import local.maidbrain.routine.Layout;
import local.maidbrain.routine.Problem;
import local.maidbrain.routine.Program;
import local.maidbrain.routine.ProgramJson;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/**
 * Checks routine files the way the game does on import: ProgramJson.read, Checker.check against the planned
 * household (places, items, tasks), Calls.fill for routines that call others, and Layout.fit for grids 5, 6, 7, 9.
 * Usage: java CheckRoutines <dir>...  (every *.json under the dirs is one routine; all of them are the household's)
 */
public class CheckRoutines {
    static final Set<String> PLACES = new LinkedHashSet<>(List.of(
            // Planner's (planner/play-routines/README.md)
            "storage room", "Field", "bunker", "Far field", "bin", "drop-off", "Lookout Point", "cane patch", "sheep pen",
            // Core's
            "pantry", "pond", "animal pen", "crank", "door end", "loft", "Far camp", "sealed room", "empty hut",
            "Nether outpost"));
    static final Set<String> ITEMS = new HashSet<>(List.of(
            "Wheat", "Wheat Seeds", "Bread", "Diamond", "Sugar Cane", "Shears", "Bucket", "Milk Bucket", "Cod"));
    static final Map<String, Integer> CLASSES = Map.of("#c:seeds", 12, "#c:crops", 20, "#c:foods", 200,
            "#minecraft:fishes", 6, "#minecraft:wool", 16);
    static final List<String> TASKS = List.of("Idle", "Farm", "Fishing", "Breed", "Milk", "Shears", "Sugarcane",
            "Hand Crank", "Torch", "Feed", "Melon", "Cocoa");

    static Map<String, String> routines = new LinkedHashMap<>();

    static String key(String n) {
        return n.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ").trim();
    }

    static Checker.Lookup lookup(int grid) {
        return new Checker.Lookup() {
            public String place(String name) {
                for (String p : PLACES) if (key(p).equals(key(name).replaceAll("^(the|our|my|your) ", ""))) return p;
                return null;
            }
            public List<String> places() { return new ArrayList<>(PLACES); }
            public boolean item(String name) { return ITEMS.contains(name); }
            public String task(String name) {
                for (String t : TASKS) if (t.equalsIgnoreCase(name.trim())) return t;
                return null;
            }
            public List<String> tasks() { return TASKS; }
            public String taskProblem(String task) { return null; }
            public boolean containersKnown(String place) { return true; }
            public boolean seenAt(String item, String place) { return true; }
            public int grid() { return grid; }
            public int itemClass(String name) { return CLASSES.getOrDefault(name.trim(), -1); }
            public List<String> itemClasses() { return new ArrayList<>(CLASSES.keySet()); }
            public Calls.Found routine(String name) {
                for (Map.Entry<String, String> e : routines.entrySet()) if (key(e.getKey()).equals(key(name))) return new Calls.Found(e.getKey(), e.getValue());
                return null;
            }
            public List<String> routineNames() { return new ArrayList<>(routines.keySet()); }
        };
    }

    public static void main(String[] args) throws Exception {
        List<Path> files = new ArrayList<>();
        for (String a : args) try (var s = Files.walk(Path.of(a))) { s.filter(f -> f.toString().endsWith(".json")).sorted().forEach(files::add); }
        Map<Path, String> json = new LinkedHashMap<>();
        for (Path f : files) {
            String t = Files.readString(f, StandardCharsets.UTF_8);
            ProgramJson.Read r = ProgramJson.read(t);
            if (r.program() == null) { System.out.println("UNREADABLE " + f + ": " + r.problems()); continue; }
            routines.put(r.program().name, t);
            json.put(f, t);
        }
        int bad = 0;
        for (Map.Entry<Path, String> e : json.entrySet()) {
            ProgramJson.Read r = ProgramJson.read(e.getValue());
            Program p = r.program();
            List<Problem> probs = new ArrayList<>(r.problems());
            probs.addAll(Checker.check(p, lookup(9)));
            String filled = "";
            if (p.takes.isEmpty()) {
                Calls.Filled f = Calls.fill(p, n -> lookup(9).routine(n));
                filled = f.ok() ? " filled " + f.program().pieces() + " pieces" : " CALLS: " + f.key() + " " + f.why();
                if (!f.ok()) bad++;
            }
            String smallest = "none";
            for (int g : new int[]{5, 6, 7, 9}) {
                Program copy = ProgramJson.read(ProgramJson.write(p)).program();
                if (copy != null && Layout.fit(copy, g)) { smallest = g + "x" + g; break; }
            }
            long errs = probs.stream().filter(Problem::error).count();
            if (errs > 0 || smallest.equals("none")) bad++;
            System.out.printf("%-34s %3d pieces, smallest grid %-5s %d errors %d warnings%s%n", "\"" + p.name + "\"", p.pieces(), smallest,
                    errs, probs.size() - errs, filled);
            for (Problem q : probs) System.out.println("    " + (q.error() ? "ERROR " : "warn  ") + q.line());
        }
        System.out.println(bad == 0 ? "ALL OK" : bad + " PROBLEM(S)");
    }
}
