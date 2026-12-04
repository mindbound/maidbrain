package local.maidbrain.routine;

import local.maidbrain.routine.Program.Connector;
import local.maidbrain.routine.Program.Step;
import local.maidbrain.routine.Program.Value;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import static local.maidbrain.routine.Layout.DOWN;
import static local.maidbrain.routine.Layout.DX;
import static local.maidbrain.routine.Layout.DY;
import static local.maidbrain.routine.Layout.LEFT;
import static local.maidbrain.routine.Layout.RIGHT;
import static local.maidbrain.routine.Layout.UP;
import static local.maidbrain.routine.Layout.opposite;

/**
 * 0.26.4 (phase 3's part 6): a routine changed in the JSON view, steps added or removed, laid out keeping the cells of
 * the one before where it can. Steps that stay (matched by kind, in order, block by block) keep their cells; a removed
 * step's cells become connectors that carry its wire on (its own cell, and its Else's or Until's); a new step takes the
 * first connector on the wire where it goes, or the free cell where its block's wire ends, its parts on the free cells
 * beside it; a value that changed its shape is placed again beside its step. When that can't be done (a new step with
 * steps of its own, no room on the wire), or the grid then doesn't read back as the routine, the caller lays it out
 * afresh. Pure Java.
 */
public final class LayoutKeep {
    private LayoutKeep() {}

    /** Lays {@code now} out keeping {@code before}'s cells; false (and {@code now} without cells) when it can't. */
    public static boolean keep(Program before, Program now, int grid) {
        if (before == null || !before.laidOut() || before.startAt == null) return false;
        Program old = ProgramJson.read(ProgramJson.write(before)).program();
        if (old == null) return false;
        now.clearLayout();
        boolean ok;
        try {
            ok = new Keeper(old, now, grid).run();
        } catch (RuntimeException e) {
            ok = false;
        }
        if (ok) ok = readsBack(now);
        if (ok && grid > 0) ok = Layout.fits(now, grid);
        if (!ok) now.clearLayout();
        return ok;
    }

    /** Whether the grid of {@code now} reads back as {@code now}; then its layout keeps only the connectors its wires use. */
    static boolean readsBack(Program now) {
        Grid.Read r = Grid.of(now).read(now.name == null ? "" : now.name);
        if (r.problems().stream().anyMatch(Problem::error)) return false;
        Program back = r.program();
        if (!Program.sameShape(back, now) || !ProgramJson.stepsOnly(back).equals(ProgramJson.stepsOnly(now))) return false;
        for (Grid.Piece q : r.unreached()) if (!q.type.equals(Grid.CONNECTOR)) return false;
        Program.copyLayout(back, now);
        return true;
    }

    private static final class Keeper {
        final Program old, now;
        final Layout.Board b = new Layout.Board();
        /** A new step to the old one it keeps the cells of. */
        final Map<Step, Step> pair = new IdentityHashMap<>();
        final Map<Step, Boolean> oldKept = new IdentityHashMap<>();

        Keeper(Program old, Program now, int grid) {
            this.old = old;
            this.now = now;
            if (grid > 0) {
                b.minX = 0;
                b.maxX = grid - 1;
                b.minY = 0;
                b.maxY = grid - 1;
            }
        }

        boolean run() {
            now.startAt = old.startAt.clone();
            b.put(now.startAt[0], now.startAt[1], now);
            match(old.steps, now.steps);
            for (Connector c : old.connectors) {
                Connector k = new Connector(c.at().clone(), c.from(), c.to());
                now.connectors.add(k);
                b.put(k.at()[0], k.at()[1], k);
            }
            for (Step n : now.allSteps()) {
                Step o = pair.get(n);
                if (o != null && !cells(n, o)) return false;
            }
            bridges(old.steps);
            for (Step n : now.allSteps()) {
                Step o = pair.get(n);
                if (o != null && !values(n, o)) return false;
            }
            return walk(now.steps, now.startAt[0], now.startAt[1], Spec.usualStartSides(), "next");
        }

        // ---- matching ----

        /** Steps matched by kind in order (the longest common run), then their blocks the same way. */
        void match(List<Step> olds, List<Step> nows) {
            int n = olds.size(), m = nows.size();
            int[][] l = new int[n + 1][m + 1];
            for (int i = n - 1; i >= 0; i--)
                for (int j = m - 1; j >= 0; j--)
                    l[i][j] = olds.get(i).kind.equals(nows.get(j).kind) ? l[i + 1][j + 1] + 1 : Math.max(l[i + 1][j], l[i][j + 1]);
            int i = 0, j = 0;
            while (i < n && j < m) {
                if (olds.get(i).kind.equals(nows.get(j).kind) && l[i][j] == l[i + 1][j + 1] + 1) {
                    Step o = olds.get(i), w = nows.get(j);
                    pair.put(w, o);
                    oldKept.put(o, true);
                    for (Map.Entry<String, List<Step>> en : w.blocks.entrySet()) match(o.blocks.getOrDefault(en.getKey(), List.of()), en.getValue());
                    i++;
                    j++;
                } else if (l[i + 1][j] >= l[i][j + 1]) i++;
                else j++;
            }
        }

        // ---- what stays ----

        /** A kept step's own cells (its Else's, its Until's). */
        boolean cells(Step n, Step o) {
            if (o.at == null) return false;
            n.at = o.at.clone();
            n.sides = o.sides == null ? Spec.usualSides(o) : o.sides.clone();
            b.put(n.at[0], n.at[1], n);
            boolean elseNow = n.blocks.containsKey("else"), elseWas = o.elseAt != null;
            if (elseNow && !elseWas) return false; // an Else to place: not here
            if (elseNow) {
                n.elseAt = o.elseAt.clone();
                n.elseSides = o.elseSides == null ? Spec.usualElseSides() : o.elseSides.clone();
                b.put(n.elseAt[0], n.elseAt[1], "else");
            }
            boolean untilNow = n.params.containsKey("until") && Spec.onUntil(n.kind, "until"), untilWas = o.untilAt != null;
            if (untilNow && !untilWas) return false;
            if (untilNow) {
                n.untilAt = o.untilAt.clone();
                n.untilSides = o.untilSides == null ? Spec.usualUntilSides() : o.untilSides.clone();
                b.put(n.untilAt[0], n.untilAt[1], "until");
            }
            return true;
        }

        /** A removed step's cells carry its wire on: in to next, as connectors. Inside kept blocks only. */
        void bridges(List<Step> olds) {
            for (Step o : olds) {
                if (oldKept.containsKey(o)) {
                    Step n = null;
                    for (Map.Entry<Step, Step> en : pair.entrySet()) if (en.getValue() == o) n = en.getKey();
                    if (n != null) {
                        if (o.elseAt != null && n.elseAt == null) bridge(o.elseAt, o.elseSides == null ? Spec.usualElseSides() : o.elseSides);
                        if (o.untilAt != null && n.untilAt == null) bridge(o.untilAt, o.untilSides == null ? Spec.usualUntilSides() : o.untilSides);
                    }
                    for (List<Step> blk : o.blocks.values()) bridges(blk);
                    continue;
                }
                if (o.at != null) bridge(o.at, o.sides == null ? Spec.usualSides(o) : o.sides);
                if (o.elseAt != null) bridge(o.elseAt, o.elseSides == null ? Spec.usualElseSides() : o.elseSides);
                if (o.untilAt != null) bridge(o.untilAt, o.untilSides == null ? Spec.usualUntilSides() : o.untilSides);
            }
        }

        void bridge(int[] at, String[] sides) {
            int in = -1, next = -1;
            for (int d = 0; d < 4; d++) {
                if ("in".equals(sides[d])) in = d;
                if ("next".equals(sides[d])) next = d;
            }
            if (in < 0 || next < 0 || !b.free(at[0], at[1])) return; // a block's last step: nothing to carry on
            Connector c = new Connector(at.clone(), Spec.SIDES.get(in), Spec.SIDES.get(next));
            now.connectors.add(c);
            b.put(at[0], at[1], c);
        }

        /** A kept step's values: the same shape keeps its cells, another is placed again beside the step on its side. */
        boolean values(Step n, Step o) {
            List<String> placeLater = new ArrayList<>();
            for (String k : keys(n)) {
                Value nv = n.params.get(k), ov = o.params.get(k);
                if (ov != null && Program.sameValue(ov, nv) && laid(ov)) copy(ov, nv);
                else placeLater.add(k);
            }
            for (int d = 0; d < 4; d++) { // a part it has no more: its side goes
                String role = n.sides[d];
                if (role != null && !role.equals("in") && !role.equals("next") && !role.equals("body") && !keys(n).contains(role)) n.sides[d] = null;
            }
            for (String k : placeLater) if (!part(n, k)) return false;
            return true;
        }

        static boolean laid(Value v) {
            List<Value> vs = new ArrayList<>();
            Program.values(v, vs);
            for (Value x : vs) if (x.at == null) return false;
            return true;
        }

        void copy(Value from, Value to) {
            List<Value> fs = new ArrayList<>(), ts = new ArrayList<>();
            Program.values(from, fs);
            Program.values(to, ts);
            for (int i = 0; i < fs.size() && i < ts.size(); i++) {
                ts.get(i).at = fs.get(i).at.clone();
                ts.get(i).sides = fs.get(i).sides == null ? null : fs.get(i).sides.clone();
                b.put(ts.get(i).at[0], ts.get(i).at[1], ts.get(i));
            }
        }

        /** The parts of a step that have sides of their own (a Call's values too), in order. */
        static List<String> keys(Step s) {
            List<String> out = new ArrayList<>();
            Spec.StepSpec spec = s.spec();
            if (spec != null) for (Spec.Param p : spec.params()) if (s.params.containsKey(p.key()) && Spec.onSide(s.kind, p.key()) && !Spec.onUntil(s.kind, p.key())) out.add(p.key());
            if (s.kind.equals("call")) for (String k : s.params.keySet()) if (Spec.withName(k) != null) out.add(k);
            return out;
        }

        /** Places a part's value beside its step: on the side it had, or a free one. */
        boolean part(Step s, String key) {
            int side = -1;
            for (int d = 0; d < 4; d++) if (key.equals(s.sides[d])) side = d;
            List<Integer> tries = new ArrayList<>();
            if (side >= 0) tries.add(side);
            else for (int d : new int[]{UP, DOWN, LEFT, RIGHT}) if (s.sides[d] == null) tries.add(d);
            for (int d : tries) {
                int x = s.at[0] + DX[d], y = s.at[1] + DY[d];
                int[] m = b.mark();
                if (Layout.value(s.params.get(key), x, y, opposite(d), b)) {
                    s.sides[d] = key;
                    return true;
                }
                b.undo(m);
                clear(s.params.get(key));
            }
            return false;
        }

        static void clear(Value v) {
            List<Value> vs = new ArrayList<>();
            Program.values(v, vs);
            for (Value x : vs) {
                x.at = null;
                x.sides = null;
            }
        }

        // ---- what's new ----

        /**
         * A block's steps, the wire into the first leaving ({@code x}, {@code y}) by its side with this role: kept
         * steps are passed (their blocks walked), new ones placed on the wire.
         */
        boolean walk(List<Step> steps, int x, int y, String[] sides, String role) {
            for (Step s : steps) {
                if (pair.containsKey(s)) {
                    if (!blocks(s)) return false;
                } else if (!place(s, x, y, sides, role)) return false;
                if (s.elseAt != null) {
                    x = s.elseAt[0];
                    y = s.elseAt[1];
                    sides = s.elseSides;
                } else if (s.untilAt != null) {
                    x = s.untilAt[0];
                    y = s.untilAt[1];
                    sides = s.untilSides;
                } else {
                    x = s.at[0];
                    y = s.at[1];
                    sides = s.sides;
                }
                role = "next";
            }
            return true;
        }

        boolean blocks(Step s) {
            for (Map.Entry<String, List<Step>> en : s.blocks.entrySet()) {
                if (en.getValue().isEmpty()) continue;
                boolean isElse = en.getKey().equals("else");
                if (isElse ? !walk(en.getValue(), s.elseAt[0], s.elseAt[1], s.elseSides, "body") : !walk(en.getValue(), s.at[0], s.at[1], s.sides, "body")) return false;
            }
            return true;
        }

        /** A new step on the wire out of ({@code x}, {@code y}) by its {@code role} side: the first connector there, or where the wire ends. */
        boolean place(Step s, int x, int y, String[] sides, String role) {
            for (List<Step> blk : s.blocks.values()) if (!blk.isEmpty()) return false; // steps of its own: lay it all out again
            if (s.blocks.containsKey("else") || s.params.containsKey("until") && Spec.onUntil(s.kind, "until")) return false;
            int d = -1;
            for (int i = 0; i < 4; i++) if (role.equals(sides[i])) d = i;
            if (d < 0) { // the side was left off (a block's end facing a piece): one that faces a free cell
                for (int i : new int[]{RIGHT, DOWN, LEFT, UP}) {
                    if (sides[i] == null && b.free(x + DX[i], y + DY[i])) {
                        d = i;
                        sides[i] = role;
                        break;
                    }
                }
                if (d < 0) return false;
            }
            int cx = x, cy = y;
            for (int guard = 0; guard < 64; guard++) {
                cx += DX[d];
                cy += DY[d];
                int in = opposite(d);
                if (b.free(cx, cy)) return put(s, cx, cy, in, d);
                List<Connector> here = connectorsAt(cx, cy);
                if (here.isEmpty()) return false; // a piece: no room on this wire
                if (here.size() > 1) continue; // a crossing: on across it
                Connector c = here.getFirst();
                int from = Spec.SIDES.indexOf(c.from()), to = Spec.SIDES.indexOf(c.to());
                int out = from == in ? to : to == in ? from : -1;
                if (out < 0) return false;
                now.connectors.remove(c);
                b.cells.remove(Layout.Board.key(cx, cy));
                return put(s, cx, cy, in, out);
            }
            return false;
        }

        List<Connector> connectorsAt(int x, int y) {
            List<Connector> out = new ArrayList<>();
            for (Connector c : now.connectors) if (c.at()[0] == x && c.at()[1] == y) out.add(c);
            return out;
        }

        boolean put(Step s, int x, int y, int in, int next) {
            s.at = new int[]{x, y};
            s.sides = new String[4];
            s.sides[in] = "in";
            s.sides[next] = "next";
            b.put(x, y, s);
            for (String k : keys(s)) if (!part(s, k)) return false;
            return true;
        }
    }
}
