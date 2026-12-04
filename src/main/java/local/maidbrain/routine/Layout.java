package local.maidbrain.routine;

import local.maidbrain.routine.Program.Connector;
import local.maidbrain.routine.Program.Const;
import local.maidbrain.routine.Program.ItemValue;
import local.maidbrain.routine.Program.Op;
import local.maidbrain.routine.Program.Sensor;
import local.maidbrain.routine.Program.Step;
import local.maidbrain.routine.Program.Value;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The automatic layout (0.17.0, section 6 of the build tab): places a routine without cells (from her AI, an import,
 * the JSON view) on the grid. The flow runs right from Start; a plain step's next is on its right, its first part
 * above, its second below; an If's, Repeat's or While's body runs on to its right and its next is below it (the step
 * after it comes in from above); an Else sits below its If. A value's own inputs go on away from the piece it feeds,
 * then to the right (or down), then the other way. Connectors fill the gaps a wire has to cross. Then the size is
 * checked against her grid; if it's too big, tighter variants (a block's last step's last part on its free side; a
 * value's inputs to the side first), and then layouts within the grid where a row that runs out of room turns down
 * round a corner and runs back the other way. A block's last step keeps its open next side only where it faces an
 * empty cell.
 */
public final class Layout {
    private Layout() {}

    static final int UP = 0, RIGHT = 1, DOWN = 2, LEFT = 3;
    static final int[] DX = {0, 1, 0, -1}, DY = {-1, 0, 1, 0};
    /** How far along a row the next piece may be pushed (with connectors between). */
    static final int MAX_GAP = 14;

    static int opposite(int d) {
        return (d + 2) % 4;
    }

    /** The cells taken so far, with an undo list for trial placements. */
    static final class Board {
        final Map<Long, Object> cells = new HashMap<>();
        final List<Long> added = new ArrayList<>();
        final List<Connector> connectors = new ArrayList<>();
        /** Placements tried so far (see {@link #BUDGET}). */
        int tries;
        /** The cells it may use (bounded when fitting a grid: then rows may turn back). */
        int minX = Integer.MIN_VALUE, maxX = Integer.MAX_VALUE, minY = Integer.MIN_VALUE, maxY = Integer.MAX_VALUE;

        boolean bounded() {
            return maxX != Integer.MAX_VALUE;
        }

        static long key(int x, int y) {
            return ((long) x << 32) ^ (y & 0xffffffffL);
        }

        boolean free(int x, int y) {
            return x >= minX && x <= maxX && y >= minY && y <= maxY && !cells.containsKey(key(x, y));
        }

        void put(int x, int y, Object o) {
            cells.put(key(x, y), o);
            added.add(key(x, y));
        }

        void connector(int x, int y, int a, int b) {
            Connector c = new Connector(new int[]{x, y}, Spec.SIDES.get(a), Spec.SIDES.get(b));
            put(x, y, c);
            connectors.add(c);
        }

        int[] mark() {
            return new int[]{added.size(), connectors.size()};
        }

        void undo(int[] m) {
            while (added.size() > m[0]) cells.remove(added.removeLast());
            while (connectors.size() > m[1]) connectors.removeLast();
        }
    }

    /** Placements tried in one layout before it gives up (a guard against long searches). */
    static final int BUDGET = 60_000;

    /** Lays the routine out (dropping any cells it had); false when it couldn't be placed at all. */
    public static boolean layout(Program p, boolean tight) {
        return layout(p, tight, 0, 0);
    }

    /**
     * The same within a grid of this size (0: no limit), Start on row {@code startRow}: there a row that would run out
     * of room turns down and back the other way (a connector round the corner).
     */
    static boolean layout(Program p, boolean tight, int grid, int startRow) {
        p.clearLayout();
        Board b = new Board();
        if (grid > 0) {
            b.minX = 0;
            b.maxX = grid - 1;
            b.minY = -startRow;
            b.maxY = grid - 1 - startRow;
        }
        b.put(0, 0, p);
        p.startAt = new int[]{0, 0};
        if (!seq(p.steps, 0, 1, 0, LEFT, RIGHT, b, tight)) {
            p.clearLayout();
            return false;
        }
        p.connectors.addAll(b.connectors);
        normalize(p);
        trimEnds(p);
        return true;
    }

    /**
     * A block's last step (or its If's Else) keeps an open next side only where it faces an empty cell: one facing
     * another piece is dropped, so the grid doesn't read as a wire into that piece.
     */
    static void trimEnds(Program p) {
        java.util.Set<Long> taken = new java.util.HashSet<>();
        for (int[] c : cells(p)) taken.add(Board.key(c[0], c[1]));
        trimEnds(p.steps, taken);
    }

    static void trimEnds(List<Step> steps, java.util.Set<Long> taken) {
        for (Step s : steps) for (List<Step> blk : s.blocks.values()) trimEnds(blk, taken);
        if (steps.isEmpty()) return;
        Step last = steps.getLast();
        boolean onElse = Spec.hasElse(last.kind) && last.elseAt != null && last.elseSides != null;
        boolean onUntil = last.untilAt != null && last.untilSides != null; // 0.26.0: a Work as's Until piece ends its block
        int[] at = onElse ? last.elseAt : onUntil ? last.untilAt : last.at;
        String[] sides = onElse ? last.elseSides : onUntil ? last.untilSides : last.sides;
        if (at == null || sides == null) return;
        for (int d = 0; d < 4; d++) {
            if ("next".equals(sides[d]) && taken.contains(Board.key(at[0] + DX[d], at[1] + DY[d]))) sides[d] = null;
        }
    }

    /**
     * Lays it out to fit her grid if it can: the usual layout, then tighter variants (a block's last piece's parts on
     * its free sides; a value's inputs to the side first), keeping the smallest that fits; whether one fits. When none
     * does, it's left in the smallest variant.
     */
    public static boolean fit(Program p, int grid) {
        int best = -1, bestSize = Integer.MAX_VALUE;
        for (int v = 0; v < 4; v++) {
            if (!layout(p, (v & 1) != 0, (v & 2) != 0)) continue;
            int[] sz = size(p);
            int score = Math.max(sz[0], sz[1]) * 100 + sz[0] * sz[1];
            if (sz[0] <= grid && sz[1] <= grid) score -= 1_000_000;
            if (score < bestSize) {
                bestSize = score;
                best = v;
            }
            if (v == 0 && sz[0] <= grid && sz[1] <= grid) return true; // the usual one fits: keep it
        }
        if (best < 0) return false;
        if (bestSize < 0) { // one of the tighter variants fits
            layout(p, (best & 1) != 0, (best & 2) != 0);
            return true;
        }
        // None fits in straight rows: within the grid, rows turning back (Start one row down first: room for parts above).
        if (grid > 0) for (int row : new int[]{1, 2, 0, 3}) {
            if (row >= grid) continue;
            for (int v = 0; v < 4; v++) {
                SIDEWAYS.set((v & 2) != 0);
                try {
                    if (layout(p, (v & 1) != 0, grid, row) && fits(p, grid)) return true;
                } finally {
                    SIDEWAYS.remove();
                }
            }
        }
        layout(p, (best & 1) != 0, (best & 2) != 0);
        return false;
    }

    /** Lays the routine out (dropping any cells it had); false when it couldn't be placed at all. */
    public static boolean layout(Program p, boolean tight, boolean sideways) {
        SIDEWAYS.set(sideways);
        try {
            return layout(p, tight);
        } finally {
            SIDEWAYS.remove();
        }
    }

    /** A value's inputs to the side first (a tighter variant). */
    static final ThreadLocal<Boolean> SIDEWAYS = ThreadLocal.withInitial(() -> false);

    /** Whether a laid-out routine fits a grid of this size. */
    public static boolean fits(Program p, int grid) {
        int[] s = size(p);
        return s[0] <= grid && s[1] <= grid;
    }

    /** Width and height of what's laid out. */
    public static int[] size(Program p) {
        int[] box = box(p);
        return box == null ? new int[]{0, 0} : new int[]{box[2] - box[0] + 1, box[3] - box[1] + 1};
    }

    /** minX, minY, maxX, maxY of every cell, or null. */
    static int[] box(Program p) {
        int[] box = null;
        for (int[] c : cells(p)) {
            if (box == null) box = new int[]{c[0], c[1], c[0], c[1]};
            box[0] = Math.min(box[0], c[0]);
            box[1] = Math.min(box[1], c[1]);
            box[2] = Math.max(box[2], c[0]);
            box[3] = Math.max(box[3], c[1]);
        }
        return box;
    }

    static List<int[]> cells(Program p) {
        List<int[]> out = new ArrayList<>();
        if (p.startAt != null) out.add(p.startAt);
        for (Connector c : p.connectors) out.add(c.at());
        for (Step s : p.allSteps()) {
            if (s.at != null) out.add(s.at);
            if (s.elseAt != null) out.add(s.elseAt);
            if (s.untilAt != null) out.add(s.untilAt);
            for (Value v : s.params.values()) {
                List<Value> vs = new ArrayList<>();
                Program.values(v, vs);
                for (Value x : vs) if (x.at != null) out.add(x.at);
            }
        }
        return out;
    }

    /** Moves everything so the top left is (0, 0). */
    static void normalize(Program p) {
        int[] box = box(p);
        if (box == null) return;
        for (int[] c : cells(p)) {
            c[0] -= box[0];
            c[1] -= box[1];
        }
    }

    /**
     * Steps {@code i} onwards of a block, its row running {@code flow} (right, or left after a turn). The first comes in
     * along the row (its cell at ({@code x}, {@code y}) or further on, connectors between) or from above (in column
     * {@code x}, below row {@code y}, connectors between). Within a grid, a step coming along a row may instead turn
     * down: a connector round the corner at ({@code x}, {@code y}), the step below it, and its row running back the
     * other way. Each placement is kept only if the rest of the block fits after it.
     */
    static boolean seq(List<Step> steps, int i, int x, int y, int in, int flow, Board b, boolean tight) {
        if (i >= steps.size()) return true;
        boolean along = in != UP;
        for (int k = 0; k < MAX_GAP; k++) {
            if (++b.tries > BUDGET) return false;
            int sx = along ? x + DX[flow] * k : x, sy = along ? y : y + 1 + k;
            int[] m = b.mark();
            boolean ok = true;
            for (int j = 0; j < k && ok; j++) {
                int cx = along ? x + DX[flow] * j : x, cy = along ? y : y + 1 + j;
                if (!b.free(cx, cy)) ok = false;
                else if (along) b.connector(cx, cy, opposite(flow), flow);
                else b.connector(cx, cy, UP, DOWN);
            }
            if (ok && place(steps, i, sx, sy, in, flow, b, tight)) return true;
            b.undo(m);
            if (!b.free(sx, sy)) break; // further along is past something (or out of the grid)
        }
        if (!along || !b.bounded()) return false;
        // Turning: round the corner at (x, y), down, the step below coming in from above, its row the other way.
        for (int d = 1; d < MAX_GAP; d++) {
            if (++b.tries > BUDGET) return false;
            int[] m = b.mark();
            boolean ok = b.free(x, y);
            if (ok) b.connector(x, y, opposite(flow), DOWN);
            for (int j = 1; j < d && ok; j++) {
                if (!b.free(x, y + j)) ok = false;
                else b.connector(x, y + j, UP, DOWN);
            }
            if (ok && place(steps, i, x, y + d, UP, opposite(flow), b, tight)) return true;
            b.undo(m);
            if (!ok) return false;
        }
        return false;
    }

    /** Step {@code i} at (x, y), then the rest of its block after it. */
    static boolean place(List<Step> steps, int i, int sx, int sy, int in, int flow, Board b, boolean tight) {
        Step s = steps.get(i);
        boolean last = i == steps.size() - 1;
        boolean until = s.params.containsKey("until") && Spec.onUntil(s.kind, "until");
        if (!step(s, sx, sy, in, flow, last && !until, b, tight)) return false;
        int ex = sx, ey = sy;
        boolean down = s.spec() != null && s.spec().hasBody();
        if (Spec.hasElse(s.kind) && s.blocks.containsKey("else")) {
            int[] el = elsePiece(s, sx, sy, flow, b, tight);
            if (el == null) return false;
            ex = el[0];
            ey = el[1];
            down = true;
        }
        if (until) { // 0.26.0: the Until piece after its Work as, along the row
            int[] u = untilPiece(s, sx, sy, flow, b);
            if (u == null) return false;
            ex = u[0];
            ey = u[1];
        }
        return last || (down ? seq(steps, i + 1, ex, ey, UP, flow, b, tight) : seq(steps, i + 1, ex + DX[flow], ey, opposite(flow), flow, b, tight));
    }

    /**
     * 0.26.0: the Until piece after its Work as (the Work as's next side), along the row with connectors between if need
     * be: flow in behind, next on, its condition above (or below); its cell, or null.
     */
    static int[] untilPiece(Step s, int x, int y, int flow, Board b) {
        for (int k = 0; k < MAX_GAP; k++) {
            if (++b.tries > BUDGET) return null;
            int[] m = b.mark();
            boolean ok = true;
            for (int j = 1; j <= k && ok; j++) {
                int cx = x + DX[flow] * j;
                if (!b.free(cx, y)) ok = false;
                else b.connector(cx, y, opposite(flow), flow);
            }
            int ux = x + DX[flow] * (k + 1);
            if (ok && b.free(ux, y)) {
                b.put(ux, y, "until");
                for (int pd : new int[]{UP, DOWN}) {
                    int[] m2 = b.mark();
                    String[] sides = new String[4];
                    sides[opposite(flow)] = "in";
                    sides[flow] = "next";
                    sides[pd] = "until";
                    if (value(s.params.get("until"), ux + DX[pd], y + DY[pd], opposite(pd), b)) {
                        s.untilAt = new int[]{ux, y};
                        s.untilSides = sides;
                        return new int[]{ux, y};
                    }
                    b.undo(m2);
                }
            }
            b.undo(m);
            if (!ok) break;
        }
        return null;
    }

    /** The Else piece below its If (the If's next side), its body along the row; its cell, or null. */
    static int[] elsePiece(Step s, int ifX, int ifY, int flow, Board b, boolean tight) {
        for (int k = 0; k < MAX_GAP; k++) {
            if (++b.tries > BUDGET) return null;
            int[] m = b.mark();
            boolean ok = true;
            for (int j = 0; j < k && ok; j++) {
                if (!b.free(ifX, ifY + 1 + j)) ok = false;
                else b.connector(ifX, ifY + 1 + j, UP, DOWN);
            }
            int y = ifY + 1 + k;
            if (ok && b.free(ifX, y)) {
                b.put(ifX, y, "else");
                s.elseAt = new int[]{ifX, y};
                String[] sides = new String[4];
                sides[UP] = "in";
                sides[flow] = "body";
                sides[DOWN] = "next";
                s.elseSides = sides;
                List<Step> body = s.blocks.get("else");
                if (body == null || body.isEmpty() || seq(body, 0, ifX + DX[flow], y, opposite(flow), flow, b, tight)) return new int[]{ifX, y};
            }
            b.undo(m);
        }
        return null;
    }

    /**
     * A step at (x, y), coming in along its row (running {@code flow}) or from above. Along the row: next on, first part
     * above, second below (or, tight and last, on); a body step: body on, next below, its part above. From above: next
     * on, first part below, second behind; a body step: body on, next below, its part behind. ("On" is the way the row
     * runs: right, or left after a turn.)
     */
    static boolean step(Step s, int x, int y, int in, int flow, boolean last, Board b, boolean tight) {
        Spec.StepSpec spec = s.spec();
        if (spec == null || !b.free(x, y)) return false;
        b.put(x, y, s);
        s.at = new int[]{x, y};
        String[] sides = new String[4];
        sides[in] = "in";
        List<String> keys = new ArrayList<>();
        for (Spec.Param p : spec.params()) if (s.params.containsKey(p.key()) && Spec.onSide(s.kind, p.key()) && !Spec.onUntil(s.kind, p.key())) keys.add(p.key());
        if (s.kind.equals("call")) for (String k : s.params.keySet()) if (Spec.withName(k) != null) keys.add(k); // 0.26.3: what it gives, in order
        int back = opposite(flow);
        if (spec.hasBody()) {
            sides[flow] = "body";
            sides[DOWN] = "next";
            int pd = in == UP ? back : UP;
            if (tight && last && !s.blocks.containsKey("else")) { // nothing comes below: its part goes there
                sides[DOWN] = null;
                pd = DOWN;
            }
            if (!keys.isEmpty()) {
                sides[pd] = keys.getFirst();
                if (!value(s.params.get(keys.getFirst()), x + DX[pd], y + DY[pd], opposite(pd), b)) return false;
            }
            s.sides = sides;
            List<Step> body = s.blocks.get(Spec.bodyBlock(s.kind));
            return body == null || body.isEmpty() || seq(body, 0, x + DX[flow], y, back, flow, b, tight);
        }
        sides[flow] = "next"; // an open next side ends the block
        int[] pds = in != UP ? new int[]{UP, tight && last ? flow : DOWN} : new int[]{DOWN, back};
        for (int k = 0; k < keys.size() && k < 2; k++) {
            int pd = pds[k];
            sides[pd] = keys.get(k);
            if (!value(s.params.get(keys.get(k)), x + DX[pd], y + DY[pd], opposite(pd), b)) return false;
        }
        s.sides = sides;
        return true;
    }

    static List<Value> args(Value v) {
        if (v instanceof Op o) return o.args;
        if (v instanceof Sensor s) return s.args;
        if (v instanceof ItemValue i) return i.args();
        return List.of();
    }

    /**
     * 0.17.8: a laid-out routine with pieces that have no cell (an older routine's item counts, pieces of their own now;
     * a list of kinds read as several steps): a count goes next to its item piece, on its count side or a free side
     * (up, left, right, then down); anything else without a cell, or no free cell, drops the layout, and the automatic
     * layout places it all again.
     */
    public static void complete(Program p) {
        if (!p.laidOut()) return;
        java.util.Set<Long> taken = new java.util.HashSet<>();
        for (int[] c : cells(p)) taken.add(Board.key(c[0], c[1]));
        boolean missing = false;
        for (Step s : p.allSteps()) {
            if (s.at == null || s.blocks.containsKey("else") && s.elseAt == null) missing = true;
            if (s.params.containsKey("until") && Spec.onUntil(s.kind, "until") && s.untilAt == null) missing = true; // 0.26.0
            for (Map.Entry<String, Value> en : s.params.entrySet()) {
                if (!Spec.onSide(s.kind, en.getKey())) continue;
                List<Value> vs = new ArrayList<>();
                Program.values(en.getValue(), vs);
                for (Value v : vs) {
                    if (v.at == null) missing = true;
                    else if (v instanceof ItemValue iv && iv.count != null && iv.count.at == null && !placeCount(iv, taken)) missing = true;
                }
            }
        }
        if (missing) p.clearLayout();
    }

    static boolean placeCount(ItemValue iv, java.util.Set<Long> taken) {
        if (!(iv.count instanceof Const)) return false;
        String[] sides = iv.sides != null ? iv.sides.clone() : Spec.usualItemSides(false);
        List<Integer> order = new ArrayList<>();
        for (int d = 0; d < 4; d++) if ("count".equals(sides[d])) order.add(d);
        for (int d : new int[]{UP, LEFT, RIGHT, DOWN}) if (sides[d] == null) order.add(d);
        for (int d : order) {
            int x = iv.at[0] + DX[d], y = iv.at[1] + DY[d];
            if (x < 0 || y < 0 || taken.contains(Board.key(x, y))) continue;
            for (int k = 0; k < 4; k++) if ("count".equals(sides[k])) sides[k] = null;
            sides[d] = "count";
            iv.sides = sides;
            iv.count.at = new int[]{x, y};
            String[] cs = new String[4];
            cs[opposite(d)] = "out";
            iv.count.sides = cs;
            taken.add(Board.key(x, y));
            return true;
        }
        return false;
    }

    /** A value at (x, y), its output facing {@code out}; its inputs away from it, then right (or down), then the other way. */
    static boolean value(Value v, int x, int y, int out, Board b) {
        if (!b.free(x, y)) return false;
        b.put(x, y, v);
        v.at = new int[]{x, y};
        String[] sides = new String[4];
        sides[out] = "out";
        int away = opposite(out);
        int d2 = away == UP || away == DOWN ? RIGHT : DOWN;
        int[] dirs = SIDEWAYS.get() ? new int[]{d2, away, opposite(d2)} : new int[]{away, d2, opposite(d2)};
        List<Value> args = args(v);
        for (int i = 0; i < args.size() && i < 3; i++) {
            int d = dirs[i];
            sides[d] = v instanceof ItemValue ? "count" : String.valueOf(i + 1);
            boolean placed = false;
            for (int k = 1; k <= MAX_GAP && !placed; k++) {
                int[] m = b.mark();
                boolean ok = true;
                for (int j = 1; j < k && ok; j++) {
                    int cx = x + DX[d] * j, cy = y + DY[d] * j;
                    if (!b.free(cx, cy)) ok = false;
                    else b.connector(cx, cy, opposite(d), d);
                }
                if (ok && value(args.get(i), x + DX[d] * k, y + DY[d] * k, opposite(d), b)) placed = true;
                else b.undo(m);
            }
            if (!placed) return false;
        }
        v.sides = sides;
        return true;
    }
}
