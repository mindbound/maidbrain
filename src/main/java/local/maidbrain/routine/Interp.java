package local.maidbrain.routine;

import local.maidbrain.routine.Program.Const;
import local.maidbrain.routine.Program.ItemValue;
import local.maidbrain.routine.Program.Items;
import local.maidbrain.routine.Program.Stack;
import local.maidbrain.routine.Program.Op;
import local.maidbrain.routine.Program.Sensor;
import local.maidbrain.routine.Program.Step;
import local.maidbrain.routine.Program.Value;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Works a routine's control pieces up to its next action (0.17.0, section 2 of the build tab): conditions and counts,
 * entering and leaving bodies; values fresh each time, at most {@link #VALUES_PER_TICK} a tick. Pure Java: the game
 * gives it its sensors ({@link Env}) and runs the actions it hands out as errand steps.
 */
public final class Interp {
    private Interp() {}

    public static int VALUES_PER_TICK = 200, MAX_ROUNDS = 64, MAX_ACTIONS = 256;

    /** The sensors, answered by the game. */
    public interface Env {
        double inBag(String item);

        double inContainers(String item, String place);

        double hostilesInSight();

        double health();

        double food();

        /** The hour of the day, 0 to 24. */
        double time();

        boolean raining();

        String season();

        boolean masterNear();

        /** 0.21.6: whether the household has a place by that name now (matched as places match names). */
        default boolean placeExists(String place) {
            return false;
        }

        double favorability();
    }

    /** One block being worked through: which (a path of indices and keys from the root), where in it, and a loop's rounds. */
    public static final class Frame {
        /** "" for the routine's own steps; else "2/then", "2/then/0/steps" (step index, block key). */
        public final String block;
        public int index;
        /** "root", "then", "else", "repeat", "while". */
        public final String kind;
        public int round;
        /** Repeat: rounds asked; While: its max (0: none, the cap). */
        public int times;

        public Frame(String block, String kind) {
            this.block = block;
            this.kind = kind;
        }

        public boolean loop() {
            return kind.equals("repeat") || kind.equals("while");
        }
    }

    /** Where a run is. Saved with her by the game ({@link #frames}, {@link #lastWorked}, {@link #actions}, {@link #failure}). */
    public static final class State {
        public final List<Frame> frames = new ArrayList<>();
        public boolean lastWorked = true;
        public int actions;
        /** The last action failed for this reason, and the next piece hasn't checked last_step_worked yet. */
        @Nullable
        public String failure;
        /** The action going on: its block and index (for the Mind tab and resuming). */
        @Nullable
        public String actionBlock;
        public int actionIndex = -1;
        /** Values worked out this tick (not saved). */
        public transient int values;

        public static State start() {
            State s = new State();
            s.frames.add(new Frame("", "root"));
            return s;
        }

        /** The innermost loop's round (from 1), 0 outside loops. */
        public int loopCount() {
            for (int i = frames.size() - 1; i >= 0; i--) if (frames.get(i).loop()) return frames.get(i).round;
            return 0;
        }
    }

    /** What the run wants next. */
    public sealed interface Next permits Action, Say, PlaceStep, Passed, Later, Done, Failed {}

    /** 0.21.5: Mark place ({@code days} 0: for this run) or Forget place, at once; then ask again. */
    public record PlaceStep(Step step, boolean forget, String name, String at, double days, String keep) implements Next {}

    /** Start this action (a step of an action kind, or wait_until); its values worked out. */
    public record Action(Step step, String block, int index, @Nullable String place, @Nullable Items items, double hours, @Nullable String task) implements Next {}

    /** A report or a note, at once; then ask again. */
    public record Say(Step step, boolean report, String text, @Nullable String value) implements Next {}

    /**
     * A step with nothing to do, and why (her trace says so): a Wait until whose condition already holds (0.17.6), or
     * (0.17.8) a Take, Store or Hand over whose count works out below 1. It counts as done; then ask again.
     */
    public record Passed(Step step, String why) implements Next {}

    /** Out of values for this tick: ask again next tick. */
    public record Later() implements Next {}

    /** The routine got to its end (or a Stop). */
    public record Done(boolean stopped) implements Next {}

    /** The run stops, failed, with why. */
    public record Failed(String why) implements Next {}

    private static final class OverBudget extends RuntimeException {
        OverBudget() {
            super(null, null, false, false);
        }
    }

    /** A value that can't be worked out (dividing by 0, a value of the wrong kind). */
    public static final class EvalError extends RuntimeException {
        EvalError(String why) {
            super(why, null, false, false);
        }
    }

    /** The steps of a block named by its path. */
    public static List<Step> block(Program p, String path) {
        List<Step> cur = p.steps;
        if (path.isEmpty()) return cur;
        String[] parts = path.split("/");
        for (int i = 0; i + 1 < parts.length; i += 2) {
            Step s = cur.get(Integer.parseInt(parts[i]));
            cur = s.blocks.getOrDefault(parts[i + 1], List.of());
        }
        return cur;
    }

    /** Where a run is, for the Mind tab: "repeat, round 2 of 3 › if › store all Wheat at shed". */
    public static String where(Program p, State st) {
        List<String> parts = new ArrayList<>();
        for (Frame f : st.frames) {
            switch (f.kind) {
                case "repeat" -> parts.add("repeat, round " + Math.max(1, f.round) + " of " + f.times);
                case "while" -> parts.add("while, round " + Math.max(1, f.round));
                case "then" -> parts.add("if");
                case "else" -> parts.add("else");
                default -> {
                }
            }
        }
        if (st.actionBlock != null && st.actionIndex >= 0) {
            List<Step> b = block(p, st.actionBlock);
            if (st.actionIndex < b.size()) parts.add(Render.step(b.get(st.actionIndex)));
        }
        return String.join(" › ", parts);
    }

    static String child(String block, int index, String key) {
        return (block.isEmpty() ? "" : block + "/") + index + "/" + key;
    }

    /** An action ended: worked, or failed with why. */
    public static void actionEnded(State st, boolean worked, @Nullable String why) {
        st.lastWorked = worked;
        st.failure = worked ? null : (why == null ? "the step failed" : why);
        st.actionBlock = null;
        st.actionIndex = -1;
    }

    /** Works on from where the run is to its next action, report, note or end. Call {@link State#values} = 0 each tick. */
    public static Next next(Program p, State st, Env env) {
        try {
            return step(p, st, env);
        } catch (OverBudget ob) {
            return new Later();
        } catch (EvalError ee) {
            return new Failed(ee.getMessage());
        }
    }

    private static Next step(Program p, State st, Env env) {
        while (true) {
            if (st.frames.isEmpty()) return st.failure != null ? new Failed(st.failure) : new Done(false);
            Frame f = st.frames.getLast();
            List<Step> block = block(p, f.block);
            if (f.index >= block.size()) {
                // end of a block: a loop goes round again or ends
                if (f.kind.equals("repeat")) {
                    if (f.round < f.times) {
                        if (f.round >= MAX_ROUNDS) return failNow(st, "the repeat reached the limit of " + MAX_ROUNDS + " rounds");
                        f.round++;
                        f.index = 0;
                        continue;
                    }
                } else if (f.kind.equals("while")) {
                    Step w = parentStep(p, f.block);
                    if (st.failure != null && !takesFailure(w, st)) return failNow(st, st.failure);
                    boolean again = truth(eval(w.params.get("when"), st, env));
                    if (again) {
                        int max = f.times > 0 ? f.times : MAX_ROUNDS;
                        if (f.round >= max) {
                            if (f.times > 0) { // its own max: the loop ends
                                st.frames.removeLast();
                                continue;
                            }
                            return failNow(st, "the while reached the limit of " + MAX_ROUNDS + " rounds");
                        }
                        f.round++;
                        f.index = 0;
                        continue;
                    }
                }
                st.frames.removeLast();
                continue;
            }
            Step s = block.get(f.index);
            if (st.failure != null && !takesFailure(s, st)) return failNow(st, st.failure);
            switch (s.kind) {
                case "if" -> {
                    boolean yes = truth(eval(s.params.get("when"), st, env));
                    f.index++;
                    if (yes && s.blocks.containsKey("then")) st.frames.add(new Frame(child(f.block, f.index - 1, "then"), "then"));
                    else if (!yes && s.blocks.containsKey("else")) st.frames.add(new Frame(child(f.block, f.index - 1, "else"), "else"));
                }
                case "repeat" -> {
                    double n = number(eval(s.params.get("times"), st, env), "times");
                    f.index++;
                    int times = (int) Math.floor(n);
                    if (times >= 1) {
                        Frame r = new Frame(child(f.block, f.index - 1, "steps"), "repeat");
                        r.round = 1;
                        r.times = times;
                        st.frames.add(r);
                    }
                }
                case "while" -> {
                    boolean yes = truth(eval(s.params.get("when"), st, env));
                    int max = 0;
                    if (s.params.get("max") != null) max = (int) Math.floor(number(eval(s.params.get("max"), st, env), "max"));
                    f.index++;
                    if (yes) {
                        Frame w = new Frame(child(f.block, f.index - 1, "steps"), "while");
                        w.round = 1;
                        w.times = Math.min(Math.max(max, 0), MAX_ROUNDS);
                        st.frames.add(w);
                    }
                }
                case "stop" -> {
                    st.frames.clear();
                    return new Done(true);
                }
                case "mark_place", "forget_place" -> {
                    boolean forget = s.kind.equals("forget_place");
                    Value nv = s.params.get(forget ? "place" : "name");
                    String name = nv instanceof Const c && c.value instanceof String t ? t : text(nv, st, env);
                    String at = !forget && s.params.containsKey("where") ? text(s.params.get("where"), st, env) : "";
                    double days = !forget && s.params.containsKey("days") ? number(eval(s.params.get("days"), st, env), "days") : 0;
                    String keep = !forget ? Spec.keep(s.params.get("keep") instanceof Const kc && kc.value instanceof String k ? k : null, days) : "";
                    f.index++;
                    return new PlaceStep(s, forget, name, at, days, keep);
                }
                case "report", "note" -> {
                    String text = text(s.params.get("text"), st, env);
                    String value = s.params.containsKey("value") ? show(eval(s.params.get("value"), st, env)) : null;
                    f.index++;
                    return new Say(s, s.kind.equals("report"), text, value);
                }
                default -> {
                    Spec.StepSpec spec = s.spec();
                    if (spec == null) {
                        f.index++;
                        continue;
                    }
                    if (st.actions >= MAX_ACTIONS) return failNow(st, "the routine reached the limit of " + MAX_ACTIONS + " actions in one run");
                    String place = s.params.get("place") instanceof Const c && c.value instanceof String t ? t : null;
                    Items items = null;
                    if (s.params.get("items") instanceof ItemValue iv) { // 0.17.8: its count worked out now, as the step starts
                        if (iv.isSpecial()) items = Items.special(iv.item.toLowerCase(Locale.ROOT));
                        else {
                            int n = 0;
                            if (iv.count != null) {
                                double d = Math.floor(number(eval(iv.count, st, env), "its count"));
                                if (Double.isNaN(d) || d > 100_000) throw new EvalError("its count works out to " + Render.number(d) + " (a count goes up to 100,000)");
                                if (d < 1) {
                                    f.index++;
                                    st.lastWorked = true;
                                    String verb = s.kind.equals("hand_over") ? "hand over" : s.kind;
                                    return new Passed(s, "its count works out to " + Render.number(d) + ": nothing to " + verb);
                                }
                                n = (int) d;
                            }
                            items = Items.of(new Stack(iv.item, n));
                        }
                    }
                    double hours = s.params.containsKey("hours") ? number(eval(s.params.get("hours"), st, env), "hours") : 0;
                    String task = s.params.get("task") instanceof Const c && c.value instanceof String t ? t : null;
                    if (s.kind.equals("wait_until")) {
                        // its condition is checked when it starts too: already true, nothing to wait for
                        if (truth(eval(s.params.get("when"), st, env))) {
                            f.index++;
                            st.lastWorked = true;
                            return new Passed(s, "already true: no wait");
                        }
                    }
                    f.index++;
                    st.actions++;
                    st.actionBlock = f.block;
                    st.actionIndex = f.index - 1;
                    return new Action(s, f.block, f.index - 1, place, items, hours, task);
                }
            }
        }
    }

    private static Next failNow(State st, String why) {
        st.frames.clear();
        return new Failed(why);
    }

    /**
     * After a failed action, the next piece may check it: an If, While or Wait until whose condition holds
     * last_step_worked. Then the run goes on (the failure is cleared) and this returns true.
     */
    private static boolean takesFailure(Step s, State st) {
        Value w = s.params.get("when");
        if (w != null && (s.kind.equals("if") || s.kind.equals("while") || s.kind.equals("wait_until")) && mentionsLastStep(w)) {
            st.failure = null;
            return true;
        }
        return false;
    }

    private static boolean mentionsLastStep(Value v) {
        List<Value> all = new ArrayList<>();
        Program.values(v, all);
        for (Value x : all) if (x instanceof Sensor s && s.name.equals("last_step_worked")) return true;
        return false;
    }

    /** The step whose body this block is ("2/then/0/steps": the first step of step 3's then). */
    static Step parentStep(Program p, String block) {
        String[] parts = block.split("/");
        String outer = String.join("/", java.util.Arrays.copyOfRange(parts, 0, parts.length - 2));
        return block(p, outer).get(Integer.parseInt(parts[parts.length - 2]));
    }

    // ---- values -------------------------------------------------------------------------------------------------

    /** A value worked out: a Double, a Boolean or a String. */
    public static Object eval(Value v, State st, Env env) {
        if (v == null) throw new EvalError("a value is missing");
        if (++st.values > VALUES_PER_TICK) throw new OverBudget();
        if (v instanceof Const c) return c.value;
        if (v instanceof ItemValue iv) return iv.item; // where a sensor takes an item: its name
        if (v instanceof Sensor s) {
            return switch (s.name) {
                case "in_bag" -> env.inBag(string(eval(s.args.getFirst(), st, env)));
                case "in_containers" -> env.inContainers(string(eval(s.args.get(0), st, env)), string(eval(s.args.get(1), st, env)));
                case "hostiles_in_sight" -> env.hostilesInSight();
                case "health" -> env.health();
                case "food" -> env.food();
                case "time" -> env.time();
                case "raining" -> env.raining();
                case "season" -> env.season();
                case "master_near" -> env.masterNear();
                case "place_exists" -> env.placeExists(string(eval(s.args.getFirst(), st, env)));
                case "favorability" -> env.favorability();
                case "last_step_worked" -> st.lastWorked;
                case "loop_count" -> (double) st.loopCount();
                default -> throw new EvalError("unknown sensor " + s.name);
            };
        }
        Op o = (Op) v;
        switch (o.op) {
            case "and" -> {
                for (Value a : o.args) if (!truth(eval(a, st, env))) return false;
                return true;
            }
            case "or" -> {
                for (Value a : o.args) if (truth(eval(a, st, env))) return true;
                return false;
            }
            case "not" -> {
                return !truth(eval(o.args.getFirst(), st, env));
            }
            default -> {}
        }
        List<Object> args = new ArrayList<>();
        for (Value a : o.args) args.add(eval(a, st, env));
        return switch (o.op) {
            case "+" -> args.stream().mapToDouble(a -> number(a, "+")).sum();
            case "*" -> args.stream().mapToDouble(a -> number(a, "*")).reduce(1, (a, b) -> a * b);
            case "-" -> args.size() == 1 ? -number(args.getFirst(), "-") : number(args.get(0), "-") - number(args.get(1), "-");
            case "/" -> {
                double d = number(args.get(1), "/");
                if (d == 0) throw new EvalError("divided by 0 in " + Render.value(o));
                yield number(args.get(0), "/") / d;
            }
            case "=" -> same(args.get(0), args.get(1));
            case "!=" -> !same(args.get(0), args.get(1));
            case "<" -> number(args.get(0), "<") < number(args.get(1), "<");
            case "<=" -> number(args.get(0), "<=") <= number(args.get(1), "<=") + 1e-9;
            case ">" -> number(args.get(0), ">") > number(args.get(1), ">");
            case ">=" -> number(args.get(0), ">=") + 1e-9 >= number(args.get(1), ">=");
            default -> throw new EvalError("unknown operator " + o.op);
        };
    }

    static boolean same(Object a, Object b) {
        if (a instanceof Double x && b instanceof Double y) return Math.abs(x - y) < 1e-9;
        if (a instanceof String x && b instanceof String y) return x.trim().equalsIgnoreCase(y.trim());
        return a.equals(b);
    }

    public static boolean truth(Object o) {
        if (o instanceof Boolean b) return b;
        throw new EvalError("expected true or false, got " + show(o));
    }

    static double number(Object o, String where) {
        if (o instanceof Double d) return d;
        throw new EvalError(where + " needs a number, got " + show(o));
    }

    static String string(Object o) {
        return o instanceof String s ? s : show(o);
    }

    private static String text(Value v, State st, Env env) {
        return v == null ? "" : string(eval(v, st, env));
    }

    /** A worked-out value as text: "40", "true", "Spring". */
    public static String show(Object o) {
        if (o instanceof Double d) return Render.number(d);
        return String.valueOf(o).toLowerCase(Locale.ROOT).equals("null") ? "?" : String.valueOf(o);
    }
}
