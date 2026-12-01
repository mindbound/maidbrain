package local.maidbrain.path;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;

/**
 * The search (pathfinder design, sections 3 to 5): A* over the blocks her feet can be in, with costs in ticks.
 * <ul>
 * <li>A node is the block her feet are in, in one of three modes, decided by the block: on land (a {@link Judge#floor}),
 * in water ({@link Judge#water}), or on a ladder with no floor ({@link Judge#ladder}).</li>
 * <li>Moves on land: the four sides, stepping up to 0.6 or jumping up to 1.25, stepping down, dropping as far as her
 * health allows (or into water at any height, or onto a ladder), the four diagonals on the level, climbing. In water:
 * the eight sides, up and down, and out onto a bank she can climb. On a ladder: up, down, off to a side.</li>
 * <li>Costs ({@link Speeds}): walking per block (slower on soul sand, honey, cobweb), a jump, a fall's time and any
 * damage, climbing, swimming with the current (the course she can hold: see {@link #swimTicks}), getting into and out of
 * water, opening a door, a little extra beside harmful blocks.</li>
 * <li>Under water, each node carries how long she has been under; a move past {@link Speeds#maxAir} is refused.</li>
 * <li>The estimate: the straight-line distance at her fastest speed, times a weight (1 = the best path; more = fewer
 * steps searched for a path at most that much costlier).</li>
 * <li>When the budget runs out or the goal can't be reached: the best partial path, as Baritone picks it (the best node
 * under several weightings of cost so far against distance left, the first at least 5 blocks from her), else the node
 * closest to the goal.</li>
 * </ul>
 * One planner per search; not thread-safe.
 */
public final class Planner {
    public enum Move { START, WALK, DIAGONAL, STEP_UP, JUMP, DROP, CLIMB_UP, CLIMB_DOWN, SWIM, INTO_WATER, OUT_OF_WATER, OFF_LADDER }

    static final byte LAND = 0, WATER = 1, CLIMB = 2;
    /** How high she can step without jumping (the game's step height) and with a jump. */
    static final double STEP = 0.6, JUMP = 1.25;
    /** How far above the bottom of the water block she's in she can climb out onto a bank: to calibrate. */
    static final double EXIT = 1.25;
    /** Her body while swimming (TLM's swimming size). */
    static final double SWIM_HEIGHT = 0.6;
    static final double DANGER_TICKS = 20, RAIL_TICKS = 2, KEEP_OFF_TICKS = 60;
    private static final double[] COEFFICIENTS = {1.5, 2, 2.5, 3, 4, 5, 10};
    private static final double MIN_PARTIAL = 5;
    private static final double SQRT2 = Math.sqrt(2);

    /** A search: where she is, where to (any of the goals, within {@code accuracy}, counted the game's way), how. */
    public record Request(BlockPos start, List<BlockPos> goals, int accuracy, Speeds speeds, int maxNodes, double weight, long maxNanos) {}

    public record Step(int x, int y, int z, Move move, float feet, float ticks) {
        public BlockPos pos() {
            return new BlockPos(x, y, z);
        }
    }

    /**
     * The result: the steps (the first is where she is), whether it reaches a goal, the work done, why it stopped, and
     * (when asked for, to be shown) the blocks it looked at.
     */
    public record Plan(List<Step> steps, boolean reached, int expanded, long nanos, double cost, String why, @javax.annotation.Nullable Searched searched) {
        public Plan(List<Step> steps, boolean reached, int expanded, long nanos, double cost, String why) {
            this(steps, reached, expanded, nanos, cost, why, null);
        }

        public boolean partial() {
            return !reached;
        }
    }

    /**
     * The blocks a search looked at (0.16.1, for {@code /maidbrain path show search}): each one's position, the time to
     * get there (ticks), the height of her feet there, and flags: 1 looked at from (expanded; else only reached, waiting
     * in the queue), 2 in water, 4 on a ladder.
     */
    public record Searched(long[] cells, float[] ticks, float[] feet, byte[] flags) {}

    /** Most blocks kept for showing a search. */
    public static final int MAX_SEARCHED = 40_000;

    private final Judge j;
    private Request r;
    private double h;
    private double fastest;
    private int[][] goals;
    private int startX, startY, startZ;

    // the nodes, as parallel arrays
    private int n;
    private int[] xs = new int[1024], ys = new int[1024], zs = new int[1024], parent = new int[1024], heapPos = new int[1024];
    private float[] g = new float[1024], f = new float[1024], feet = new float[1024], est = new float[1024];
    private byte[] mode = new byte[1024], move = new byte[1024];
    private short[] air = new short[1024];
    private boolean[] closed = new boolean[1024];
    private final Long2IntOpenHashMap index = new Long2IntOpenHashMap();
    private int[] heap = new int[1024];
    private int heapSize;
    private final int[] bestByCoefficient = new int[COEFFICIENTS.length];
    private final double[] bestScore = new double[COEFFICIENTS.length];
    private int closest = -1;

    private boolean record;

    public Planner(Judge j) {
        this.j = j;
        index.defaultReturnValue(-1);
    }

    /** Keep the blocks it looks at in the plan (to show them). */
    public Planner record(boolean on) {
        this.record = on;
        return this;
    }

    private Searched searched() {
        if (!record) return null;
        int m = Math.min(n, MAX_SEARCHED);
        long[] cells = new long[m];
        float[] ticks = new float[m], fe = new float[m];
        byte[] flags = new byte[m];
        for (int k = 0; k < m; k++) {
            cells[k] = BlockPos.asLong(xs[k], ys[k], zs[k]);
            ticks[k] = g[k];
            fe[k] = feet[k];
            flags[k] = (byte) ((closed[k] ? 1 : 0) | (mode[k] == WATER ? 2 : 0) | (mode[k] == CLIMB ? 4 : 0));
        }
        return new Searched(cells, ticks, fe, flags);
    }

    public Plan search(Request req) {
        long t0 = System.nanoTime();
        this.r = req;
        this.h = j.tr.height();
        this.goals = new int[req.goals().size()][];
        for (int i = 0; i < goals.length; i++) {
            BlockPos p = req.goals().get(i);
            goals[i] = new int[]{p.getX(), p.getY(), p.getZ()};
        }
        this.fastest = req.speeds().fastest(4.0); // with a current of up to 4 blocks a second (Atmospherics' fastest is 3.15)
        Arrays.fill(bestByCoefficient, -1);
        Arrays.fill(bestScore, Double.MAX_VALUE);
        startX = req.start().getX();
        startY = req.start().getY();
        startZ = req.start().getZ();
        int s = startNode(startX, startY, startZ);
        if (s < 0) return new Plan(List.of(), false, 0, System.nanoTime() - t0, 0, "nowhere to stand where she is");
        int expanded = 0;
        String why = "no way to the goal";
        int found = -1;
        while (heapSize > 0) {
            int i = pop();
            closed[i] = true;
            if (reached(xs[i], ys[i], zs[i])) {
                found = i;
                why = "reached";
                break;
            }
            track(i);
            if (++expanded >= req.maxNodes()) {
                why = "step budget used up (" + req.maxNodes() + ")";
                break;
            }
            if ((expanded & 63) == 0 && System.nanoTime() - t0 > req.maxNanos()) { // 0.17.6: every 64 steps (was 1,024), for limits of a few ms
                why = "time limit";
                break;
            }
            expand(i);
        }
        boolean reached = found >= 0;
        int end = reached ? found : partialEnd(s);
        List<Step> steps = new ArrayList<>();
        for (int i = end; i >= 0; i = parent[i]) {
            steps.add(new Step(xs[i], ys[i], zs[i], Move.values()[move[i]], feet[i], g[i]));
        }
        java.util.Collections.reverse(steps);
        return new Plan(steps, reached, expanded, System.nanoTime() - t0, end >= 0 ? g[end] : 0, why, searched());
    }

    // --- the start and the goals ------------------------------------------------------------------------------------

    private int startNode(int x, int y, int z) {
        if (j.water(x, y, z)) return add(x, y, z, WATER, y, -1, Move.START, 0, (short) 0);
        double fl = j.floor(x, y, z);
        if (!Double.isNaN(fl)) return add(x, y, z, LAND, fl, -1, Move.START, 0, (short) 0);
        if (j.ladder(x, y, z)) return add(x, y, z, CLIMB, y, -1, Move.START, 0, (short) 0);
        // in the air (jumping, falling) or on the edge of a block: the floor just below, if any
        for (int dy = 1; dy <= 3; dy++) {
            if (j.water(x, y - dy, z)) return add(x, y - dy, z, WATER, y - dy, -1, Move.START, 0, (short) 0);
            fl = j.floor(x, y - dy, z);
            if (!Double.isNaN(fl)) return add(x, y - dy, z, LAND, fl, -1, Move.START, 0, (short) 0);
        }
        // pressed against something: stand where she is anyway, so she can step away from it
        return add(x, y, z, LAND, y, -1, Move.START, 0, (short) 0);
    }

    private boolean reached(int x, int y, int z) {
        for (int[] p : goals) {
            if (Math.abs(x - p[0]) + Math.abs(y - p[1]) + Math.abs(z - p[2]) <= r.accuracy()) return true;
        }
        return false;
    }

    /** Straight-line distance to the nearest goal, in blocks. */
    private double distance(int x, int y, int z) {
        double best = Double.MAX_VALUE;
        for (int[] p : goals) {
            double dx = x - p[0], dy = y - p[1], dz = z - p[2];
            best = Math.min(best, Math.sqrt(dx * dx + dy * dy + dz * dz));
        }
        return best;
    }

    // --- the moves ----------------------------------------------------------------------------------------------------

    private void expand(int i) {
        int x = xs[i], y = ys[i], z = zs[i];
        switch (mode[i]) {
            case LAND -> land(i, x, y, z, feet[i]);
            case WATER -> water(i, x, y, z);
            default -> climb(i, x, y, z);
        }
    }

    private void land(int i, int x, int y, int z, double fe) {
        Speeds sp = r.speeds();
        // climbing up a ladder she's standing in
        if (j.ladder(x, y, z) && j.ladder(x, y + 1, z)) climbTo(i, x, y + 1, z, sp.climbUp(), Move.CLIMB_UP);
        for (int dir = 0; dir < 4; dir++) {
            int tx = x + Judge.DX[dir], tz = z + Judge.DZ[dir];
            if (!sideways(i, x, y, z, fe, dir, tx, tz)) dropFrom(i, x, y, z, fe, dir, tx, tz);
        }
        // diagonals: on the level and up or down half a block, and since 0.24.9 off an edge, so a line down a slope at an angle
        // needn't zigzag (the user's Lookout hillside: a line down that mixed diagonals with straight drops took her about 38
        // ticks more than planned, a turn at every drop)
        for (int dx = -1; dx <= 1; dx += 2) {
            for (int dz = -1; dz <= 1; dz += 2) diagonal(i, x, y, z, fe, dx, dz);
        }
    }

    /**
     * A diagonal move on land. Level or half a block up or down: past both corners at her height above the higher floor.
     * 0.24.9, a drop: past both corners at her own height before she falls, then the first floor below in the diagonal's
     * column, as far as she may fall (no water or ladder at its foot: those stay straight). Not a jump: tried in 0.24.9, the
     * game's movement control can't carry one out (her body meets the corner blocks before it jumps, so she stalls: up the
     * dev server's slope at an angle she never arrived, and the Lookout walk up took 901 ticks); a jump stays straight until
     * her own walking control (the Pathfinder design tab's layer 2).
     */
    private void diagonal(int i, int x, int y, int z, double fe, int dx, int dz) {
        Speeds sp = r.speeds();
        int tx = x + dx, tz = z + dz;
        int dirX = dx < 0 ? 2 : 3, dirZ = dz < 0 ? 0 : 1;
        for (int ty = y + 1; ty >= y - 1; ty--) {
            double tf = j.floor(tx, ty, tz);
            if (Double.isNaN(tf)) continue;
            double dh = tf - fe;
            if (dh > STEP) return; // a jump: straight only (see above)
            if (dh < -STEP) break; // further down: a drop, below
            double lo = Math.max(fe, tf), hi = lo + h;
            if (!past(x, z, dx, dz, dirX, dirZ, lo, hi)) return;
            double cost = walk(tx, ty, tz) * SQRT2 + (dh < -0.25 ? Speeds.STEP_DOWN : 0) + extras(tx, ty, tz); // 0.24.7: a half step down
            relax(i, tx, ty, tz, LAND, tf, cost, Move.DIAGONAL);
            return;
        }
        // a drop: past the corners at her height, then down the diagonal's column
        if (!past(x, z, dx, dz, dirX, dirZ, fe, fe + h)) return;
        if (!columnClear(tx, tz, y, fe + h)) return;
        for (int ty = y - 1; ty >= y - sp.maxFall() - 2; ty--) {
            double tf = j.floor(tx, ty, tz);
            if (!Double.isNaN(tf)) {
                double drop = fe - tf;
                if (drop <= STEP || drop > sp.maxFall()) return;
                double damage = Math.max(0, Math.ceil(drop - 3));
                relax(i, tx, ty, tz, LAND, tf, sp.walk() * SQRT2 + Speeds.fallTicks(drop) + damage * sp.damage() + extras(tx, ty, tz), Move.DROP);
                return;
            }
            if (j.water(tx, ty, tz) || j.ladder(tx, ty, tz)) return;
            if (!columnClear(tx, tz, ty, ty + 1)) return;
        }
    }

    /** Past both corners of a diagonal, between heights lo and hi: their columns clear and the faces she crosses open. */
    private boolean past(int x, int z, int dx, int dz, int dirX, int dirZ, double lo, double hi) {
        if (!columnClear(x + dx, z, lo, hi) || !columnClear(x, z + dz, lo, hi)) return false;
        return j.crossClear(x, z, dirX, lo, hi) && j.crossClear(x + dx, z, dirZ, lo, hi)
                && j.crossClear(x, z, dirZ, lo, hi) && j.crossClear(x, z + dz, dirX, lo, hi);
    }

    /** A move to a side on land: onto a floor up to a jump higher or a step lower, into water, onto a ladder. */
    private boolean sideways(int i, int x, int y, int z, double fe, int dir, int tx, int tz) {
        Speeds sp = r.speeds();
        for (int ty = y + 1; ty >= y - 1; ty--) {
            double tf = j.floor(tx, ty, tz);
            if (!Double.isNaN(tf)) {
                double dh = tf - fe;
                if (dh > JUMP) return false;
                if (dh < -STEP) return false; // further down than a step: a drop (dropFrom)
                double lo = Math.max(fe, tf), hi = lo + h;
                if (dh > STEP && !j.bodyClear(x, z, fe, h + dh)) return false; // no room to jump
                if (!j.crossClear(x, z, dir, lo, hi)) return false;
                Move m = dh > STEP ? Move.JUMP : dh > 0.05 ? Move.STEP_UP : Move.WALK;
                double cost = walk(tx, ty, tz) + (m == Move.JUMP ? sp.jump() : 0) + (dh < -0.25 ? Speeds.STEP_DOWN : 0) + extras(tx, ty, tz); // 0.24.7: a half step down
                relax(i, tx, ty, tz, LAND, tf, cost, m);
                return true;
            }
            if (ty <= y && j.water(tx, ty, tz)) {
                // into water: her body passes over the edge at her own height
                if (!columnClear(tx, tz, ty + 1, fe + h) || !j.crossClear(x, z, dir, fe, fe + h)) return false;
                relax(i, tx, ty, tz, WATER, ty, sp.walk() + sp.enterWater() + (y - 1 - ty) * 2.0, Move.INTO_WATER);
                return true;
            }
            if (ty <= y && j.ladder(tx, ty, tz)) {
                if (!j.crossClear(x, z, dir, fe, fe + h)) return false;
                climbTo(i, tx, ty, tz, sp.walk() + (ty < y ? sp.climbDown() : 0), ty < y ? Move.CLIMB_DOWN : Move.WALK);
                return true;
            }
        }
        return false;
    }

    /** Stepping off an edge: the first floor, water or ladder below, as far as she may fall. */
    private void dropFrom(int i, int x, int y, int z, double fe, int dir, int tx, int tz) {
        Speeds sp = r.speeds();
        if (!j.crossClear(x, z, dir, fe, fe + h)) return;
        if (!columnClear(tx, tz, y, fe + h)) return;
        for (int ty = y - 1; ty >= y - sp.maxFall() - 2; ty--) {
            double tf = j.floor(tx, ty, tz);
            if (!Double.isNaN(tf)) {
                double drop = fe - tf;
                if (drop > sp.maxFall()) return;
                double damage = Math.max(0, Math.ceil(drop - 3));
                relax(i, tx, ty, tz, LAND, tf, sp.walk() + Speeds.fallTicks(drop) + damage * sp.damage() + extras(tx, ty, tz), Move.DROP);
                return;
            }
            if (j.water(tx, ty, tz)) {
                relax(i, tx, ty, tz, WATER, ty, sp.walk() + Speeds.fallTicks(fe - ty) + sp.enterWater(), Move.INTO_WATER);
                return;
            }
            if (j.ladder(tx, ty, tz)) {
                climbTo(i, tx, ty, tz, sp.walk() + (y - ty) * sp.climbDown(), Move.CLIMB_DOWN);
                return;
            }
            if (!columnClear(tx, tz, ty, ty + 1)) return; // something in the way of her fall
        }
    }

    private void water(int i, int x, int y, int z) {
        Speeds sp = r.speeds();
        for (int dir = 0; dir < 4; dir++) {
            int tx = x + Judge.DX[dir], tz = z + Judge.DZ[dir];
            if (j.water(tx, y, tz)) {
                if (!j.crossClear(x, z, dir, y + 0.05, y + SWIM_HEIGHT)) continue;
                double t = swimTicks(x, y, z, tx, tz, 1.0);
                if (t > 0) relaxWater(i, tx, y, tz, t);
            } else {
                outOfWater(i, x, y, z, dir, tx, tz);
            }
        }
        for (int dx = -1; dx <= 1; dx += 2) {
            for (int dz = -1; dz <= 1; dz += 2) {
                int tx = x + dx, tz = z + dz;
                if (!j.water(tx, y, tz) || !j.water(x + dx, y, z) || !j.water(x, y, z + dz)) continue;
                double t = swimTicks(x, y, z, tx, tz, SQRT2);
                if (t > 0) relaxWater(i, tx, y, tz, t);
            }
        }
        // longer swims (two blocks one way, one the other), for steep courses in a strong current, where the eight
        // neighbours' courses can't be held: every water block in between too
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.abs(dx) + Math.abs(dz) != 3) continue;
                int tx = x + dx, tz = z + dz;
                if (!j.water(tx, y, tz) || !allWater(x, y, z, tx, tz)) continue;
                double t = swimTicks(x, y, z, tx, tz, Math.sqrt(dx * dx + dz * dz));
                if (t > 0) relaxWater(i, tx, y, tz, t);
            }
        }
        double vertical = 20.0 / sp.swim();
        if (j.water(x, y + 1, z)) relaxWater(i, x, y + 1, z, vertical);
        if (j.water(x, y - 1, z)) relaxWater(i, x, y - 1, z, vertical);
    }

    /** Whether every block between two water blocks (their bounding rectangle) is water she can be in. */
    private boolean allWater(int x, int y, int z, int tx, int tz) {
        for (int ax = Math.min(x, tx); ax <= Math.max(x, tx); ax++) {
            for (int az = Math.min(z, tz); az <= Math.max(z, tz); az++) {
                if (!j.water(ax, y, az)) return false;
            }
        }
        return true;
    }

    /** Out onto a bank: a floor no higher than {@link #EXIT} above the bottom of her water block, with room to climb over. */
    private void outOfWater(int i, int x, int y, int z, int dir, int tx, int tz) {
        Speeds sp = r.speeds();
        for (int ty = y + 1; ty >= y; ty--) {
            double tf = j.floor(tx, ty, tz);
            if (Double.isNaN(tf)) continue;
            if (tf - y > EXIT) return;
            if (!columnClear(x, z, y + 1, tf + h) || !j.crossClear(x, z, dir, Math.max(y + 0.5, tf), tf + h)) return;
            relax(i, tx, ty, tz, LAND, tf, sp.walk() + sp.exitWater() + extras(tx, ty, tz), Move.OUT_OF_WATER);
            return;
        }
    }

    private void climb(int i, int x, int y, int z) {
        Speeds sp = r.speeds();
        if (j.ladder(x, y + 1, z)) climbTo(i, x, y + 1, z, sp.climbUp(), Move.CLIMB_UP);
        if (j.ladder(x, y - 1, z) || !Double.isNaN(j.floor(x, y - 1, z))) climbTo(i, x, y - 1, z, sp.climbDown(), Move.CLIMB_DOWN);
        for (int dir = 0; dir < 4; dir++) {
            int tx = x + Judge.DX[dir], tz = z + Judge.DZ[dir];
            for (int ty = y + 1; ty >= y; ty--) {
                double tf = j.floor(tx, ty, tz);
                if (Double.isNaN(tf) || tf - y > JUMP) continue;
                if (!j.bodyClear(x, z, y, Math.max(h, tf + h - y)) || !j.crossClear(x, z, dir, tf, tf + h)) break;
                relax(i, tx, ty, tz, LAND, tf, sp.walk() + (tf - y > STEP ? sp.climbUp() : 0) + extras(tx, ty, tz), Move.OFF_LADDER);
                break;
            }
            if (j.ladder(tx, y, tz) && j.crossClear(x, z, dir, y, y + h)) climbTo(i, tx, y, tz, sp.walk(), Move.WALK);
        }
    }

    /** A climbing move: the target is on land if it has a floor (the foot of a ladder), in water, or on the ladder. */
    private void climbTo(int i, int x, int y, int z, double cost, Move mv) {
        if (j.water(x, y, z)) {
            relax(i, x, y, z, WATER, y, cost, mv);
            return;
        }
        double fl = j.floor(x, y, z);
        if (!Double.isNaN(fl)) relax(i, x, y, z, LAND, fl, cost, mv);
        else if (j.ladder(x, y, z)) relax(i, x, y, z, CLIMB, y, cost, mv);
    }

    // --- costs ----------------------------------------------------------------------------------------------------------

    /** Ticks to walk one block onto this node: slower on what slows her (the floor block or the block at her feet). */
    private double walk(int x, int y, int z) {
        double sf = Math.min(Judge.speedFactor(j.cell(x, y, z)), Judge.speedFactor(j.cell(x, y - 1, z)));
        return r.speeds().walk() / Math.max(0.05, sf);
    }

    /** Opening a door on the way, something harmful beside her, rails. */
    private double extras(int x, int y, int z) {
        double e = 0;
        long feetCell = j.cell(x, y, z), head = j.cell(x, y + 1, z);
        if (Judge.has(feetCell, Judge.OPENS) || Judge.has(head, Judge.OPENS)) e += r.speeds().door();
        if (Judge.has(feetCell, Judge.KEEP_OFF)) e += KEEP_OFF_TICKS; // 0.17.5: a block that says keep off (Create's seats)
        else if (Judge.type(feetCell) == net.minecraft.world.level.pathfinder.PathType.RAIL) e += RAIL_TICKS;
        if (j.danger(x, y, z)) e += DANGER_TICKS;
        return e;
    }

    /**
     * Ticks to swim from one block to the next ({@code dist} blocks apart) against or with the current: she holds the
     * course while the current across it is less than her swimming speed s; her speed along it is then
     * {@code u.d + sqrt(s^2 - |u x d|^2)}. Negative when she can't hold the course (or hardly moves along it).
     */
    double swimTicks(int x, int y, int z, int tx, int tz, double dist) {
        long a = j.cell(x, y, z), b = j.cell(tx, y, tz);
        double ux = 0, uz = 0;
        int k = 0;
        if (Judge.has(a, Judge.FLOW)) {
            ux += Judge.flowX(a);
            uz += Judge.flowZ(a);
            k++;
        }
        if (Judge.has(b, Judge.FLOW)) {
            ux += Judge.flowX(b);
            uz += Judge.flowZ(b);
            k++;
        }
        if (k > 0) {
            ux *= r.speeds().currentFactor() / k;
            uz *= r.speeds().currentFactor() / k;
        }
        double dx = (tx - x) / dist, dz = (tz - z) / dist;
        double s = r.speeds().swim();
        double cross = Math.abs(ux * dz - uz * dx), along = ux * dx + uz * dz;
        if (cross >= s) return -1;
        double speed = along + Math.sqrt(s * s - cross * cross);
        if (speed < 0.1) return -1;
        return 20.0 * dist / speed;
    }

    // --- the open set ---------------------------------------------------------------------------------------------------

    private void relaxWater(int i, int tx, int ty, int tz, double cost) {
        int a = j.under(tx, ty, tz) ? air[i] + (int) Math.ceil(cost) : 0;
        if (a > r.speeds().maxAir()) return;
        relax(i, tx, ty, tz, WATER, ty, cost, Move.SWIM, (short) a);
    }

    private void relax(int from, int x, int y, int z, byte m, double fe, double cost, Move mv) {
        relax(from, x, y, z, m, fe, cost, mv, (short) 0);
    }

    private void relax(int from, int x, int y, int z, byte m, double fe, double cost, Move mv, short a) {
        if (cost <= 0) return;
        double ng = g[from] + cost;
        long key = BlockPos.asLong(x, y, z);
        int k = index.get(key);
        if (k < 0) {
            add(x, y, z, m, fe, from, mv, ng, a);
        } else if (!closed[k] && ng < g[k] - 1e-3) {
            g[k] = (float) ng;
            f[k] = (float) (ng + est[k]);
            parent[k] = from;
            move[k] = (byte) mv.ordinal();
            feet[k] = (float) fe;
            mode[k] = m;
            air[k] = a;
            up(heapPos[k]);
        }
    }

    private int add(int x, int y, int z, byte m, double fe, int from, Move mv, double ng, short a) {
        if (n == xs.length) grow();
        int k = n++;
        xs[k] = x;
        ys[k] = y;
        zs[k] = z;
        mode[k] = m;
        feet[k] = (float) fe;
        parent[k] = from;
        move[k] = (byte) mv.ordinal();
        g[k] = (float) ng;
        est[k] = (float) (distance(x, y, z) * fastest * r.weight());
        f[k] = g[k] + est[k];
        air[k] = a;
        closed[k] = false;
        index.put(BlockPos.asLong(x, y, z), k);
        push(k);
        return k;
    }

    private void grow() {
        int c = xs.length * 2;
        xs = Arrays.copyOf(xs, c);
        ys = Arrays.copyOf(ys, c);
        zs = Arrays.copyOf(zs, c);
        parent = Arrays.copyOf(parent, c);
        heapPos = Arrays.copyOf(heapPos, c);
        g = Arrays.copyOf(g, c);
        f = Arrays.copyOf(f, c);
        feet = Arrays.copyOf(feet, c);
        est = Arrays.copyOf(est, c);
        mode = Arrays.copyOf(mode, c);
        move = Arrays.copyOf(move, c);
        air = Arrays.copyOf(air, c);
        closed = Arrays.copyOf(closed, c);
    }

    private void push(int k) {
        if (heapSize == heap.length) heap = Arrays.copyOf(heap, heap.length * 2);
        heap[heapSize] = k;
        heapPos[k] = heapSize;
        up(heapSize++);
    }

    private int pop() {
        int top = heap[0];
        heap[0] = heap[--heapSize];
        heapPos[heap[0]] = 0;
        if (heapSize > 0) down(0);
        return top;
    }

    private void up(int p) {
        int k = heap[p];
        while (p > 0) {
            int q = (p - 1) >> 1;
            int kq = heap[q];
            if (f[kq] <= f[k]) break;
            heap[p] = kq;
            heapPos[kq] = p;
            p = q;
        }
        heap[p] = k;
        heapPos[k] = p;
    }

    private void down(int p) {
        int k = heap[p];
        while (true) {
            int c = 2 * p + 1;
            if (c >= heapSize) break;
            if (c + 1 < heapSize && f[heap[c + 1]] < f[heap[c]]) c++;
            if (f[heap[c]] >= f[k]) break;
            heap[p] = heap[c];
            heapPos[heap[p]] = p;
            p = c;
        }
        heap[p] = k;
        heapPos[k] = p;
    }

    // --- partial paths --------------------------------------------------------------------------------------------------

    private void track(int i) {
        double hTicks = distance(xs[i], ys[i], zs[i]) * fastest;
        if (closest < 0 || hTicks < distance(xs[closest], ys[closest], zs[closest]) * fastest - 1e-6) closest = i;
        for (int c = 0; c < COEFFICIENTS.length; c++) {
            double score = hTicks + g[i] / COEFFICIENTS[c];
            if (score < bestScore[c]) {
                bestScore[c] = score;
                bestByCoefficient[c] = i;
            }
        }
    }

    private int partialEnd(int start) {
        for (int c = 0; c < COEFFICIENTS.length; c++) {
            int i = bestByCoefficient[c];
            if (i < 0) continue;
            double dx = xs[i] - startX, dy = ys[i] - startY, dz = zs[i] - startZ;
            if (Math.sqrt(dx * dx + dy * dy + dz * dz) >= MIN_PARTIAL) return i;
        }
        return closest >= 0 ? closest : start;
    }

    /** Whether nothing in this column, between heights {@code lo} and {@code hi}, is in her way or harmful. */
    private boolean columnClear(int x, int z, double lo, double hi) {
        int y0 = (int) Math.floor(lo), y1 = (int) Math.floor(hi - 1e-6);
        for (int yy = y0; yy <= y1; yy++) {
            long c = j.cell(x, yy, z);
            if (Judge.has(c, Judge.UNKNOWN | Judge.HARMFUL | Judge.LAVA)) return false;
            if (j.shape(x, yy, z, c).centerHits(lo - yy + 1e-3, hi - yy)) return false;
        }
        return true;
    }

    /** The judge's cells looked at so far (for the trace). */
    public int cells() {
        return j.size();
    }
}
