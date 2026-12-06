package local.maidbrain.sim;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import local.maidbrain.routine.Calls;
import local.maidbrain.routine.Interp;
import local.maidbrain.routine.Program;
import local.maidbrain.routine.ProgramJson;
import local.maidbrain.routine.Render;
import local.maidbrain.routine.Spec;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * One try: a routine played out from what she believes, in a world as it may be (the design's section 4). The loop
 * restates `routines/Runner.tick`, pure: the calls are filled in, the mod's own interpreter is asked for the next
 * thing, an action is turned into errand steps as `Runner.build` turns it and carried out by the step models, and its
 * result goes back with `Interp.actionEnded`. Nothing of the interpreter is copied.
 *
 * It writes imagined lines in the outcome log's shape. They never go into her outcome log.
 */
public final class SimRun {
    /** As in `Runner`: reports and notes worked through in a tick, and how often a waiting condition is asked. */
    static final int SAYS_PER_TICK = 16, WAIT_CHECK = 20;
    /** As in `Errands`: she counts as arrived within this many blocks. */
    static final double ARRIVE = 2.5;
    /** How often what she sees of the field she works in reaches her memory (her passive glances). */
    static final int GLANCE = 10;
    /** 0.26.7: every way is seen within this many ticks of a task; and how often her farm task may be nudged. */
    static final int COVER = 60, NUDGE = 20;
    /**
     * The share of a field a passing glance takes in while she works: her head follows the crop she works on, and only
     * what lies within 60 degrees either side of it goes into her memory (`senses.centreAngle`), a third of the way round.
     */
    static final double SEE = 1.0 / 3;
    /** As in `Runner.untilLook`: four quarter turns of `Errands.LOOK_TICKS` (15). */
    static final int LOOK = 60;
    /**
     * TLM 1.5.3's own pacing of a farm task (`MaidCheckRateTask` as `MaidMoveToBlockTask` sets it, MAX_DELAY_TIME 120):
     * after a search for something to do, the next one comes 120 to 239 ticks later, or 5 ticks after her hands are
     * free again when the search found something.
     */
    static final int SEARCH_WAIT = 120, SEARCH_SOON = 5;
    /** What she has seen of each crop of the field she is at (its stage), or null. */
    private int[] seen;
    /** As in `Outcomes`: her bag is looked at every 20 worked ticks, so a line's first gain is the look that saw it, up to this much late. */
    static final int GAIN_LOOK = 20;

    public final Beliefs b;
    public final World w;
    final Numbers n;
    final Random rnd;
    final long seed;
    final Calls.Routines routines;
    final Program root;
    final String rootText;
    Program p;
    /** Ticks since the run began. */
    long t;
    public final List<JsonObject> lines = new ArrayList<>();
    final Map<String, Integer> taken = new LinkedHashMap<>(), stored = new LinkedHashMap<>(), given = new LinkedHashMap<>();
    /** What she took in this run and still carries, by item id (what a Store of "taken" puts away). */
    final Map<String, Integer> carried = new LinkedHashMap<>();
    private final String runId;
    private int seq;
    /** A failed step's line, waiting for the piece after it: taken, it says by what. */
    private JsonObject pending;

    public record End(String outcome, String key, String why, long ticks, int actions) {}

    public SimRun(String routineText, Calls.Routines routines, Beliefs beliefs, World world, Numbers numbers, long seed) {
        this.rootText = routineText;
        this.root = ProgramJson.read(routineText).program();
        this.routines = routines;
        this.b = beliefs;
        this.w = world;
        this.n = numbers;
        this.seed = seed;
        this.rnd = new Random(mix(seed));
        this.runId = "r-sim-" + Long.toHexString(seed);
    }

    /**
     * A seed stirred (SplitMix64's last step): java.util.Random started from seeds next to each other gives first
     * draws next to each other, so tries seeded 1, 2, 3 would all begin with nearly the same number.
     */
    static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    // The loop

    public End run() {
        if (root == null) return end(null, "failed", "bad_call", "the routine can't be read");
        Calls.Filled f = Calls.fill(root, routines);
        if (!f.ok()) return end(null, "failed", f.key(), f.why());
        p = f.program();
        Interp.State st = Interp.State.start();
        SimEnv env = new SimEnv(this);
        for (int ticks = 0; ticks < 1_000_000; ticks++) {
            st.values = 0;
            boolean acted = false;
            for (int i = 0; i < SAYS_PER_TICK && !acted; i++) {
                w.advance(t);
                Interp.Next next = Interp.next(p, st, env);
                settle(next, st);
                if (next instanceof Interp.PlaceStep ps) {
                    placeStep(ps);
                } else if (next instanceof Interp.Say) {
                    // a report or a note: no time, nothing changes
                } else if (next instanceof Interp.Passed ps) {
                    if (ps.step().kind.equals("work_as")) passed(ps.step());
                } else if (next instanceof Interp.Later) {
                    break;
                } else if (next instanceof Interp.Done) {
                    return end(st, "done", null, null);
                } else if (next instanceof Interp.Failed fl) {
                    return end(st, "failed", fl.key(), fl.why());
                } else if (next instanceof Interp.Action a) {
                    act(a, st, env);
                    t += n.between(rnd, a.step().kind);
                    acted = true;
                }
            }
            if (!acted) t++;
        }
        return end(st, "failed", "limit", "the try did not end");
    }

    /** As the game settles a failed step's line: the piece after it took the failure (and by what), or the run fails. */
    private void settle(Interp.Next next, Interp.State st) {
        if (pending != null) {
            if (next instanceof Interp.Failed) {
                pending = null;
            } else if (st.failure == null) {
                if (st.caught != null) pending.addProperty("caught", st.caught);
                pending = null;
            }
        }
        st.caught = null;
    }

    private End end(Interp.State st, String outcome, String key, String why) {
        JsonObject o = new JsonObject();
        o.addProperty("v", 1);
        o.addProperty("id", runId);
        stamp(o);
        o.addProperty("kind", "run");
        String name = root == null ? "" : root.name;
        String hash = Calls.hash8(rootText);
        o.addProperty("what", name + " (" + hash + ")");
        o.addProperty("routine", name);
        o.addProperty("hash", hash);
        if (p != null) o.addProperty("steps_hash", Calls.hash8(ProgramJson.stepsOnly(p)));
        o.addProperty("as", "once");
        o.addProperty("outcome", outcome);
        if (key != null) o.add("why", why(key, why));
        o.addProperty("ticks", t);
        o.addProperty("paused", 0);
        int actions = st == null ? 0 : st.actions;
        o.addProperty("actions", actions);
        o.add("bag", counts(b.bag));
        JsonObject items = new JsonObject();
        if (!taken.isEmpty()) items.add("taken", counts(taken));
        if (!stored.isEmpty()) items.add("stored", counts(stored));
        if (!given.isEmpty()) items.add("given", counts(given));
        if (items.size() > 0) o.add("items", items);
        mark(o);
        lines.add(o);
        return new End(outcome, key, why, t, actions);
    }

    // An action, as `Runner.start` and `Runner.build` handle it

    enum Type { GO_TO, GO_TO_MASTER, TAKE, STORE, LOOK, LOOK_AROUND, WAIT, WORK, GIVE }

    record Want(String item, int count) {}

    record EStep(Type type, String place, String mode, List<Want> items, long ticks, String task) {}

    /** The action's errand steps; or why it can't start (a key); or, with neither, nothing to do. */
    record Built(List<EStep> steps, String key, String why, String skipped) {
        static Built no(String key, String why) {
            return new Built(List.of(), key, why, null);
        }

        static Built skip(String note) {
            return new Built(List.of(), null, null, note);
        }
    }

    Built build(Interp.Action a) {
        List<EStep> steps = new ArrayList<>();
        Beliefs.Place place = null;
        if (a.place() != null) {
            place = b.place(a.place());
            if (place == null) return Built.no("place_gone", "\"" + a.place() + "\" isn't one of the household's places any more");
        }
        long ticks = Math.max(20, Math.round(a.hours() * 1000));
        String at = place == null ? null : place.name;
        switch (a.step().kind) {
            case "go_to" -> steps.add(new EStep(Type.GO_TO, at, "", List.of(), 0, null));
            case "come_to_master" -> steps.add(new EStep(Type.GO_TO_MASTER, null, "", List.of(), 0, null));
            case "stay", "wait_until" -> steps.add(new EStep(Type.WAIT, b.place, "", List.of(), ticks, null));
            case "look_around" -> steps.add(new EStep(Type.LOOK_AROUND, b.place, "", List.of(), 0, null));
            case "look_in" -> {
                steps.add(new EStep(Type.GO_TO, at, "", List.of(), 0, null));
                steps.add(new EStep(Type.LOOK, at, "", List.of(), 0, null));
            }
            case "take" -> {
                List<Want> items = new ArrayList<>();
                for (Program.Stack s : a.items().stacks()) items.add(new Want(s.item(), Math.max(0, s.count())));
                if (items.isEmpty()) return Built.skip("nothing left to take: done");
                steps.add(new EStep(Type.GO_TO, at, "", List.of(), 0, null));
                steps.add(new EStep(Type.TAKE, at, "keep", items, 0, null));
            }
            case "store" -> {
                Program.Items its = a.items();
                List<Want> items = new ArrayList<>();
                String mode = "listed";
                if (its.isSpecial()) {
                    mode = its.special().equals("taken") ? "taken" : "all";
                    if (mode.equals("taken") && stillCarried() == 0) return Built.skip("nothing she took is left to put away: skipped");
                } else {
                    List<String> missing = new ArrayList<>();
                    boolean noneOfAll = true;
                    for (Program.Stack s : its.stacks()) {
                        int have = b.inBag(s.item());
                        if (have <= 0) {
                            missing.add(s.item());
                            if (s.count() > 0) noneOfAll = false;
                            continue;
                        }
                        items.add(new Want(s.item(), s.count() <= 0 ? 0 : Math.min(s.count(), have)));
                    }
                    if (items.isEmpty() && noneOfAll && !missing.isEmpty()) return Built.skip("she carries none of it: nothing to put away");
                    if (items.isEmpty()) return Built.no("carries_none", "she carries no " + String.join(" or ", missing));
                }
                steps.add(new EStep(Type.GO_TO, at, "", List.of(), 0, null));
                steps.add(new EStep(Type.STORE, at, mode, items, 0, null));
            }
            case "hand_over" -> {
                List<Want> gives = new ArrayList<>();
                List<String> missing = new ArrayList<>();
                for (Program.Stack s : a.items().stacks()) {
                    int have = b.inBag(s.item());
                    if (have <= 0) missing.add(s.item());
                    else gives.add(new Want(s.item(), s.count() > 0 ? Math.min(s.count(), have) : have));
                }
                if (gives.isEmpty()) return Built.no("nothing_left", missing.isEmpty() ? "nothing left to hand over" : "she carries no " + String.join(" or ", missing));
                steps.add(new EStep(Type.GO_TO_MASTER, null, "", List.of(), 0, null));
                steps.add(new EStep(Type.GIVE, null, "", gives, 0, null));
            }
            case "work_as" -> {
                String task = a.task() == null ? null : b.tasks.get(Beliefs.key(a.task()));
                if (task == null) return Built.no("work_task_gone", "\"" + a.task() + "\" isn't one of her tasks");
                steps.add(new EStep(Type.WORK, b.place, "", List.of(), ticks, task));
            }
            default -> {
                return Built.no("bad_step", "\"" + a.step().kind + "\" isn't an action");
            }
        }
        return new Built(steps, null, null, null);
    }

    private int stillCarried() {
        int n = 0;
        for (Map.Entry<String, Integer> e : carried.entrySet()) n += Math.min(e.getValue(), b.bag.getOrDefault(e.getKey(), 0));
        return n;
    }

    /** How a step model ends: worked, or failed with the outcome log's key. */
    record Res(boolean ok, String key, String why) {
        static final Res OK = new Res(true, null, null);

        static Res fail(String key, String why) {
            return new Res(false, key, why);
        }
    }

    private void act(Interp.Action a, Interp.State st, Interp.Env env) {
        Program.Step step = a.step();
        long began = t;
        JsonObject line = stepLine(step, a.place() != null ? a.place() : b.place);
        Built built = build(a);
        if (built.key() != null) { // it can't start
            close(line, began, "failed", built.key(), built.why());
            pending = line;
            Interp.actionEnded(st, false, built.why(), built.key());
            return;
        }
        if (built.steps().isEmpty()) { // nothing to do: done, and no line (as the game writes none)
            Interp.actionEnded(st, true, null);
            return;
        }
        Res res = Res.OK;
        boolean timedOut = false;
        for (EStep s : built.steps()) {
            if (step.kind.equals("wait_until")) {
                line.addProperty("asked", s.ticks());
                timedOut = !waitUntil(step, s, st, env);
            } else {
                res = carry(s, step, st, env, line);
            }
            if (!res.ok()) break;
        }
        if (timedOut) { // as `Runner.stepsDone`: not worked, why "timeout", and no failure for the run
            close(line, began, "failed", "timeout", "the time was up");
            st.lastWorked = false;
            st.lastWhy = "timeout";
            st.failure = null;
            st.actionBlock = null;
            st.actionIndex = -1;
        } else if (res.ok()) {
            close(line, began, "done", null, null);
            Interp.actionEnded(st, true, null);
        } else {
            close(line, began, "failed", res.key(), res.why());
            pending = line;
            Interp.actionEnded(st, false, res.why(), res.key());
        }
    }

    /** A Work as whose until held as it began: a line, no time (as the game writes one). */
    private void passed(Program.Step step) {
        JsonObject line = stepLine(step, b.place);
        String task = step.params.get("task") instanceof Program.Const c && c.value instanceof String s ? b.tasks.get(Beliefs.key(s)) : null;
        if (task != null) line.addProperty("task", task);
        line.addProperty("until", true);
        line.addProperty("passed", true);
        Beliefs.Place pl = b.place(b.place);
        if (pl != null && pl.crops != null) line.add("crops", crops(pl));
        close(line, t, "done", null, null);
    }

    // The step models, one for each kind of errand step. Every number comes from `n`.

    private Res carry(EStep s, Program.Step step, Interp.State st, Interp.Env env, JsonObject line) {
        return switch (s.type()) {
            case GO_TO -> goTo(s, line);
            case GO_TO_MASTER -> goToMaster(line);
            case TAKE -> take(s, line);
            case STORE -> store(s, line);
            case LOOK -> look(s, line);
            case LOOK_AROUND -> lookAround();
            case WAIT -> {
                line.addProperty("asked", s.ticks());
                t += s.ticks();
                w.advance(t);
                seesField();
                yield Res.OK;
            }
            case WORK -> work(s, step, st, env, line);
            case GIVE -> give(s, line);
        };
    }

    private Res goTo(EStep s, JsonObject line) {
        Beliefs.Place pl = b.place(s.place());
        if (pl == null) return Res.fail("place_gone", "\"" + s.place() + "\" isn't one of the household's places any more");
        double d = dist(b.at, pl.at);
        int ticks = d <= ARRIVE ? 0 : n.walk(rnd, b.place, pl.name, d);
        String fails = d <= ARRIVE ? null : n.walkFails(rnd, b.place, pl.name);
        JsonObject walk = new JsonObject();
        walk.addProperty("dist", Math.round(d));
        walk.addProperty("actual", ticks);
        walk.addProperty("short", fails == null ? 0 : (int) Math.round(d));
        if (!b.place.isEmpty()) walk.addProperty("from", b.place);
        line.add("walk", walk);
        t += ticks;
        if (fails != null) {
            w.advance(t);
            return Res.fail(fails, "no way to " + pl.name); // she tried for as long as the walk would have taken, and stands where she stood
        }
        b.at = pl.at.clone();
        b.place = pl.name;
        w.advance(t);
        seesField(); // arriving, she has the place's crops in sight (an assumption about her sight; M2 checks it against `crops.age`)
        return Res.OK;
    }

    private Res goToMaster(JsonObject line) {
        if (b.master == null) return Res.fail("master_gone", "her master isn't around");
        double d = dist(b.at, b.master);
        int ticks = d <= ARRIVE ? 0 : n.walk(rnd, b.place, "", d);
        JsonObject walk = new JsonObject();
        walk.addProperty("dist", Math.round(d));
        walk.addProperty("actual", ticks);
        walk.addProperty("short", 0);
        line.add("walk", walk);
        t += ticks;
        b.at = b.master.clone();
        b.place = "";
        return Res.OK;
    }

    private int bagRoom() {
        return b.room < 0 ? Integer.MAX_VALUE : b.room;
    }

    private void intoBag(String id, int count) {
        b.bag.merge(id, count, Integer::sum);
        if (b.room >= 0) b.room -= count;
    }

    private void outOfBag(String id, int count) {
        int left = b.bag.getOrDefault(id, 0) - count;
        if (left > 0) b.bag.put(id, left);
        else b.bag.remove(id);
        if (b.room >= 0) b.room += count;
        if (carried.containsKey(id)) {
            int c = carried.get(id) - count;
            if (c > 0) carried.put(id, c);
            else carried.remove(id);
        }
    }

    /** The ids a name means, those with the most of them first (as a class's kinds are taken). */
    private List<String> mostFirst(String item, Map<String, Integer> where) {
        List<String> ids = new ArrayList<>(b.ids(item));
        ids.sort(Comparator.comparingInt((String id) -> -where.getOrDefault(id, 0)));
        return ids;
    }

    /** She has looked into the place's containers: her memory of it is what is there. */
    private void sees(Beliefs.Place pl, World.Spot sp) {
        pl.known = sp.containers;
        pl.lookedAt = b.tick + t;
        pl.in.clear();
        for (Map.Entry<String, Integer> e : sp.items.entrySet()) if (e.getValue() > 0) pl.in.put(e.getKey(), e.getValue());
        pl.room.clear();
        pl.room.putAll(sp.room);
    }

    private Res take(EStep s, JsonObject line) {
        Beliefs.Place pl = b.place(s.place());
        World.Spot sp = w.spot(s.place());
        if (pl == null || sp == null || sp.containers <= 0) return Res.fail("no_containers", "no containers at " + s.place());
        int opened = opens("take", pl, sp, s.items());
        t += n.boxes(rnd, "take", pl.name, opened);
        if (sp.unknown) {
            // nothing remembered here: whether what she asks for is here is drawn, once for each thing asked
            for (Want want : s.items()) {
                List<String> ids = b.ids(want.item());
                if (ids.isEmpty() || ids.stream().anyMatch(sp.items::containsKey)) continue;
                // her log names a find by the item's id, or by the class when a class was asked for
                boolean here = rnd.nextDouble() < n.chanceFinds(pl.name, ids.size() == 1 ? ids.get(0) : want.item());
                for (String id : ids) sp.items.put(id, 0);
                if (here) sp.items.put(n.likelyId(pl.name, want.item(), ids), Math.max(1, want.count()));
            }
        }
        JsonArray kinds = new JsonArray();
        JsonObject took = new JsonObject();
        boolean any = false, none = false, full = true;
        for (Want want : s.items()) {
            boolean cls = want.item().trim().startsWith("#");
            int found = 0, got = 0;
            boolean bagFull = false;
            JsonObject gotBy = new JsonObject();
            for (String id : b.ids(want.item())) found += sp.items.getOrDefault(id, 0);
            for (String id : mostFirst(want.item(), sp.items)) {
                int there = sp.items.getOrDefault(id, 0);
                if (there <= 0) continue;
                int need = want.count() > 0 ? want.count() - got : there;
                if (need <= 0) break;
                int can = Math.min(need, there), fits = Math.min(can, bagRoom());
                if (fits < can) bagFull = true;
                if (fits <= 0) continue;
                sp.items.put(id, there - fits);
                intoBag(id, fits);
                carried.merge(id, fits, Integer::sum);
                taken.merge(id, fits, Integer::sum);
                took.addProperty(id, (took.has(id) ? took.get(id).getAsInt() : 0) + fits);
                gotBy.addProperty(id, fits);
                got += fits;
            }
            if (got > 0) any = true;
            else {
                none = true;
                if (!bagFull) full = false;
            }
            JsonObject k = new JsonObject();
            k.addProperty("item", want.item());
            k.addProperty("asked", want.count());
            Integer believed = believed(pl, want.item());
            if (believed != null) {
                k.addProperty("believed", believed);
                k.addProperty("age", Math.max(0, b.tick + t - pl.lookedAt));
            }
            k.addProperty("found", found);
            k.addProperty("moved", got);
            if (cls && got > 0) k.add("got", gotBy);
            kinds.add(k);
        }
        line.add("kinds", kinds);
        line.addProperty("opened", Math.max(1, opened));
        line.addProperty("known", pl.known);
        if (took.size() > 0) {
            JsonObject items = new JsonObject();
            items.add("taken", took);
            line.add("items", items);
        }
        sees(pl, sp);
        if (!any) return Res.fail(none && full ? "bag_full" : "nothing_found", "nothing of it at " + s.place());
        return Res.OK;
    }

    /**
     * How many containers she opens, by `ContainerSteps`' own order of work: a Take goes to the containers she
     * believes hold what she wants, and through all of them when she believes that of none; a Store and a Look in go
     * through all of them. 0 when it cannot be said (she remembers nothing of the place).
     */
    private int opens(String op, Beliefs.Place pl, World.Spot sp, List<Want> wants) {
        if (sp.unknown) return 0;
        if (!op.equals("take")) return sp.containers;
        java.util.Set<Integer> go = new java.util.HashSet<>();
        for (Want want : wants) {
            Integer has = believed(pl, want.item());
            if (has == null || has <= 0) return sp.containers;
            for (int i = 0; i < pl.boxes.size(); i++) {
                for (String id : b.ids(want.item())) if (pl.boxes.get(i).getOrDefault(id, 0) > 0) go.add(i);
            }
        }
        return Math.max(1, Math.min(sp.containers, go.size()));
    }

    private Integer believed(Beliefs.Place pl, String item) {
        if (pl.lookedAt < 0) return null;
        int n = 0;
        for (String id : b.ids(item)) n += pl.in.getOrDefault(id, 0);
        return n;
    }

    private Res store(EStep s, JsonObject line) {
        Beliefs.Place pl = b.place(s.place());
        World.Spot sp = w.spot(s.place());
        if (pl == null || sp == null || sp.containers <= 0) return Res.fail("no_containers", "no containers at " + s.place());
        int opened = opens("store", pl, sp, List.of());
        t += n.boxes(rnd, "store", pl.name, opened);
        // what is to go in: an item's name as asked, the ids it stands for, how many of each
        record Put(String item, int asked, Map<String, Integer> ids) {}
        List<Put> puts = new ArrayList<>();
        if (s.mode().equals("taken")) {
            for (Map.Entry<String, Integer> e : new LinkedHashMap<>(carried).entrySet()) {
                int have = Math.min(e.getValue(), b.bag.getOrDefault(e.getKey(), 0));
                if (have > 0) puts.add(new Put(e.getKey(), 0, Map.of(e.getKey(), have)));
            }
        } else if (s.mode().equals("all")) {
            for (Map.Entry<String, Integer> e : new LinkedHashMap<>(b.bag).entrySet()) {
                if (!b.foods.contains(e.getKey()) && e.getValue() > 0) puts.add(new Put(e.getKey(), 0, Map.of(e.getKey(), e.getValue())));
            }
        } else {
            for (Want want : s.items()) {
                Map<String, Integer> ids = new LinkedHashMap<>();
                int left = want.count() > 0 ? want.count() : Integer.MAX_VALUE;
                for (String id : mostFirst(want.item(), b.bag)) {
                    int have = Math.min(left, b.bag.getOrDefault(id, 0));
                    if (have <= 0) continue;
                    ids.put(id, have);
                    left -= have;
                }
                puts.add(new Put(want.item(), want.count(), ids));
            }
        }
        JsonArray kinds = new JsonArray();
        JsonObject put = new JsonObject();
        boolean any = false, leftOver = false;
        for (Put q : puts) {
            int moved = 0;
            JsonObject gotBy = new JsonObject();
            for (Map.Entry<String, Integer> e : q.ids().entrySet()) {
                int fits = Math.min(e.getValue(), sp.room.getOrDefault(e.getKey(), sp.roomElse < 0 ? Integer.MAX_VALUE : sp.roomElse));
                if (fits < e.getValue()) leftOver = true;
                if (fits <= 0) continue;
                outOfBag(e.getKey(), fits);
                sp.items.merge(e.getKey(), fits, Integer::sum);
                if (sp.room.containsKey(e.getKey())) sp.room.put(e.getKey(), sp.room.get(e.getKey()) - fits);
                stored.merge(e.getKey(), fits, Integer::sum);
                put.addProperty(e.getKey(), (put.has(e.getKey()) ? put.get(e.getKey()).getAsInt() : 0) + fits);
                gotBy.addProperty(e.getKey(), fits);
                moved += fits;
            }
            if (moved > 0) any = true;
            JsonObject k = new JsonObject();
            k.addProperty("item", q.item());
            k.addProperty("asked", q.asked());
            k.addProperty("moved", moved);
            if (q.item().trim().startsWith("#") && moved > 0) k.add("got", gotBy);
            kinds.add(k);
        }
        line.add("kinds", kinds);
        line.addProperty("opened", Math.max(1, opened));
        line.addProperty("known", pl.known);
        if (put.size() > 0) {
            JsonObject items = new JsonObject();
            items.add("stored", put);
            line.add("items", items);
        }
        sees(pl, sp);
        if (!any && leftOver) return Res.fail("no_room", "no room at " + s.place());
        return Res.OK;
    }

    private Res look(EStep s, JsonObject line) {
        Beliefs.Place pl = b.place(s.place());
        World.Spot sp = w.spot(s.place());
        if (pl == null || sp == null || sp.containers <= 0) return Res.fail("no_containers", "no containers at " + s.place());
        t += n.boxes(rnd, "look_in", pl.name, sp.containers);
        line.addProperty("opened", sp.containers);
        sees(pl, sp);
        line.addProperty("known", pl.known);
        return Res.OK;
    }

    private Res lookAround() {
        t += n.lookAround(rnd);
        seesField();
        return Res.OK;
    }

    /** What she sees of the crops where she stands reaches her memory. */
    /** She takes the whole field in: on arriving, at a look around, and as work begins. */
    private void seesField() {
        Beliefs.Place pl = b.place(b.place);
        World.Spot sp = w.spot(b.place);
        if (pl == null || sp == null || sp.crops == null) return;
        seen = sp.crops.clone();
        pl.crops = sp.stages();
        pl.cropsAt = b.tick + t;
    }

    /** Her count of the field from what she has seen of each crop. */
    private void believes(Beliefs.Place pl, World.Spot sp) {
        int[] by = new int[sp.ripeStage + 1];
        for (int stage : seen) by[Math.min(sp.ripeStage, Math.max(0, stage))]++;
        pl.crops = by;
        pl.cropsAt = b.tick + t;
    }

    private Res give(EStep s, JsonObject line) {
        JsonObject gave = new JsonObject();
        for (Want want : s.items()) {
            int left = want.count();
            for (String id : mostFirst(want.item(), b.bag)) {
                int have = Math.min(left, b.bag.getOrDefault(id, 0));
                if (have <= 0) continue;
                outOfBag(id, have);
                given.merge(id, have, Integer::sum);
                gave.addProperty(id, have);
                left -= have;
            }
        }
        if (gave.size() > 0) {
            JsonObject items = new JsonObject();
            items.add("given", gave);
            line.add("items", items);
        }
        return Res.OK;
    }

    /** Wait until: asked every 20 ticks, as in the game. True when the condition came to hold; false when the time was up. */
    private boolean waitUntil(Program.Step step, EStep s, Interp.State st, Interp.Env env) {
        long end = t + s.ticks(), checked = t;
        while (true) {
            t = Math.min(end, checked + WAIT_CHECK);
            w.advance(t);
            seesField();
            if (t >= end) return false;
            checked = t;
            st.values = 0;
            try {
                if (Interp.truth(Interp.eval(step.params.get("when"), st, env))) return true;
            } catch (RuntimeException ex) {
                // over budget or a bad value: asked again next time, as in the game
            }
        }
    }

    /**
     * Work as, where she stands. What the work yields is never worked out here: a crop that is ripe gets cut after the
     * ticks `n` gives, and what a cut gains is `n`'s. Her memory of the field follows what she sees as she works.
     */
    private Res work(EStep s, Program.Step step, Interp.State st, Interp.Env env, JsonObject line) {
        Beliefs.Place pl = b.place(b.place);
        World.Spot sp = w.spot(b.place);
        boolean field = pl != null && sp != null && sp.crops != null;
        Program.Value until = step.params.get("until");
        line.addProperty("task", s.task());
        line.addProperty("asked", s.ticks());
        if (field) {
            seesField();
            line.add("crops", crops(pl));
        }
        Map<String, Integer> gain = new LinkedHashMap<>();
        long start = t;
        // while she works in a field its crops turn ripe at the rate her lines give for that, where they give one
        double growthBefore = field ? sp.growth : 0, ripeningBefore = field ? sp.ripening : 0;
        if (field && w.grows()) {
            double atWork = n.ripeningAtWork(rnd, b.place, b.term);
            if (atWork >= 0) {
                w.advance(t);
                sp.growth = 0;
                sp.ripening = atWork;
            }
        }
        // to the first crop, and from finding a crop to cutting it: her record's; the searches' pacing is TLM's
        int reachFirst = Math.max(1, n.workFirst(rnd, s.task(), b.place) - rnd.nextInt(GAIN_LOOK));
        int ripeNow = 0;
        if (field) for (int c : sp.crops) if (c >= sp.ripeStage) ripeNow++;
        double spread = field ? Record.spread(sp.crops.length, ripeNow) : 1;
        int reach = (int) Math.max(1, Math.round(n.workNext(rnd, s.task(), b.place, spread)) - SEARCH_SOON);
        boolean eyes = until != null && b.untilLooks && !b.covers && Spec.readsEyes(until);
        boolean glances = until != null && b.covers && Spec.readsEyes(until); // 0.26.7: checked by glances at once, no ticks
        int[] unseen = field ? new int[seen.length] : new int[0]; // for how long each crop has not been what she believes
        int nudged = 0, nudgeSaved = 0;
        int first = -1, last = -1, cuts = 0, looks = 0, wait = 0, target = -1;
        long arrive = -1, lookEnds = -1, checkAt = WAIT_CHECK;
        boolean looked = false;
        String ended = "time";
        for (long k = 1; k <= s.ticks(); k++) {
            t = start + k;
            w.advance(t);
            boolean looking = k <= lookEnds;
            if (field) {
                if (looking && target >= 0) { // her walking is held: what she was on her way to is dropped, and her task finds it again soon
                    target = -1;
                    wait = SEARCH_SOON;
                }
                if (target >= 0 && k >= arrive) {
                    if (sp.crops[target] >= sp.ripeStage) {
                        sp.crops[target] = 0;
                        seen[target] = 0;
                        cuts++;
                        for (Map.Entry<String, Integer> g : n.workGain(rnd, s.task(), b.place, b.term).entrySet()) {
                            int got = Math.min(g.getValue(), bagRoom());
                            if (got <= 0) continue;
                            intoBag(g.getKey(), got);
                            gain.merge(g.getKey(), got, Integer::sum);
                        }
                        if (first < 0) first = (int) k;
                        last = (int) k;
                    }
                    target = -1;
                    wait = SEARCH_SOON;
                } else if (target < 0) {
                    if (wait > 0) wait--;
                    else {
                        wait = SEARCH_WAIT + rnd.nextInt(SEARCH_WAIT);
                        for (int i = 0; i < sp.crops.length && target < 0; i++) if (sp.crops[i] >= sp.ripeStage) target = i;
                        if (target >= 0) {
                            if (looking) {
                                target = -1;
                                wait = SEARCH_SOON;
                            } else arrive = k + (cuts == 0 && first < 0 && k <= 2 ? reachFirst : reach);
                        }
                    }
                }
                for (int i = 0; i < seen.length; i++) unseen[i] = seen[i] == sp.crops[i] ? 0 : unseen[i] + 1;
                if (!looking && k % GLANCE == 0) { // a passing glance; from 0.26.7 some are aimed, so no way goes unseen for long
                    for (int i = 0; i < seen.length; i++) {
                        if (seen[i] != sp.crops[i] && (rnd.nextDouble() < SEE || b.covers && unseen[i] >= COVER)) seen[i] = sp.crops[i];
                    }
                }
                if (b.nudge && k % NUDGE == 0 && target < 0 && wait > 0) { // she knows of a ripe crop and her task has no target: search now
                    boolean knows = false;
                    for (int i = 0; i < seen.length && !knows; i++) knows = seen[i] >= sp.ripeStage && sp.crops[i] >= sp.ripeStage;
                    if (knows) {
                        nudged++;
                        nudgeSaved += wait;
                        wait = 0;
                    }
                }
                if (k == lookEnds) seen = sp.crops.clone(); // four quarter turns: the whole field
                believes(pl, sp);
            }
            if (until != null && !looking && (k >= checkAt || k == lookEnds)) {
                checkAt = k + WAIT_CHECK;
                st.values = 0;
                boolean holds = false;
                try {
                    holds = Interp.truth(Interp.eval(until, st, env));
                } catch (RuntimeException ex) {
                    // asked again next time
                }
                if (holds && glances) looks++; // she checks the ways not seen lately, in this tick; what a try's glances cover she already knows
                if (!holds) looked = false;
                else if (eyes && !looked && k != lookEnds) { // she looks around once, and it is read again as the look ends
                    lookEnds = k + LOOK;
                    looks++;
                    looked = true;
                } else {
                    ended = "until";
                    break;
                }
            }
        }
        if (field) {
            w.advance(t);
            sp.growth = growthBefore;
            sp.ripening = ripeningBefore;
        }
        line.addProperty("worked", t - start);
        line.addProperty("cuts", cuts);
        if (looks > 0) line.addProperty("until_looks", looks);
        if (nudged > 0) {
            line.addProperty("nudged", nudged);
            line.addProperty("nudge_saved", nudgeSaved);
        }
        if (!gain.isEmpty()) {
            line.add("gain", counts(gain));
            JsonObject at = new JsonObject();
            at.addProperty("first", first);
            at.addProperty("last", last);
            line.add("gain_at", at);
        }
        if (field) {
            seesField();
            line.add("crops_end", crops(pl));
        }
        if (until != null) {
            line.addProperty("until", true);
            line.addProperty("ended", ended.equals("time") ? "hours" : ended);
        }
        return Res.OK;
    }

    private void placeStep(Interp.PlaceStep ps) {
        if (ps.forget()) {
            b.places.remove(Beliefs.key(ps.name()));
            if (Beliefs.key(b.place).equals(Beliefs.key(ps.name()))) b.place = "";
            return;
        }
        Beliefs.Place from = ps.at() == null || ps.at().isBlank() ? null : b.place(ps.at());
        Beliefs.Place pl = new Beliefs.Place();
        pl.name = ps.name();
        pl.at = from == null ? b.at.clone() : from.at.clone();
        b.places.put(Beliefs.key(pl.name), pl);
        if (from == null && b.place.isEmpty()) b.place = pl.name; // marked where she stands, at no other place: she is at it
    }

    // Lines, in the outcome log's shape

    private JsonObject stepLine(Program.Step step, String place) {
        JsonObject o = new JsonObject();
        o.addProperty("v", 1);
        o.addProperty("id", "s-sim-" + Long.toHexString(seed) + "-" + (++seq));
        o.addProperty("in", runId);
        o.addProperty("kind", "step");
        o.addProperty("what", Render.step(step));
        o.addProperty("op", step.kind);
        int line = flat(p.steps).indexOf(step) + 1;
        if (line > 0) o.addProperty("line", line);
        JsonObject call = callOf(step);
        if (call != null) o.add("call", call);
        if (place != null && !place.isEmpty()) o.addProperty("place", place);
        return o;
    }

    private void close(JsonObject line, long began, String outcome, String key, String why) {
        stamp(line);
        line.addProperty("outcome", outcome);
        if (key != null) line.add("why", why(key, why));
        line.addProperty("ticks", t - began);
        line.addProperty("paused", 0);
        mark(line);
        lines.add(line);
    }

    private void stamp(JsonObject o) {
        o.addProperty("t", b.tick + t);
        o.addProperty("day", b.day + (int) Math.floorDiv(b.dayTime + t, 24000L));
        o.addProperty("tod", Math.floorMod(b.dayTime + t, 24000L));
        JsonArray at = new JsonArray();
        for (double c : b.at) at.add((int) Math.floor(c));
        o.add("at", at);
    }

    private void mark(JsonObject o) {
        o.addProperty("imagined", true);
        o.addProperty("seed", seed);
    }

    private static JsonObject why(String key, String words) {
        JsonObject o = new JsonObject();
        o.addProperty("key", key);
        JsonArray args = new JsonArray();
        if (words != null) args.add(words);
        o.add("args", args);
        return o;
    }

    private static JsonObject counts(Map<String, Integer> m) {
        JsonObject o = new JsonObject();
        for (Map.Entry<String, Integer> e : m.entrySet()) if (e.getValue() != 0) o.addProperty(e.getKey(), e.getValue());
        return o;
    }

    private JsonObject crops(Beliefs.Place pl) {
        JsonObject o = new JsonObject();
        o.addProperty("ripe", pl.ripe());
        o.addProperty("total", pl.total());
        o.addProperty("age", Math.max(0, b.tick + t - pl.cropsAt));
        JsonArray counts = new JsonArray();
        for (int c : pl.crops) counts.add(c);
        JsonObject stages = new JsonObject();
        stages.add(pl.cropsBlock, counts);
        o.add("stages", stages);
        return o;
    }

    private static double dist(double[] a, double[] c) {
        double dx = a[0] - c[0], dy = a[1] - c[1], dz = a[2] - c[2];
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    // As `Runner.lineOf` and `Runner.callOf`

    private static List<Program.Step> flat(List<Program.Step> steps) {
        List<Program.Step> out = new ArrayList<>();
        flat(steps, out);
        return out;
    }

    private static void flat(List<Program.Step> steps, List<Program.Step> out) {
        for (Program.Step s : steps) {
            out.add(s);
            for (List<Program.Step> block : s.blocks.values()) flat(block, out);
        }
    }

    private JsonObject callOf(Program.Step step) {
        Program.Step[] call = new Program.Step[1];
        if (!within(p.steps, step, null, call) || call[0] == null) return null;
        JsonObject o = new JsonObject();
        o.addProperty("routine", call[0].called());
        if (call[0].calledRoutineHash != null) o.addProperty("hash", call[0].calledRoutineHash);
        if (call[0].calledHash != null) o.addProperty("steps_hash", call[0].calledHash);
        o.addProperty("line", flat(call[0].blocks.getOrDefault("steps", List.of())).indexOf(step) + 1);
        return o;
    }

    private static boolean within(List<Program.Step> steps, Program.Step step, Program.Step around, Program.Step[] call) {
        for (Program.Step s : steps) {
            if (s == step) {
                call[0] = around;
                return true;
            }
            for (List<Program.Step> block : s.blocks.values()) if (within(block, step, s.kind.equals("call") ? s : around, call)) return true;
        }
        return false;
    }
}
