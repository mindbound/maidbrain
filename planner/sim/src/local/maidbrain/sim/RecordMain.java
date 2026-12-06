package local.maidbrain.sim;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reads an outcome log into the record and prints what the record says (the step models' numbers, draft 2), or, with
 * --backtest, goes through the log once and says each step's ticks from the lines above it before reading the line.
 *
 * java -cp gson.jar:out local.maidbrain.sim.RecordMain LOG.jsonl [--backtest] [--from N]
 *
 * --from N: with --backtest, score only from the log's N-th line on (the lines before still teach).
 */
public final class RecordMain {
    public static void main(String[] args) throws Exception {
        if (args.length < 1) {
            System.err.println("usage: RecordMain LOG.jsonl [--backtest] [--from N]");
            System.exit(2);
        }
        boolean backtest = false;
        int from = 1;
        List<String> files = new ArrayList<>();
        for (int i = 0; i < args.length; i++) {
            if (args[i].equals("--backtest")) backtest = true;
            else if (args[i].equals("--cases")) cases = true;
            else if (args[i].equals("--from")) from = Integer.parseInt(args[++i]);
            else files.add(args[i]);
        }
        Map<String, List<Case>> groups = new LinkedHashMap<>();
        int[] counts = new int[2];
        for (String file : files) {
            List<JsonObject> lines = new ArrayList<>();
            for (String line : Files.readAllLines(Path.of(file))) if (!line.isBlank()) lines.add(JsonParser.parseString(line).getAsJsonObject());
            if (backtest) backtest(lines, from, groups, counts);
            else report(lines);
        }
        if (backtest) table(files.size(), from, groups, counts);
    }

    // What the record says

    static void report(List<JsonObject> lines) {
        Record r = new Record();
        for (JsonObject o : lines) r.add(o);
        System.out.printf("%d lines, %d of them steps; the mod at the end: %s%n", r.lines, r.steps, r.mod.isEmpty() ? "not said" : r.mod);
        System.out.println("A figure is given as its middle and the range that holds 8 in 10; * marks one that rests mostly on a wider level.");
        System.out.println();
        System.out.println("WALKS: ticks, at the distance the route was usually walked over");
        for (String k : r.pace.keys()) {
            if (!k.startsWith("route|")) continue;
            String[] ft = k.substring(6).split(">", 2);
            double covered = r.pace.scale(k);
            Mix.Pred p = r.walkOf(ft[0], ft[1], covered + Record.ARRIVE);
            row(k.substring(6), r.pace.count(k), p, r.thinWalk(p, ft[0]), "over " + Math.round(covered + Record.ARRIVE) + " blocks");
        }
        System.out.println("WALKS: ticks for 20 blocks walked, to a place from anywhere, and over all her walks");
        for (String k : r.pace.keys()) if (k.startsWith("to|")) row(k.substring(3), r.pace.count(k), r.pace.of(20, k, "walk"), "");
        row("any walk", r.pace.count("walk"), r.pace.of(20, "walk"), "");
        Mix.Pred f = r.fail.of(1, "walk");
        System.out.printf("  a walk failing: %d of %d; said for the next: %.3f %s%n", ones(r.fail, "walk"), r.fail.count("walk"), f.chance(), r.failKeys);
        System.out.println("CONTAINERS: ticks at them, after the walk");
        for (String k : r.atBoxes.keys()) if (k.contains("|")) row(k, r.atBoxes.count(k), r.atBoxes.of(1, k, k.substring(0, k.indexOf('|')), "boxes"), "");
        System.out.println("  ... and told how many she opens (step | place | opened)");
        for (String k : r.atBoxesBy.keys()) {
            String[] p = k.split("\\|");
            if (p.length == 3 && !k.startsWith("opened")) row(k, r.atBoxesBy.count(k), r.atBoxesBy.of(1, k, p[0] + "|" + p[2], "opened|" + p[2]), "");
            // (the version's own level is left out here: the row is the place's, under any version)
        }
        System.out.println("BETWEEN ACTIONS: ticks from one step's end to the next one's start, by the step before");
        for (String k : r.between.keys()) if (k.startsWith("after|")) row(k.substring(6), r.between.count(k), r.between.of(1, k, "between"), "");
        if (r.tail.count("tail") > 0) row("after the last step", r.tail.count("tail"), r.tail.of(1, "tail"), "");
        if (r.look.count("look") > 0) row("a look around", r.look.count("look"), r.look.of(1, "look"), "");
        System.out.println("WORK AS: ticks to the first gain, and from one gain to the next (task | place)");
        for (String k : r.first.keys()) if (k.split("\\|").length == 3) row("first, " + k.substring(5), r.first.count(k), r.first.of(1, k, k.substring(0, k.lastIndexOf('|'))), "");
        if (r.turnedBack > 0) System.out.println("  walks left out, she was turned back on them (many plans, twice the way walked): " + r.turnedBack);
        for (String k : r.next.keys()) if (k.split("\\|").length == 3) row("next, " + k.substring(5), r.next.count(k), r.next.of(1, k, k.substring(0, k.lastIndexOf('|'))), " (a ripe crop in each: times the root of crops to a ripe one)");
        System.out.println("WORK AS: what a cut gains (task | place | term | item); the cuts are an estimate from her counts by stage");
        for (String k : r.gain.keys()) {
            String[] p = k.split("\\|");
            if (p.length != 5) continue;
            PerUnit.Pred g = r.gain.of(k, "gain|" + p[1] + "|" + p[2] + "|" + p[4], "gain|" + p[1] + "|" + p[4]);
            System.out.printf("  %-58s %5.2f a cut, spread %.2f, over %.0f cuts%s%n", k.substring(5), g.mean(), g.spread(), g.levels()[0][2], g.thin() ? " *" : "");
        }
        System.out.println("THE FIELD: a crop's advances in 1,000 ticks, between her looks (place | term)");
        for (String k : r.field.keys()) {
            String[] p = k.split("\\|");
            if (p.length != 3) continue;
            Rate.Pred g = r.field.of(k, "field|" + p[1], "field");
            System.out.printf("  %-58s %5.2f (%.2f to %.2f), from %.0f advances in %.0f crop-ticks%s%n", k.substring(6), 1000 * g.mean(), 1000 * g.quantile(0.1), 1000 * g.quantile(0.9), g.events(),
                    g.ticks(), g.thin() ? " *" : "");
        }
        System.out.println("THE FIELD: a crop turning ripe outright, in 1,000 ticks; and the weight on that way of growing against a stage at a time");
        for (String k : r.ripens.keys()) {
            String[] p = k.split("\\|");
            if (p.length != 3) continue;
            Rate.Pred g = r.ripensOf(p[1], p[2], false), at = r.ripensOf(p[1], p[2], true);
            System.out.printf("  %-58s %5.2f (%.2f to %.2f) while she is away, from %.0f in %.0f crop-ticks; weight %.2f%s%n", k.substring(7), 1000 * g.mean(), 1000 * g.quantile(0.1),
                    1000 * g.quantile(0.9), g.events(), g.ticks(), r.outright(p[1]), g.thin() ? " *" : "");
            System.out.printf("  %-58s %5.2f (%.2f to %.2f) while she works there, from %.0f in %.0f crop-ticks%s%n", "", 1000 * at.mean(), 1000 * at.quantile(0.1), 1000 * at.quantile(0.9),
                    at.events(), at.ticks(), at.thin() ? " *" : "");
        }
        System.out.println("CONTAINERS CHANGED BY SOMEONE ELSE: changes in a game day (24,000 ticks), by place");
        for (String k : r.changed.keys()) {
            if (!k.startsWith("at|")) continue;
            Rate.Pred g = r.changed.of(k, "container");
            System.out.printf("  %-58s %5.3f (%.3f to %.3f), from %.0f changes in %.0f ticks away%s%n", k.substring(3), 24000 * g.mean(), 24000 * g.quantile(0.1), 24000 * g.quantile(0.9), g.events(),
                    g.ticks(), g.thin() ? " *" : "");
        }
    }

    private static int ones(Mix m, String key) {
        Mix.Pred p = m.of(1, key);
        int n = m.count(key);
        double yes = 0, all = 0;
        for (Mix.Atom a : p.atoms()) {
            all += a.w();
            if (a.x() > 0.5) yes += a.w();
        }
        return all > 0 ? (int) Math.round(n * yes / all) : 0;
    }

    private static void row(String name, int n, Mix.Pred p, String note) {
        row(name, n, p, p.thin(), note);
    }

    private static void row(String name, int n, Mix.Pred p, boolean thin, String note) {
        if (p.none()) return;
        System.out.printf("  %-58s %4d  %7.1f (%.1f to %.1f)%s %s%n", name, n, p.middle(), p.quantile(0.1), p.quantile(0.9), thin ? " *" : "", note);
    }

    /** With --cases: each walk and each visit to containers on a line of its own, as it was said. */
    static boolean cases;

    private static String told(Mix.Pred p) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < p.keys().length; i++) b.append(i > 0 ? "; " : "").append(p.keys()[i]).append(" n=").append(p.counts()[i]).append(String.format(" w=%.2f", p.weights()[i]));
        return b.toString();
    }

    // Each step said before its line is read

    private record Case(double said, double taken, boolean inside) {}

    /** One log, with a record of its own; the cases go into {@code groups}, and lines and skipped steps into {@code counts}. */
    static void backtest(List<JsonObject> lines, int from, Map<String, List<Case>> groups, int[] counts) {
        Record r = new Record();
        Map<String, double[]> runSaid = new HashMap<>();
        int n = 0, skipped = 0;
        for (JsonObject o : lines) {
            n++;
            String kind = str(o, "kind");
            boolean score = n >= from;
            if (kind.equals("step")) {
                String in = str(o, "in"), op = str(o, "op"), place = str(o, "place");
                long ticks = (long) num(o, "ticks");
                boolean clean = num(o, "paused") == 0 && !o.has("passed");
                boolean done = str(o, "outcome").equals("done");
                double[] sum = runSaid.computeIfAbsent(in, k -> new double[] {0, 0});
                if (clean && r.lastEnd(in) >= 0) {
                    long gap = (long) num(o, "t") - ticks - r.lastEnd(in);
                    Mix.Pred b = r.betweenOf(r.lastOp(in));
                    if (!b.none()) {
                        if (score && gap >= 0 && gap <= 200) put(groups, "between two steps", b, gap);
                        sum[0] += b.middle();
                    } else sum[0] += r.none.between;
                }
                Double said = null, saidTold = null;
                double walked = 0, walkTold = Double.NaN;
                Mix.Pred walk = null;
                boolean failed = o.has("why") && Record.WALK_KEYS.contains(str(o.getAsJsonObject("why"), "key"));
                if (o.has("walk") && !failed) {
                    JsonObject w = o.getAsJsonObject("walk");
                    walked = num(w, "actual");
                    double dist = num(w, "dist");
                    walk = r.walkOf(str(w, "from"), Record.to(op, place), dist);
                    if (clean && score && w.has("dist")) {
                        if (walk.none()) put(groups, dist >= Record.NEAR ? "a walk: nothing on record" : "a walk of no length: nothing on record", null, walked);
                        else if (dist < Record.NEAR) put(groups, "a walk of no length", walk, walked);
                        else {
                            if (cases) System.out.printf("  line %3d %-14s walk over %3.0f: said %6.1f (%.1f to %.1f), took %4.0f   [%s]%n", n, op, dist, walk.middle(), walk.quantile(0.1), walk.quantile(0.9), walked, told(walk));
                            put(groups, "A WALK'S TICKS", walk, walked);
                            String level = walk.keys()[walk.level()];
                            put(groups, "  ... mostly by " + (level.startsWith("=") ? "the same route's ticks" : level.startsWith("route|") ? "her pace on the same route"
                                    : level.startsWith("to|") ? "her pace to the same place" : "her pace over all her walks"), walk, walked);
                            double estimate = w.has("partial") && !w.get("partial").getAsBoolean() ? num(w, "expected") : 0;
                            Mix.Pred told = estimate > 0 ? r.walkOf(str(w, "from"), Record.to(op, place), dist, estimate) : walk;
                            put(groups, "A WALK'S TICKS, told the pathfinder's estimate", told, walked);
                            if (cases && estimate > 0) System.out.printf("  line %3d %-14s   estimate %4.0f: said %6.1f (%.1f to %.1f), took %4.0f   [%s]%n", n, op, estimate, told.middle(), told.quantile(0.1), told.quantile(0.9), walked, told(told));
                            walkTold = told.middle();
                        }
                    }
                }
                double walkSaid = walk == null ? 0 : walk.none() ? num(o.getAsJsonObject("walk"), "dist") < Record.NEAR ? 0 : Double.NaN : walk.middle();
                if (o.has("opened") && (op.equals("take") || op.equals("store") || op.equals("look_in")) && !failed) {
                    double at = Math.max(0, ticks - walked);
                    Mix.Pred any = r.boxesOf(op, place, 0), told = r.boxesOf(op, place, (int) num(o, "opened"));
                    if (clean && score) {
                        if (any.none()) put(groups, "at the containers: nothing on record", null, at);
                        else put(groups, "AT THE CONTAINERS, not told how many she opens", any, at);
                        if (cases && !any.none()) System.out.printf("  line %3d %-14s at %d containers: said %6.1f, took %4.0f   [%s]%n", n, op, (int) num(o, "opened"), any.middle(), at, told(any));
                        if (!told.none()) put(groups, "  ... told how many she opens", told, at);
                    }
                    said = any.none() ? Double.NaN : walkSaid + any.middle();
                    if (!told.none() && clean && done && score) saidTold = (Double.isNaN(walkTold) ? walkSaid : walkTold) + told.middle();
                } else if (op.equals("go_to") || op.equals("come_to_master")) {
                    said = walkSaid;
                    if (!Double.isNaN(walkTold)) saidTold = walkTold;
                } else if (op.equals("look_around")) {
                    Mix.Pred l = r.look.of(1, "look");
                    said = l.none() ? Double.NaN : l.middle();
                } else if (op.equals("stay") || (op.equals("work_as") && !o.has("until") && !o.has("passed"))) {
                    said = num(o, "asked");
                }
                if (said == null || !done || !clean) sum[1] = 1; // a step this way of saying cannot say: its run is left out below
                else if (Double.isNaN(said)) {
                    sum[1] = 1;
                    if (score) skipped++;
                } else {
                    sum[0] += said;
                    if (score) groups.computeIfAbsent("A STEP'S TICKS", k -> new ArrayList<>()).add(new Case(said, ticks, true));
                    if (score) groups.computeIfAbsent("A STEP'S TICKS, told the estimate and how many she opens", k -> new ArrayList<>()).add(new Case(saidTold == null ? said : saidTold, ticks, true));
                }
            } else if (kind.equals("run") || kind.equals("errand")) {
                double[] sum = runSaid.remove(str(o, "id"));
                if (sum != null && sum[1] == 0 && score && str(o, "outcome").equals("done") && num(o, "paused") == 0) {
                    Mix.Pred t = r.tail.of(1, "tail");
                    groups.computeIfAbsent("A WHOLE RUN (its steps added up)", k -> new ArrayList<>()).add(new Case(sum[0] + (t.none() ? 0 : t.middle()), num(o, "ticks"), true));
                    if (cases) System.out.printf("  line %3d %-6s %-22s said %7.1f, took %5.0f (%+.1f%%)%n", n, kind, str(o, "routine").isEmpty() ? str(o, "errand") : str(o, "routine"), sum[0] + (t.none() ? 0 : t.middle()),
                            num(o, "ticks"), 100 * (sum[0] + (t.none() ? 0 : t.middle()) - num(o, "ticks")) / Math.max(1, num(o, "ticks")));
                }
            }
            r.add(o);
        }
        counts[0] += lines.size();
        counts[1] += skipped;
    }

    static void table(int files, int from, Map<String, List<Case>> groups, int[] counts) {
        int skipped = counts[1];
        System.out.printf("%d logs, %d lines; each log scored from its line %d on. Said minus taken, in ticks.%n", files, counts[0], from);
        System.out.printf("%-52s %5s %7s %11s %11s %7s %s%n", "What was said", "cases", "middle", "half within", "9 in 10 in", "worst", "inside its 8-in-10 range");
        for (Map.Entry<String, List<Case>> e : groups.entrySet()) {
            List<Case> c = e.getValue();
            double[] err = c.stream().mapToDouble(x -> x.said - x.taken).sorted().toArray();
            double[] abs = c.stream().mapToDouble(x -> Math.abs(x.said - x.taken)).sorted().toArray();
            long inside = c.stream().filter(Case::inside).count();
            boolean ranged = !e.getKey().startsWith("A STEP") && !e.getKey().startsWith("A WHOLE") && !e.getKey().contains("nothing on record");
            System.out.printf("%-52s %5d %7.1f %11.1f %11.1f %7.1f %s%n", e.getKey(), c.size(), q(err, 0.5), q(abs, 0.5), q(abs, 0.9), abs[abs.length - 1],
                    ranged ? inside + " of " + c.size() : "");
        }
        if (skipped > 0) System.out.println(skipped + " steps had nothing on record to be said from, and are not in the step and run rows.");
    }

    private static void put(Map<String, List<Case>> groups, String name, Mix.Pred p, double taken) {
        double said = p == null ? 0 : p.middle();
        boolean inside = p != null && taken >= p.quantile(0.1) - 0.5 && taken <= p.quantile(0.9) + 0.5;
        groups.computeIfAbsent(name, k -> new ArrayList<>()).add(new Case(said, taken, inside));
    }

    private static double q(double[] sorted, double p) {
        if (sorted.length == 0) return Double.NaN;
        double at = p * (sorted.length - 1);
        int lo = (int) Math.floor(at), hi = (int) Math.ceil(at);
        return sorted[lo] + (sorted[hi] - sorted[lo]) * (at - lo);
    }

    private static String str(JsonObject o, String k) {
        return o.has(k) && o.get(k).isJsonPrimitive() ? o.get(k).getAsString() : "";
    }

    private static double num(JsonObject o, String k) {
        return o.has(k) && o.get(k).isJsonPrimitive() ? o.get(k).getAsDouble() : 0;
    }
}
