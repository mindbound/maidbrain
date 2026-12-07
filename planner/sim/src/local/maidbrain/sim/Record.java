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
    public final Mix hasBoxes = new Mix("a place has containers", 0, 0, Mix.Base.COIN);
    public final Mix finds = new Mix("a Take finds what she did not believe was there", 0, 0, Mix.Base.COIN);
    public final Mix first = new Mix("work: to the first gain", 1.5, 0.03, Mix.Base.LOG_UNIFORM);
    public final Mix next = new Mix("work: from one gain to the next", 0.5, 0.03, Mix.Base.LOG_UNIFORM);
    public final PerUnit gain = new PerUnit("work: a cut's gain");
    /** Half an advance at one in 2,000 crop-ticks, and half a change at one in a game day: stand-ins that the first counts outweigh. */
    public final Rate field = new Rate("a crop moving on a stage", 1.0 / 2000);
    public final Rate changed = new Rate("a container changed by someone else", 1.0 / 24000);
    /**
     * A second way a field can move on: a crop that is not ripe turns ripe outright, whatever its stage (a butterfly,
     * bone meal). Which of the two ways says a field better is weighed by their record, place by place: for each stretch
     * between two of her looks, how likely each made the crops that turned ripe in it ({@link #growthLog}).
     */
    public final Rate ripens = new Rate("a crop turning ripe outright", 1.0 / 20000);
    public final Map<String, double[]> growthLog = new HashMap<>();
    /** Walks left out of the fits because she was turned back on them, and from how many plans on that is taken to be so. */
    public int turnedBack;
    static final int TURNED_PLANS = 8, TURNED_SET_BACK = 3;
    /** By place and item name as asked: the ids a Take there got, counted. */
    public final Map<String, Map<String, Integer>> got = new HashMap<>();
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

    /** Reads a log's lines written before a game time into this record; what it kept between the lines of an earlier log is dropped first. */
    public Record read(Path file, long before) throws IOException {
        lastEnd.clear();
        lastOp.clear();
        lastField.clear();
        for (String line : Files.readAllLines(file)) {
            if (line.isBlank()) continue;
            JsonObject o = JsonParser.parseString(line).getAsJsonObject();
            if (o.has("t") && o.get("t").getAsLong() >= before) break;
            add(o);
        }
        return this;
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
            // A walk she was turned back on again and again (many plans, more than twice the way walked): a following maid
            // jumped back toward her master by another mod (2026-12-07). Not what a routine's walk is; counted, not learned from
            JsonObject path = o.has("path") && o.get("path").isJsonObject() ? o.getAsJsonObject("path") : null;
            // (from 0.26.8 the line counts it itself: path.set_back, the times she lost ground she had made; three is where she reports it)
            boolean turned = path != null && dist >= NEAR
                    && (num(path, "plans") >= TURNED_PLANS && num(path, "walked") >= 2 * dist || path.has("set_back") && num(path, "set_back") >= TURNED_SET_BACK);
            if (turned) turnedBack++;
            if (clean && !walkFailed && !turned && w.has("dist")) {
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
        if (!walkFailed && (op.equals("take") || op.equals("store") || op.equals("look_in")) && !place.isEmpty()) {
            hasBoxes.add(seq, why.equals("no_containers") ? 0 : 1, 1, "at|" + place, "place");
        }
        if (op.equals("take") && o.has("items") && o.getAsJsonObject("items").has("taken")) {
            for (Map.Entry<String, JsonElement> g : o.getAsJsonObject("items").getAsJsonObject("taken").entrySet()) {
                got.computeIfAbsent(place + "|", x -> new HashMap<>()).merge(g.getKey(), g.getValue().getAsInt(), Integer::sum);
            }
        }
        if (o.has("kinds") && op.equals("take")) {
            for (JsonElement e : o.getAsJsonArray("kinds")) {
                JsonObject k = e.getAsJsonObject();
                if (k.has("got") && k.get("got").isJsonObject()) {
                    for (Map.Entry<String, JsonElement> g : k.getAsJsonObject("got").entrySet()) {
                        got.computeIfAbsent(place + "|" + str(k, "item"), x -> new HashMap<>()).merge(g.getKey(), g.getValue().getAsInt(), Integer::sum);
                    }
                }
                if (!k.has("believed") || num(k, "believed") == 0) { // she went without believing it was there
                    finds.add(seq, num(k, "moved") > 0 ? 1 : 0, 1, "find|" + place + "|" + str(k, "item"), "find|" + place, "find");
                }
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
                    int moved = sum(begin) - sum(was), ripe = begin.length - 1, turned = begin[ripe] - was[ripe];
                    double unripe = (unripe(was) + unripe(begin)) / 2.0, gap = t0 - then;
                    if (moved >= 0 && turned >= 0 && unripe > 0) {
                        // which way of growing said this stretch better, each from what was known before it
                        Rate.Pred byStage = fieldOf(place, term), outright = ripensOf(place, term);
                        if (byStage.ticks() > 0 && outright.ticks() > 0) {
                            double a = 0, b = unripe(was) * (1 - Math.exp(-outright.mean() * gap));
                            for (int s = 0; s < ripe; s++) a += was[s] * atLeast(byStage.mean() * gap, ripe - s);
                            double[] log = growthLog.computeIfAbsent(place, k -> new double[2]);
                            log[0] += poisson(turned, a);
                            log[1] += poisson(turned, b);
                        }
                        field.add(seq, moved, unripe * gap, "field|" + place + "|" + term, "field|" + place, "field");
                        ripens.add(seq, turned, unripe * gap, "ripens|" + place + "|" + term + "|away", "ripens|" + place + "|" + term, "ripens|" + place, "ripens");
                    }
                }
            }
            lastField.put(place, new Object[] {end != null ? end : begin, t});
        }
        // `bag_left`: things left or entered her bag for another reason, so the line's gain is not what the work brought
        if (passed || !clean || (o.has("bag_left") && o.get("bag_left").getAsBoolean())) return;
        JsonObject g = o.has("gain") ? o.getAsJsonObject("gain") : new JsonObject();
        Set<String> known = items.computeIfAbsent(task + "|" + place, k -> new LinkedHashSet<>());
        known.addAll(g.keySet());
        // her cuts as the line counts them (0.26.6); before that, from her counts by stage, which runs short
        boolean counted = o.has("cuts");
        int cuts = counted ? (int) num(o, "cuts") : cuts(begin, end);
        boolean ready = !counted || (begin != null && cuts <= begin[begin.length - 1]); // every cut was of a crop ripe as she began
        if (counted && begin != null && end != null && begin.length == end.length) {
            // while she worked: the crops that turned ripe are her cuts and what the ripe count gained
            int ripe = begin.length - 1, turned = cuts + end[ripe] - begin[ripe];
            double unripe = (unripe(begin) + unripe(end)) / 2.0;
            if (turned >= 0 && unripe > 0 && num(o, "worked") > 0) {
                // kept apart from the stretches she is away: a field she works in is replanted as she goes, and what
                // ripens crops (a butterfly, her master with bone meal) need not keep the same hours as she does
                ripens.add(seq, turned, unripe * num(o, "worked"), "ripens|" + place + "|" + term + "|work", "ripens|" + place + "|" + term, "ripens|" + place, "ripens");
            }
        }
        if (cuts > 0) {
            for (String item : known) {
                gain.add(seq, g.has(item) ? g.get(item).getAsDouble() : 0, cuts, "gain|" + task + "|" + place + "|" + term + "|" + item, "gain|" + task + "|" + place + "|" + item,
                        "gain|" + task + "|" + item);
            }
        }
        if (o.has("gain_at")) {
            // to the first gain when a crop was ripe as she began; from one gain to the next when none had to ripen first
            JsonObject at = o.getAsJsonObject("gain_at");
            boolean ripe = begin == null || begin[begin.length - 1] > 0;
            if (ripe) first.add(seq, num(at, "first"), 1, "work|" + task + "|" + place, "work|" + task);
            // from one cut to the next she walks to the nearest ripe crop: the fewer are ripe, the farther apart they stand.
            // So the ticks between cuts are learned by that spread, and only from lines that count her crops
            if (ready && begin != null && cuts >= 2 && num(at, "last") > num(at, "first")) {
                next.add(seq, (num(at, "last") - num(at, "first")) / (cuts - 1), spread(begin), 0, "work|" + task + "|" + place, "work|" + task);
            }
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

    /** The logarithm of Poisson's chance of k at this mean. */
    private static double poisson(int k, double mean) {
        double m = Math.max(1e-6, mean);
        return k * Math.log(m) - m - Rate.Gamma.log(k + 1.0);
    }

    /** Poisson's chance of at least k at this mean. */
    private static double atLeast(double mean, int k) {
        double term = Math.exp(-mean), below = 0;
        for (int j = 0; j < k; j++) {
            below += term;
            term *= mean / (j + 1);
        }
        return Math.max(0, 1 - below);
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

    /** A crop turning ripe outright: while she is away from the field, or while she works in it. */
    public Rate.Pred ripensOf(String place, String term, boolean atWork) {
        return ripens.of("ripens|" + place + "|" + term + (atWork ? "|work" : "|away"), "ripens|" + place + "|" + term, "ripens|" + place, "ripens");
    }

    public Rate.Pred ripensOf(String place, String term) {
        return ripensOf(place, term, false);
    }

    /** The share of the weight on crops turning ripe outright, against growing a stage at a time; a half with nothing to go by. */
    public double outright(String place) {
        double[] log = growthLog.get(place);
        return log == null ? 0.5 : 1 / (1 + Math.exp(log[0] - log[1]));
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

    /** How far apart ripe crops stand, as a scale for the ticks between cuts: the root of crops to a ripe one. */
    public static double spread(int total, int ripe) {
        return Math.sqrt(Math.max(1, total) / (double) Math.max(1, ripe));
    }

    private static double spread(int[] stages) {
        int total = 0;
        for (int n : stages) total += n;
        return spread(total, stages[stages.length - 1]);
    }

    @Override
    public double workNext(Random r, String task, String place, double spread) {
        Mix.Pred p = next.of(spread, "work|" + task + "|" + place, "work|" + task);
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
    public double chanceContainers(String place) {
        Mix.Pred p = hasBoxes.of(1, "at|" + place, "place");
        return p.none() ? blind("a place's containers", 0) + none.chanceContainers(place) : p.chance();
    }

    @Override
    public double chanceFinds(String place, String item) {
        Mix.Pred p = finds.of(1, "find|" + place + "|" + item, "find|" + place, "find");
        return p.none() ? blind("a find", 0) + none.chanceFinds(place, item) : p.chance();
    }

    @Override
    public double ripeningAtWork(Random r, String place, String term) {
        Rate.Pred p = ripensOf(place, term, true);
        return p.ticks() > 0 || ripens.of("ripens").ticks() > 0 ? p.draw(r) : -1;
    }

    @Override
    public String likelyId(String place, String item, java.util.List<String> ids) {
        // under that name there; else what she has taken there under any name
        for (String key : new String[] {place + "|" + item, place + "|"}) {
            Map<String, Integer> seen = got.getOrDefault(key, Map.of());
            String best = null;
            for (String id : ids) if (seen.getOrDefault(id, 0) > (best == null ? 0 : seen.get(best))) best = id;
            if (best != null) return best;
        }
        return ids.get(0);
    }

    @Override
    public double[] growth(Random r, String place, String term) {
        return r.nextDouble() < outright(place) ? new double[] {0, ripensOf(place, term).draw(r)} : new double[] {fieldOf(place, term).draw(r), 0};
    }

    @Override
    public double changeRate(Random r, String place) {
        return changed.of("at|" + place, "container").draw(r);
    }
}
