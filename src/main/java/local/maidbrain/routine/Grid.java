package local.maidbrain.routine;

import local.maidbrain.routine.Program.Connector;
import local.maidbrain.routine.Program.Const;
import local.maidbrain.routine.Program.ItemValue;
import local.maidbrain.routine.Program.Op;
import local.maidbrain.routine.Program.Sensor;
import local.maidbrain.routine.Program.Step;
import local.maidbrain.routine.Program.Value;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A routine as the editor's grid shows it (0.17.0, section 6 of the build tab): one piece per cell, each side with one
 * role or none; pieces join by being next to each other, side to side, as in Psi. {@link #of} makes the grid from a
 * laid-out routine; {@link #read} reads the routine back from Start along next and body sides, and lists what doesn't
 * join up and what isn't reached.
 */
public final class Grid {
    public static final String START = "start", STEP = "step", ELSE = "else", VALUE = "value", CONNECTOR = "connector";
    /** 0.26.0: the Until piece after a Work as (the user's choice A): its condition on a side of its own. */
    public static final String UNTIL = "until";
    /**
     * 0.17.8: a value piece's name for an item piece (its value the item's name, or "all" / "taken"; 0.26.3: or
     * {@code {what}}, the item the routine takes by that name).
     */
    public static final String ITEM = "item";
    /** 0.26.3: a value piece's name for a value the routine takes (its value the name). */
    public static final String ARG = "arg";

    /** 0.26.3: an item piece's text for the item a routine takes ({@code {what}}), or null for an item's name. */
    @Nullable
    public static String itemArg(@Nullable Object value) {
        if (!(value instanceof String s)) return null;
        String t = s.trim();
        return t.length() > 2 && t.startsWith("{") && t.endsWith("}") ? t.substring(1, t.length() - 1).trim() : null;
    }
    /** A connector's two sides. */
    public static final String WIRE = "wire";

    /** One piece in a cell. */
    public static final class Piece {
        public final String type;
        /** A step's kind, an operator, a sensor, "const", or (0.17.8) "item". */
        public String name;
        /** A constant's value: a Double, a String or a Boolean; an item piece's: the item's name, or "all" / "taken". */
        @Nullable
        public Object value;
        public String[] sides = new String[4];
        /** While: its max (a setting, not a side); null for none. */
        @Nullable
        public Double max;
        /** 0.21.6: Mark place's keep (run, days, until_gone), a setting beside the grid like max. */
        public String keep;

        public Piece(String type, String name) {
            this.type = type;
            this.name = name;
        }

        public Piece copy() {
            Piece p = new Piece(type, name);
            p.value = value;
            p.sides = sides.clone();
            p.max = max;
            p.keep = keep;
            return p;
        }

        /** The side with this role, or -1. */
        public int side(String role) {
            for (int i = 0; i < 4; i++) if (role.equals(sides[i])) return i;
            return -1;
        }
    }

    public final Map<Long, Piece> cells = new LinkedHashMap<>();

    /** 0.26.4: a crossing: a connector with a wire on every side, each going straight across. */
    public static boolean crossing(@Nullable Piece p) {
        if (p == null || !p.type.equals(CONNECTOR)) return false;
        for (String s : p.sides) if (!WIRE.equals(s)) return false;
        return true;
    }

    /** 0.26.4: where a wire that comes into a connector by side {@code in} goes out: across a crossing, else its other wire side (-1: none). */
    public static int through(Piece q, int in) {
        if (crossing(q)) return Layout.opposite(in);
        for (int i = 0; i < 4; i++) if (i != in && WIRE.equals(q.sides[i])) return i;
        return -1;
    }

    public static long key(int x, int y) {
        return ((long) x << 32) ^ (y & 0xffffffffL);
    }

    public static int x(long key) {
        return (int) (key >> 32);
    }

    public static int y(long key) {
        return (int) key;
    }

    @Nullable
    public Piece at(int x, int y) {
        return cells.get(key(x, y));
    }

    public void put(int x, int y, @Nullable Piece p) {
        if (p == null) cells.remove(key(x, y));
        else cells.put(key(x, y), p);
    }

    /** The grid of a laid-out routine. */
    public static Grid of(Program p) {
        Grid g = new Grid();
        if (p.startAt != null) {
            Piece s = new Piece(START, START);
            s.sides = Spec.usualStartSides();
            g.put(p.startAt[0], p.startAt[1], s);
        }
        for (Connector c : p.connectors) {
            Piece w = g.at(c.at()[0], c.at()[1]); // 0.26.4: a second wire through the same cell: a crossing
            if (w == null || !w.type.equals(CONNECTOR)) w = new Piece(CONNECTOR, CONNECTOR);
            w.sides[Spec.SIDES.indexOf(c.from())] = WIRE;
            w.sides[Spec.SIDES.indexOf(c.to())] = WIRE;
            g.put(c.at()[0], c.at()[1], w);
        }
        for (Step s : p.allSteps()) {
            if (s.at != null) {
                Piece sp = new Piece(STEP, s.kind);
                sp.sides = s.sides != null ? s.sides.clone() : Spec.usualSides(s);
                if (s.kind.equals("call")) sp.value = s.called(); // 0.26.3: the routine it calls, a setting of the piece
                String setting = Spec.setting(s.kind); // While's max, Mark place's days (0.21.5)
                if (setting != null && s.params.get(setting) instanceof Const c && c.value instanceof Double d) sp.max = d;
                if (s.kind.equals("mark_place"))
                    sp.keep = Spec.keep(s.params.get("keep") instanceof Const kc && kc.value instanceof String k ? k : null, sp.max == null ? 0 : sp.max);
                g.put(s.at[0], s.at[1], sp);
            }
            if (s.elseAt != null) {
                Piece e = new Piece(ELSE, ELSE);
                e.sides = s.elseSides != null ? s.elseSides.clone() : Spec.usualElseSides();
                g.put(s.elseAt[0], s.elseAt[1], e);
            }
            if (s.untilAt != null) {
                Piece u = new Piece(UNTIL, UNTIL);
                u.sides = s.untilSides != null ? s.untilSides.clone() : Spec.usualUntilSides();
                g.put(s.untilAt[0], s.untilAt[1], u);
            }
            for (Map.Entry<String, Value> en : s.params.entrySet()) {
                if (!Spec.onSide(s.kind, en.getKey())) continue;
                List<Value> vs = new ArrayList<>();
                Program.values(en.getValue(), vs);
                for (Value v : vs) if (v.at != null) g.put(v.at[0], v.at[1], piece(v));
            }
        }
        return g;
    }

    public static Piece piece(Value v) {
        Piece p;
        int inputs = 0;
        if (v instanceof Program.Arg a) { // 0.26.3
            p = new Piece(VALUE, ARG);
            p.value = a.name;
            p.sides = v.sides != null ? v.sides.clone() : Spec.usualValueSides(0);
            return p;
        }
        if (v instanceof ItemValue i) {
            p = new Piece(VALUE, ITEM);
            p.value = i.arg != null ? "{" + i.arg + "}" : i.item;
            p.sides = v.sides != null ? v.sides.clone() : Spec.usualItemSides(i.count != null);
            return p;
        }
        if (v instanceof Const c) {
            p = new Piece(VALUE, "const");
            p.value = c.value;
        } else if (v instanceof Op o) {
            p = new Piece(VALUE, o.op);
            inputs = o.args.size();
        } else {
            Sensor s = (Sensor) v;
            p = new Piece(VALUE, s.name);
            inputs = s.args.size();
        }
        p.sides = v.sides != null ? v.sides.clone() : Spec.usualValueSides(inputs);
        return p;
    }

    // ---- reading ------------------------------------------------------------------------------------------------

    /** The routine read from the grid, the problems found, and the pieces Start doesn't reach. */
    public record Read(Program program, List<Problem> problems, List<Piece> unreached) {}

    public Read read(String name) {
        Reader r = new Reader();
        List<Step> steps = new ArrayList<>();
        int[] startAt = null;
        Long startKey = null;
        for (Map.Entry<Long, Piece> en : cells.entrySet()) {
            if (!en.getValue().type.equals(START)) continue;
            if (startKey != null) r.problem(en.getValue(), "a second Start: a routine has one");
            else startKey = en.getKey();
        }
        if (startKey == null) {
            r.problems.add(Problem.error("", "there's no Start piece", null));
        } else {
            Piece start = cells.get(startKey);
            r.seen.add(start);
            startAt = new int[]{x(startKey), y(startKey)};
            int next = start.side("next");
            if (next >= 0) steps = r.flow(x(startKey), y(startKey), next, 1);
        }
        Program p = new Program(name, steps, startAt, r.connectors);
        List<Piece> unreached = new ArrayList<>();
        for (Piece q : cells.values()) {
            if (r.seen.contains(q)) continue;
            unreached.add(q);
            if (!q.type.equals(CONNECTOR)) r.problems.add(Problem.warning("", "not reached from Start", q));
        }
        return new Read(p, r.problems, unreached);
    }

    /** Where a wire from a side ends: the piece's cell and the side it comes in by. */
    record End(int x, int y, int side, Piece piece) {}

    private final class Reader {
        final Set<Piece> seen = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        /** 0.26.4: a crossing's wires used (bit 1: up and down, bit 2: left and right), each once. */
        final Map<Piece, Integer> crossed = new java.util.IdentityHashMap<>();
        final List<Problem> problems = new ArrayList<>();

        boolean used(Piece q, int in) {
            if (!crossing(q)) return seen.contains(q);
            return (crossed.getOrDefault(q, 0) & (in % 2 == 0 ? 1 : 2)) != 0;
        }

        void use(Piece q, int in) {
            seen.add(q);
            if (crossing(q)) crossed.merge(q, in % 2 == 0 ? 1 : 2, (a, b) -> a | b);
        }
        final List<Connector> connectors = new ArrayList<>();

        void problem(Piece p, String msg) {
            problems.add(Problem.error("", msg, p));
        }

        /** Follows a wire out of (x, y) by side {@code d}, through connectors, to the next piece; null when it ends in an empty cell. */
        @Nullable
        End follow(int x, int y, int d) {
            for (int guard = 0; guard < 4096; guard++) {
                int nx = x + Layout.DX[d], ny = y + Layout.DY[d];
                Piece q = at(nx, ny);
                if (q == null) return null;
                int in = Layout.opposite(d);
                if (q.type.equals(CONNECTOR)) {
                    if (!WIRE.equals(q.sides[in]) || used(q, in)) {
                        if (!seen.contains(q)) problem(q, "this connector doesn't take a wire from that side");
                        return null;
                    }
                    use(q, in);
                    int other = through(q, in);
                    if (other < 0) return null;
                    connectors.add(new Connector(new int[]{nx, ny}, Spec.SIDES.get(in), Spec.SIDES.get(other)));
                    x = nx;
                    y = ny;
                    d = other;
                    continue;
                }
                return new End(nx, ny, in, q);
            }
            return null;
        }

        /** Where a wire out of (x, y) by side d ends, as {@link #follow} finds it, but changing nothing. */
        @Nullable
        End peek(int x, int y, int d) {
            Set<Piece> passed = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
            for (int guard = 0; guard < 4096; guard++) {
                int nx = x + Layout.DX[d], ny = y + Layout.DY[d];
                Piece q = at(nx, ny);
                if (q == null) return null;
                int in = Layout.opposite(d);
                if (!q.type.equals(CONNECTOR)) return new End(nx, ny, in, q);
                if (!WIRE.equals(q.sides[in]) || used(q, in) || !crossing(q) && !passed.add(q)) return null;
                int other = through(q, in);
                if (other < 0) return null;
                x = nx;
                y = ny;
                d = other;
            }
            return null;
        }

        List<Step> flow(int x, int y, int d, int depth) {
            List<Step> out = new ArrayList<>();
            for (int guard = 0; guard < Spec.MAX_PIECES; guard++) {
                End e = follow(x, y, d);
                if (e == null) break;
                Piece q = e.piece();
                if (seen.contains(q)) {
                    problem(q, "a wire comes back to a piece already in the routine");
                    break;
                }
                if (q.type.equals(ELSE)) {
                    problem(q, "an Else goes right after an If or a Try");
                    seen.add(q);
                    break;
                }
                if (q.type.equals(UNTIL)) {
                    problem(q, "an Until goes right after a Work as");
                    seen.add(q);
                    break;
                }
                if (!q.type.equals(STEP) || !"in".equals(q.sides[e.side()])) {
                    problem(q, "the flow comes in by a side that doesn't take it");
                    break;
                }
                seen.add(q);
                Step s = new Step(q.name);
                s.at = new int[]{e.x(), e.y()};
                s.sides = q.sides.clone();
                Spec.StepSpec spec = s.spec();
                if (spec == null) {
                    problem(q, "unknown step " + q.name);
                    break;
                }
                if (s.kind.equals("call") && q.value instanceof String called && !called.isBlank())
                    s.params.put("routine", new Const(called.trim())); // 0.26.3: a setting of the piece
                for (int i = 0; i < 4; i++) {
                    String role = q.sides[i];
                    if (role == null || role.equals("in") || role.equals("next") || role.equals("body")) continue;
                    if (s.kind.equals("call") && Spec.withName(role) != null) { // 0.26.3: what it gives the routine it calls
                        Value v = value(e.x(), e.y(), i, q, Spec.withName(role));
                        if (v != null) s.params.put(role, v);
                        continue;
                    }
                    if (s.kind.equals("call") && role.equals("routine")) {
                        problem(q, "a Call's routine is set in its settings, not on a side");
                        continue;
                    }
                    if (spec.param(role) == null) {
                        problem(q, spec.name() + " has no part \"" + role + "\"");
                        continue;
                    }
                    Value v = value(e.x(), e.y(), i, q, role);
                    if (v != null) {
                        if (spec.param(role).type() == Spec.Type.ITEMS) v = ProgramJson.items(v);
                        s.params.put(role, v);
                    }
                }
                if (Spec.setting(s.kind) != null && q.max != null) s.params.put(Spec.setting(s.kind), new Const(q.max));
                if (s.kind.equals("mark_place")) { // 0.21.6: keep beside days; days only with keep days
                    String k = Spec.keep(q.keep, q.max == null ? 0 : q.max);
                    if (!k.equals("run")) s.params.put("keep", new Const(k));
                    if (!k.equals("days")) s.params.remove("days");
                }
                int body = q.side("body");
                if (spec.hasBody()) {
                    List<Step> b = body >= 0 ? flow(e.x(), e.y(), body, depth + 1) : new ArrayList<>();
                    s.blocks.put(Spec.bodyBlock(s.kind), b);
                }
                out.add(s);
                int next = q.side("next");
                if (next < 0) break;
                x = e.x();
                y = e.y();
                d = next;
                if (s.kind.equals("work_as")) { // 0.26.0: an Until piece right after it
                    End un = follow(x, y, d);
                    if (un != null && un.piece().type.equals(UNTIL) && "in".equals(un.piece().sides[un.side()]) && !seen.contains(un.piece())) {
                        Piece up = un.piece();
                        seen.add(up);
                        s.untilAt = new int[]{un.x(), un.y()};
                        s.untilSides = up.sides.clone();
                        int us = up.side("until");
                        if (us < 0) problem(up, "an Until needs its condition: a side for it");
                        else {
                            Value v = value(un.x(), un.y(), us, up, "until");
                            if (v != null) s.params.put("until", v);
                        }
                        int unx = up.side("next");
                        if (unx < 0) break;
                        x = un.x();
                        y = un.y();
                        d = unx;
                    }
                }
                if (Spec.hasElse(s.kind)) {
                    End el = follow(x, y, d);
                    if (el != null && el.piece().type.equals(ELSE) && "in".equals(el.piece().sides[el.side()]) && !seen.contains(el.piece())) {
                        Piece ep = el.piece();
                        seen.add(ep);
                        s.elseAt = new int[]{el.x(), el.y()};
                        s.elseSides = ep.sides.clone();
                        int eb = ep.side("body");
                        s.blocks.put("else", eb >= 0 ? flow(el.x(), el.y(), eb, depth + 1) : new ArrayList<>());
                        int en = ep.side("next");
                        if (en < 0) break;
                        x = el.x();
                        y = el.y();
                        d = en;
                    }
                }
            }
            return out;
        }

        @Nullable
        Value value(int x, int y, int d, Piece from, String role) {
            End e = follow(x, y, d);
            if (e == null) {
                problem(from, "nothing goes into its " + role);
                return null;
            }
            Piece q = e.piece();
            if (!q.type.equals(VALUE) || !"out".equals(q.sides[e.side()]) || seen.contains(q)) {
                problem(q, "this side doesn't give a value (its " + role + " comes from here)");
                return null;
            }
            seen.add(q);
            Value v;
            if (q.name.equals("const")) {
                v = new Const(q.value == null ? "" : q.value);
            } else if (q.name.equals(ARG)) { // 0.26.3
                v = new Program.Arg(q.value instanceof String s ? s.trim() : "");
            } else if (q.name.equals(ITEM)) {
                // its count: a value piece giving into its count side; nothing there (or no value): all of it
                Value count = null;
                int cs = q.side("count");
                End ce = cs < 0 ? null : peek(e.x(), e.y(), cs);
                if (ce != null && ce.piece().type.equals(VALUE) && "out".equals(ce.piece().sides[ce.side()]) && !seen.contains(ce.piece())) {
                    count = value(e.x(), e.y(), cs, q, "count");
                }
                String t = q.value instanceof String s ? s.trim() : "";
                String arg = itemArg(t); // 0.26.3: {what}
                v = arg != null ? new ItemValue("", count, arg) : new ItemValue(ProgramJson.special(t) ? t.toLowerCase(java.util.Locale.ROOT) : t, count);
            } else {
                List<Value> args = new ArrayList<>();
                for (String in : new String[]{"1", "2", "3"}) {
                    int s = q.side(in);
                    if (s < 0) continue;
                    Value a = value(e.x(), e.y(), s, q, "input " + in);
                    if (a != null) args.add(a);
                }
                v = Spec.OPS.containsKey(q.name) ? new Op(q.name, args) : new Sensor(q.name, args);
            }
            v.at = new int[]{e.x(), e.y()};
            v.sides = q.sides.clone();
            return v;
        }
    }
}
