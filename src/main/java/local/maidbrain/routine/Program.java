package local.maidbrain.routine;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * A routine as a tree (0.17.0): steps holding values, with each piece's cell and sides when it has been laid out.
 * Pure Java, shared by the server and the editor. Read and written by {@link ProgramJson}, checked by {@link Checker},
 * shown by {@link Render}.
 */
public final class Program {
    public String name;
    public final List<Step> steps;
    /** Start's cell, or null before layout. */
    @Nullable
    public int[] startAt;
    public final List<Connector> connectors;
    /** 0.26.0: its notes (Planner's spec, section 3), or null: never run, kept through every edit. */
    @Nullable
    public Notes notes;
    /**
     * 0.26.3 (Planner's calls-and-classes spec, section 2): the values it takes, none to {@link Spec#MAX_TAKES}; a routine
     * that takes any can only be called.
     */
    public final List<Take> takes = new ArrayList<>();

    /** 0.26.3: a value a routine takes: its name and type (number, bool, text, place, item, task). */
    public record Take(String name, Spec.Type type) {}

    /** 0.26.3: a call's values are its params under this prefix ({@code with.what}), in the order written. */
    public static final String WITH = "with.";

    public Program(String name, List<Step> steps) {
        this(name, steps, null, new ArrayList<>());
    }

    public Program(String name, List<Step> steps, @Nullable int[] startAt, List<Connector> connectors) {
        this.name = name;
        this.steps = new ArrayList<>(steps);
        this.startAt = startAt;
        this.connectors = new ArrayList<>(connectors);
    }

    /** A grid piece: where it is and which role each side has (up, right, down, left; null = the kind's usual ones). */
    public abstract static sealed class Piece permits Step, Value {
        @Nullable
        public int[] at;
        @Nullable
        public String[] sides;
    }

    public static final class Step extends Piece {
        public final String kind;
        public final Map<String, Value> params = new LinkedHashMap<>();
        public final Map<String, List<Step>> blocks = new LinkedHashMap<>();
        /** An If with an else: the Else piece's cell and sides. */
        @Nullable
        public int[] elseAt;
        @Nullable
        public String[] elseSides;
        /** 0.26.0: a Work as with until: the Until piece's cell and sides. */
        @Nullable
        public int[] untilAt;
        @Nullable
        public String[] untilSides;
        /**
         * 0.26.3: a Call filled in for a run: the hash of the called routine's steps (its body is the {@code steps} block).
         * Null in a routine as written.
         */
        @Nullable
        public String calledHash;
        /**
         * 0.26.4 (Planner's ask): the called routine's own hash as saved (of its JSON as stored, as a run line's {@code hash}),
         * the same whoever calls it and with what. Null in a routine as written.
         */
        @Nullable
        public String calledRoutineHash;

        public Step(String kind) {
            this.kind = kind;
        }

        public Step with(String key, Value v) {
            params.put(key, v);
            return this;
        }

        public Step block(String key, List<Step> steps) {
            blocks.put(key, new ArrayList<>(steps));
            return this;
        }

        @Nullable
        public Spec.StepSpec spec() {
            return Spec.STEPS.get(kind);
        }

        /** 0.26.3: a Call's values, by the names the called routine takes, in the order written. */
        public Map<String, Value> with() {
            Map<String, Value> out = new LinkedHashMap<>();
            for (Map.Entry<String, Value> en : params.entrySet()) if (en.getKey().startsWith(WITH)) out.put(en.getKey().substring(WITH.length()), en.getValue());
            return out;
        }

        /** 0.26.3: the routine a Call names, or "". */
        public String called() {
            return params.get("routine") instanceof Const c && c.value instanceof String t ? t.trim() : "";
        }
    }

    public abstract static sealed class Value extends Piece permits Const, Op, Sensor, ItemValue, Arg {}

    /**
     * 0.26.3: {@code {"arg": "what"}}: inside a routine that takes values, the value its caller gave under that name. A
     * place, item or task is a name, filled in as a run begins; a number, true-or-false or text is worked out once, as its
     * call is reached.
     */
    public static final class Arg extends Value {
        public final String name;

        public Arg(String name) {
            this.name = name;
        }
    }

    /**
     * 0.17.8: an item piece: one kind of item (its name or id), or "all" / "taken" (Store only); its count, when it has
     * one, comes from a number piece wired to its count side (any number value, worked out when the step runs). No count:
     * all there is of it. Where a sensor takes an item (in_bag, in_containers) it's the item alone.
     */
    public static final class ItemValue extends Value {
        public final String item;
        @Nullable
        public final Value count;
        /** 0.26.3: the item is the value the routine takes by this name ({@code {"item": {"arg": "what"}}}); item is then "". */
        @Nullable
        public final String arg;

        public ItemValue(String item, @Nullable Value count) {
            this(item, count, null);
        }

        public ItemValue(String item, @Nullable Value count, @Nullable String arg) {
            this.item = arg != null ? "" : item;
            this.count = count;
            this.arg = arg;
        }

        public boolean isSpecial() {
            return item.equalsIgnoreCase("all") || item.equalsIgnoreCase("taken");
        }

        /** The inputs, as for an operator: its count, or none. */
        public List<Value> args() {
            return count == null ? List.of() : List.of(count);
        }
    }

    /** A constant: a Double, a String or a Boolean. */
    public static final class Const extends Value {
        public final Object value;

        public Const(Object value) {
            this.value = value instanceof Number n && !(value instanceof Double) ? n.doubleValue() : value;
        }

        public static Const of(Object v) {
            return new Const(v);
        }
    }

    public static final class Op extends Value {
        public final String op;
        public final List<Value> args;

        public Op(String op, List<Value> args) {
            this.op = op;
            this.args = new ArrayList<>(args);
        }
    }

    public static final class Sensor extends Value {
        public final String name;
        public final List<Value> args;

        public Sensor(String name, List<Value> args) {
            this.name = name;
            this.args = new ArrayList<>(args);
        }
    }

    /**
     * Items for Take, Store and Hand over as a step runs them (0.17.8: worked out from its {@link ItemValue} when the step
     * starts): kinds with counts, or "all" / "taken" (Store only).
     */
    public record Items(List<Stack> stacks, String special) {
        public static Items of(Stack... s) {
            return new Items(List.of(s), "");
        }

        public static Items special(String s) {
            return new Items(List.of(), s);
        }

        public boolean isSpecial() {
            return !special.isEmpty();
        }
    }

    /** One kind of item and how many (0: all there is). */
    public record Stack(String item, int count) {}

    /** A connector piece: carries a wire on from one side to another. */
    public record Connector(int[] at, String from, String to) {
        @Override
        public boolean equals(Object o) {
            return o instanceof Connector c && Arrays.equals(at, c.at) && from.equals(c.from) && to.equals(c.to);
        }

        @Override
        public int hashCode() {
            return Objects.hash(Arrays.hashCode(at), from, to);
        }
    }

    /**
     * 0.26.0: a routine's notes (Planner's spec, section 3): what it achieves (text), when it applies (a true-or-false
     * value in the routine's own language, never worked out), what it assumes (texts), and who wrote this version's steps
     * (master, maid or planner; the planner's goal and model). The interpreter never reads them; the grid has no piece.
     */
    public static final class Notes {
        @Nullable
        public String achieves;
        @Nullable
        public Value appliesWhen;
        public final List<String> assumes = new ArrayList<>();
        @Nullable
        public String fromBy, fromGoal, fromModel;

        public boolean isEmpty() {
            return achieves == null && appliesWhen == null && assumes.isEmpty() && fromBy == null && fromGoal == null && fromModel == null;
        }
    }

    /** Every step, depth first, in order. */
    public List<Step> allSteps() {
        List<Step> out = new ArrayList<>();
        walk(steps, out);
        return out;
    }

    private static void walk(List<Step> list, List<Step> out) {
        for (Step s : list) {
            out.add(s);
            for (List<Step> b : s.blocks.values()) walk(b, out);
        }
    }

    /** Every value, depth first. */
    public static void values(Value v, List<Value> out) {
        out.add(v);
        if (v instanceof Op o) for (Value a : o.args) values(a, out);
        if (v instanceof Sensor s) for (Value a : s.args) values(a, out);
        if (v instanceof ItemValue i && i.count != null) values(i.count, out);
    }

    /** How many grid pieces it has: Start, steps, Else pieces, values, connectors. */
    public int pieces() {
        java.util.Set<Long> wires = new java.util.HashSet<>(); // 0.26.4: a crossing is one piece with two connectors
        for (Connector c : connectors) wires.add(((long) c.at()[0] << 32) ^ (c.at()[1] & 0xffffffffL));
        int n = 1 + wires.size();
        for (Step s : allSteps()) {
            n++;
            if (s.blocks.containsKey("else")) n++;
            if (s.params.containsKey("until") && Spec.onUntil(s.kind, "until")) n++; // 0.26.0: the Until piece
            for (Value v : s.params.values()) {
                List<Value> vs = new ArrayList<>();
                values(v, vs);
                n += vs.size();
            }
        }
        return n;
    }

    /** Whether any piece has a cell. */
    public boolean laidOut() {
        if (startAt != null) return true;
        for (Step s : allSteps()) {
            if (s.at != null || s.untilAt != null) return true;
            for (Value v : s.params.values()) {
                List<Value> vs = new ArrayList<>();
                values(v, vs);
                for (Value x : vs) if (x.at != null) return true;
            }
        }
        return false;
    }

    /**
     * 0.17.2: whether two routines have the same shape: the same steps in the same blocks, the same values in the same
     * places, only constants (numbers, words, items) may differ. Then one's layout fits the other piece for piece.
     */
    public static boolean sameShape(Program a, Program b) {
        return sameSteps(a.steps, b.steps);
    }

    private static boolean sameSteps(List<Step> a, List<Step> b) {
        if (a.size() != b.size()) return false;
        for (int i = 0; i < a.size(); i++) {
            Step x = a.get(i), y = b.get(i);
            if (!x.kind.equals(y.kind) || !x.params.keySet().equals(y.params.keySet()) || !x.blocks.keySet().equals(y.blocks.keySet())) return false;
            if (!new ArrayList<>(x.params.keySet()).equals(new ArrayList<>(y.params.keySet()))) return false;
            for (String k : x.params.keySet()) if (!sameValue(x.params.get(k), y.params.get(k))) return false;
            for (String k : x.blocks.keySet()) if (!sameSteps(x.blocks.get(k), y.blocks.get(k))) return false;
        }
        return true;
    }

    static boolean sameValue(Value a, Value b) {
        if (a instanceof Const && b instanceof Const) return true;
        if (a instanceof Arg && b instanceof Arg) return true; // 0.26.3
        if (a instanceof ItemValue x && b instanceof ItemValue y) return x.count == null ? y.count == null : y.count != null && sameValue(x.count, y.count);
        if (a instanceof Op x && b instanceof Op y) {
            if (!x.op.equals(y.op) || x.args.size() != y.args.size()) return false;
            for (int i = 0; i < x.args.size(); i++) if (!sameValue(x.args.get(i), y.args.get(i))) return false;
            return true;
        }
        if (a instanceof Sensor x && b instanceof Sensor y) {
            if (!x.name.equals(y.name) || x.args.size() != y.args.size()) return false;
            for (int i = 0; i < x.args.size(); i++) if (!sameValue(x.args.get(i), y.args.get(i))) return false;
            return true;
        }
        return false;
    }

    /** 0.17.2: copies every cell and side of {@code from} onto {@code to}, which must have the same shape. */
    public static void copyLayout(Program from, Program to) {
        to.startAt = from.startAt == null ? null : from.startAt.clone();
        to.connectors.clear();
        to.connectors.addAll(from.connectors);
        List<Step> fs = from.allSteps(), ts = to.allSteps();
        for (int i = 0; i < fs.size(); i++) {
            Step f = fs.get(i), t = ts.get(i);
            t.at = f.at == null ? null : f.at.clone();
            t.sides = f.sides == null ? null : f.sides.clone();
            t.elseAt = f.elseAt == null ? null : f.elseAt.clone();
            t.elseSides = f.elseSides == null ? null : f.elseSides.clone();
            t.untilAt = f.untilAt == null ? null : f.untilAt.clone();
            t.untilSides = f.untilSides == null ? null : f.untilSides.clone();
            for (String k : f.params.keySet()) {
                List<Value> fv = new ArrayList<>(), tv = new ArrayList<>();
                values(f.params.get(k), fv);
                values(t.params.get(k), tv);
                for (int j = 0; j < fv.size(); j++) {
                    tv.get(j).at = fv.get(j).at == null ? null : fv.get(j).at.clone();
                    tv.get(j).sides = fv.get(j).sides == null ? null : fv.get(j).sides.clone();
                }
            }
        }
    }

    /** Drops every cell and side (the automatic layout places it again). */
    public void clearLayout() {
        startAt = null;
        connectors.clear();
        for (Step s : allSteps()) {
            s.at = null;
            s.sides = null;
            s.elseAt = null;
            s.elseSides = null;
            s.untilAt = null;
            s.untilSides = null;
            for (Value v : s.params.values()) {
                List<Value> vs = new ArrayList<>();
                values(v, vs);
                for (Value x : vs) {
                    x.at = null;
                    x.sides = null;
                }
            }
        }
    }
}
