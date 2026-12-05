package local.maidbrain.sim;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * The record (the design's section 8): what her outcome log says of how long things take, how they end and what
 * they bring, rebuilt by reading the log from the start. It keeps nothing the lines do not hold, so two readings of
 * one file give one record. Every quantity is kept at several levels and mixed by record ({@link Mix}, {@link Rate},
 * {@link PerUnit}); where no line says anything, the stand-in's figure is given and counted in {@link #blind}.
 */
public final class Record implements Numbers {
    /** As in `Errands`: she counts as arrived within this many blocks, so a walk covers that much less than the distance. */
    static final double ARRIVE = 2.5;
    /** A walk shorter than this is not a matter of pace: she is there, or as good as. */
    static final double NEAR = 3;
    static final Set<String> WALK_KEYS = Set.of("no_way", "too_long", "other_dim", "no_way_master", "no_way_home");

    public final StandIn none = new StandIn();
    public final Mix pace = new Mix("a walk's ticks", 1.5, 0.03, Mix.Base.LOG_UNIFORM);
    public final Mix near = new Mix("a walk of no length", 1.5, 0.03, Mix.Base.LOG_UNIFORM);
    public final Mix fail = new Mix("a walk failing", 0, 0, Mix.Base.COIN);
    public final Mix atBoxes = new Mix("ticks at the containers", 1.5, 0.03, Mix.Base.LOG_UNIFORM);
    public final Mix atBoxesBy = new Mix("ticks at the containers, by how many she opens", 1.5, 0.03, Mix.Base.LOG_UNIFORM);
    public final Mix between = new Mix("between actions", 0, 0, Mix.Base.GEOMETRIC);
    public final Mix tail = new Mix("after the last action", 0, 0, Mix.Base.GEOMETRIC);
    public final Mix look = new Mix("a look around", 1.5, 0.03, Mix.Base.LOG_UNIFORM);
    public final Mix first = new Mix("work: to the first gain", 1.5, 0.03, Mix.Base.LOG_UNIFORM);
    public final Mix next = new Mix("work: from one gain to the next", 0.5, 0.03, Mix.Base.LOG_UNIFORM);
    public final PerUnit gain = new PerUnit("work: a cut's gain");
    /** Half an advance at one in 2,000 crop-ticks, and half a change at one in a game day: stand-ins that the first counts outweigh. */
    public final Rate field = new Rate("a crop moving on a stage", 1.0 / 2000);
    public final Rate changed = new Rate("a container changed by someone else", 1.0 / 24000);
    /** Why walks failed, counted; the items a task has gained at a place. */
    public final Map<String, Integer> failKeys = new LinkedHashMap<>();
    public final Map<String, Set<String>> items = new HashMap<>();
    /** Questions answered with a stand-in because no line said anything, by quantity. */
    public final Map<String, Integer> blind = new LinkedHashMap<>();
    public long lines, steps;
    public String mod = "";

    private long seq;
    private final Map<String, long[]> lastEnd = new HashMap<>();
    private final Map<String, String> lastOp = new HashMap<>();
    private final Map<String, Object[]> lastField = new HashMap<>();

    public static Record read(Path file, long before) throws IOException {
        Record r = new Record();
        for (String line : Files.readAllLines(file)) {
            if (line.isBlank()) continue;
            JsonObject o = JsonParser.parseString(line).getAsJsonObject();
            if (o.has("t") && o.get("t").getAsLong() >= before) break;
            r.add(o);
        }
        return r;
    }

    /** When the last step of this run or errand ended, or -1; and what kind of step it was. */
    public long lastEnd(String in) {
        long[] e = lastEnd.get(in);
        return e == null ? -1 : e[0];
    }

    public String lastOp(String in) {
        return lastOp.get(in);
    }

    // What a line teaches

    public void add(JsonObject o) {
        lines++;
        seq++;
        String kind = str(o, "kind");
        if (kind.equals("version")) mod = str(o, "mod");
        else if (kind.equals("run") || kind.equals("errand")) run(o);
        else if (kind.equals("step")) step(o);
    }

    private void run(JsonObject o) {
        long[] end = lastEnd.remove(str(o, "id"));
        lastOp.remove(str(o, "id"));
        if (end != null && num(o, "paused") == 0) tail.add(seq, Math.max(0, num(o, "t") - end[0]), 1, "tail");
    }

    private void step(JsonObject o) {
        steps++;
        String op = str(o, "op"), in = str(o, "in"), place = str(o, "place"), outcome = str(o, "outcome");
        long t = (long) num(o, "t"), ticks = (long) num(o, "ticks");
        boolean clean = num(o, "paused") == 0, passed = o.has("passed");
        String why = o.has("why") && o.get("why").isJsonObject() ? str(o.getAsJsonObject("why"), "key") : "";
        if (clean && !passed && lastEnd.containsKey(in)) {
            long gap = (t - ticks) - lastEnd.get(in)[0];
            if (gap >= 0 && gap <= 200) between.add(seq, gap, 1, "after|" + lastOp.get(in), "between");
        }
        if (!passed) {
            lastEnd.put(in, new long[] {t});
            lastOp.put(in, op);
        }
        double walked = 0;
        boolean walkFailed = WALK_KEYS.contains(why);
        if (o.has("walk")) {
            JsonObject w = o.getAsJsonObject("walk");
            double dist = num(w, "dist");
            walked = num(w, "actual");
            String from = str(w, "from"), to = to(op, place);
            String route = from.isEmpty() ? null : "route|" + from + ">" + to;
            if (dist >= NEAR) {
                fail.add(seq, walkFailed ? 1 : 0, 1, route, "to|" + to, "walk");
                if (walkFailed) failKeys.merge(why, 1, Integer::sum);
            }
            if (clean && !walkFailed && w.has("dist")) {
                // a route's ticks as they were under this version of the mod and under any; then her pace on the route,
                // to the place from anywhere, and over all her walks
                // (and, where the question comes with the pathfinder's estimate, her ticks for each tick it said, under this version)
                if (dist >= NEAR) pace.add(seq, walked, covered(dist), w.has("partial") && !w.get("partial").getAsBoolean() ? num(w, "expected") : 0, chain(from, to));
                else near.add(seq, walked, 1, "to|" + to, "walk");
            }
        }
        if (clean && !walkFailed && o.has("opened") && (op.equals("take") || op.equals("store") || op.equals("look_in"))) {
            int opened = (int) num(o, "opened");
            double at = Math.max(0, ticks - walked);
            atBoxes.add(seq, at, 1, op + "|" + place, op, "boxes");
            atBoxesBy.add(seq, at, 1, mod + "|" + op + "|" + place + "|" + opened, op + "|" + place + "|" + opened, op + "|" + opened, "opened|" + opened);
        }
        if (clean && op.equals("look_around") && outcome.equals("done")) look.add(seq, ticks, 1, "look");
        if (o.has("kinds") && op.equals("take")) {
            for (JsonElement e : o.getAsJsonArray("kinds")) {
                JsonObject k = e.getAsJsonObject();
                if (!k.has("believed") || !k.has("found") || !k.has("age")) continue;
                changed.add(seq, num(k, "believed") != num(k, "found") ? 1 : 0, num(k, "age"), "at|" + place, "container");
            }
        }
        if (o.has("boxes") && op.equals("store")) {
            for (JsonElement e : o.getAsJsonArray("boxes")) {
                JsonObject k = e.getAsJsonObject();
                if (!k.has("age") || !k.has("kinds") || !k.has("same")) continue;
                changed.add(seq, num(k, "same") < num(k, "kinds") ? 1 : 0, num(k, "age"), "at|" + place, "container");
            }
        }
        if (op.equals("work_as")) work(o, place, t, ticks, clean, passed);
    }

    private void work(JsonObject o, String place, long t, long ticks, boolean clean, boolean passed) {
        String task = str(o, "task"), term = str(o, "term");
        int[] begin = stages(o, "crops"), end = stages(o, "crops_end");
        if (begin != null) {
            // The field between her looks: from her count as the last work there ended to her count as this one begins.
            Object[] last = lastField.get(place);
            long t0 = t - ticks;
            if (last != null) {
                int[] was = (int[]) last[0];
                long then = (Long) last[1];
                if (was.length == begin.length && t0 > then) {
                    int moved = sum(begin) - sum(was);
                    double unripe = (unripe(was) + unripe(begin)) / 2.0;
                    if (moved >= 0 && unripe > 0) field.add(seq, moved, unripe * (t0 - then), "field|" + place + "|" + term, "field|" + place, "field");
                }
            }
            lastField.put(place, new Object[] {end != null ? end : begin, t});
        }
        // `bag_left`: things left or entered her bag for another reason, so the line's gain is not what the work brought
        if (passed || !clean || (o.has("bag_left") && o.get("bag_left").getAsBoolean())) return;
        JsonObject g = o.has("gain") ? o.getAsJsonObject("gain") : new JsonObject();
        Set<String> known = items.computeIfAbsent(task + "|" + place, k -> new LinkedHashSet<>());
        known.addAll(g.keySet());
        int cuts = cuts(begin, end);
        if (cuts > 0) {
            for (String item : known) {
                gain.add(seq, g.has(item) ? g.get(item).getAsDouble() : 0, cuts, "gain|" + task + "|" + place + "|" + term + "|" + item, "gain|" + task + "|" + place + "|" + item,
                        "gain|" + task + "|" + item);
            }
        }
        if (o.has("gain_at")) {
            JsonObject at = o.getAsJsonObject("gain_at");
            first.add(seq, num(at, "first"), 1, "work|" + task + "|" + place, "work|" + task);
            if (cuts >= 2 && num(at, "last") > num(at, "first")) next.add(seq, (num(at, "last") - num(at, "first")) / (cuts - 1), 1, "work|" + task + "|" + place, "work|" + task);
        }
    }

    /**
     * How many crops she cut, from her own counts by stage as the work began and ended: a cut takes a crop from ripe
     * to the first stage, so the stages' sum falls by the ripe stage for each. An estimate: crops that grew
     * meanwhile hide cuts, and it comes out low (in the test world, where the truth is known, by one cut in four
     * on works of a fixed length). A count of her cuts on the line itself is asked of Core.
     */
    static int cuts(int[] begin, int[] end) {
        if (begin == null || end == null || begin.length != end.length || begin.length < 2) return 0;
        int ripe = begin.length - 1;
        return Math.max(Math.max(0, begin[ripe] - end[ripe]), (int) Math.ceil(Math.max(0, sum(begin) - sum(end)) / (double) ripe));
    }

    private static int sum(int[] stages) {
        int s = 0;
        for (int i = 0; i < stages.length; i++) s += i * stages[i];
        return s;
    }

    private static int unripe(int[] stages) {
        int s = 0;
        for (int i = 0; i < stages.length - 1; i++) s += stages[i];
        return s;
    }

    /** A line's crops by stage: the first crop's counts (one kind of crop at a place, so far). */
    private static int[] stages(JsonObject o, String field) {
        if (!o.has(field) || !o.getAsJsonObject(field).has("stages")) return null;
        JsonElement s = o.getAsJsonObject(field).get("stages");
        if (s.isJsonObject()) {
            if (s.getAsJsonObject().size() == 0) return null;
            s = s.getAsJsonObject().entrySet().iterator().next().getValue();
        }
        JsonArray a = s.getAsJsonArray();
        int[] out = new int[a.size()];
        for (int i = 0; i < out.length; i++) out[i] = a.get(i).getAsInt();
        return out;
    }

    static String to(String op, String place) {
        return !place.isEmpty() ? place : op.equals("come_to_master") || op.equals("hand_over") ? "@master" : "@" + op;
    }

    /** The level that says a route's ticks as they were, under one version of the mod or under any. */
    private static String same(String route, String mod) {
        return route == null ? null : "=" + route + (mod == null ? "" : "|" + mod);
    }

    /** A walk's levels, narrowest first. */
    private String[] chain(String from, String to) {
        String route = from == null || from.isEmpty() ? null : "route|" + from + ">" + to;
        // (the estimate's levels are kept by the mod's version: what the estimate takes in has changed with releases)
        return new String[] {same(route, mod), same(route, null), route == null ? null : "~" + route + "|" + mod, route, "~to|" + to + "|" + mod, "to|" + to, "~walk|" + mod, "walk"};
    }

    static double covered(double dist) {
        return Math.max(1, dist - ARRIVE);
    }

    private static String str(JsonObject o, String k) {
        return o.has(k) && o.get(k).isJsonPrimitive() ? o.get(k).getAsString() : "";
    }

    private static double num(JsonObject o, String k) {
        return o.has(k) && o.get(k).isJsonPrimitive() ? o.get(k).getAsDouble() : 0;
    }

    // What it says

    public Mix.Pred walkOf(String from, String to, double blocks) {
        return walkOf(from, to, blocks, 0);
    }

    /** A walk's ticks; {@code estimate}: the pathfinder's, above 0 when the question comes with one (in the game it will). */
    public Mix.Pred walkOf(String from, String to, double blocks, double estimate) {
        return blocks >= NEAR ? pace.of(covered(blocks), estimate, chain(from, to)) : near.of(1, "to|" + to, "walk");
    }

    /** Whether what is said of a walk rests mostly on walks other than this route's (or, from no named place, other than walks to this place). */
    public boolean thinWalk(Mix.Pred p, String from) {
        int own = 0;
        for (String k : p.keys()) if (from == null || from.isEmpty() ? k.contains("to|") : k.contains("route|")) own++;
        return p.thin(own);
    }

    public Mix.Pred boxesOf(String op, String place, int opened) {
        return opened >= 1 ? atBoxesBy.of(1, mod + "|" + op + "|" + place + "|" + opened, op + "|" + place + "|" + opened, op + "|" + opened, "opened|" + opened)
                : atBoxes.of(1, op + "|" + place, op, "boxes");
    }

    public Mix.Pred betweenOf(String after) {
        return between.of(1, "after|" + after, "between");
    }

    public Rate.Pred fieldOf(String place, String term) {
        return field.of("field|" + place + "|" + term, "field|" + place, "field");
    }

    public PerUnit.Pred gainOf(String task, String place, String term, String item) {
        return gain.of("gain|" + task + "|" + place + "|" + term + "|" + item, "gain|" + task + "|" + place + "|" + item, "gain|" + task + "|" + item);
    }

    private int blind(String what, int standIn) {
        blind.merge(what, 1, Integer::sum);
        return standIn;
    }

    private static int whole(double x) {
        return (int) Math.max(0, Math.round(x));
    }

    @Override
    public int walk(Random r, String from, String to, double blocks) {
        Mix.Pred p = walkOf(from, to.isEmpty() ? "@master" : to, blocks);
        if (p.none()) return blocks >= NEAR ? blind("walk", none.walk(r, from, to, covered(blocks))) : 0;
        return whole(p.draw(r));
    }

    @Override
    public String walkFails(Random r, String from, String to) {
        String dest = to.isEmpty() ? "@master" : to;
        Mix.Pred p = fail.of(1, from == null || from.isEmpty() ? null : "route|" + from + ">" + dest, "to|" + dest, "walk");
        if (p.none() || r.nextDouble() >= p.chance()) return null;
        int total = 0;
        for (int n : failKeys.values()) total += n;
        if (total == 0) return "no_way";
        int pick = r.nextInt(total);
        for (Map.Entry<String, Integer> e : failKeys.entrySet()) if ((pick -= e.getValue()) < 0) return e.getKey();
        return "no_way";
    }

    @Override
    public int boxes(Random r, String op, String place, int opened) {
        Mix.Pred p = boxesOf(op, place, opened);
        if (p.none() && opened >= 1) p = boxesOf(op, place, 0);
        return p.none() ? blind("boxes", none.boxes(r, op, place, opened)) : whole(p.draw(r));
    }

    @Override
    public int lookAround(Random r) {
        Mix.Pred p = look.of(1, "look");
        return p.none() ? blind("look around", none.lookAround(r)) : whole(p.draw(r));
    }

    @Override
    public int between(Random r, String after) {
        Mix.Pred p = betweenOf(after);
        return p.none() ? blind("between", none.between(r, after)) : whole(p.draw(r));
    }

    @Override
    public int workFirst(Random r, String task, String place) {
        Mix.Pred p = first.of(1, "work|" + task + "|" + place, "work|" + task);
        return p.none() ? blind("work: first", none.workFirst(r, task, place)) : whole(p.draw(r));
    }

    @Override
    public double workNext(Random r, String task, String place) {
        Mix.Pred p = next.of(1, "work|" + task + "|" + place, "work|" + task);
        return p.none() ? blind("work: next", none.workNext) : Math.max(1, p.draw(r));
    }

    @Override
    public Map<String, Integer> workGain(Random r, String task, String place, String term) {
        Map<String, Integer> out = new LinkedHashMap<>();
        Set<String> known = items.get(task + "|" + place);
        if (known == null) {
            for (Map.Entry<String, Set<String>> e : items.entrySet()) if (e.getKey().startsWith(task + "|")) known = e.getValue();
        }
        if (known == null) {
            blind("work: gain", 0);
            return none.workGain(r, task, place, term);
        }
        for (String item : known) {
            int got = gainOf(task, place, term, item).draw(r);
            if (got > 0) out.put(item, got);
        }
        return out;
    }

    @Override
    public double fieldRate(Random r, String place, String term) {
        return fieldOf(place, term).draw(r);
    }

    @Override
    public double changeRate(Random r, String place) {
        return changed.of("at|" + place, "container").draw(r);
    }
}
