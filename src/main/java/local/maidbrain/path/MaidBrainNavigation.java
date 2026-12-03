package local.maidbrain.path;

import com.github.tartaricacid.touhoulittlemaid.entity.ai.navigation.MaidPathNavigation;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.mojang.logging.LogUtils;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import javax.annotation.Nullable;
import local.maidbrain.MaidBrainConfig;
import local.maidbrain.world.Errands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/**
 * Maid Brain's navigation (pathfinder design, sections 1 and 6): a subclass of TLM's ground navigation, so whatever asks
 * a maid's navigation for something gets the game's own answers. This part follows a plan ({@link #follow}): on land
 * through the game's movement control (TLM's version handles her jumps; TLM's ladder check sees the stacked nodes),
 * steered along the path's line rather than from step to step ({@link #steer}, 0.16.1: a point a block ahead on a
 * straight run, aimed against her drift across it, slower before a drop she'd fly past), and moving on past steps she
 * was carried past ({@link #passed}); in water with her own swimming ({@link #travel}): she points where she can hold
 * her course against the current, gets the game's lift over a bank she swims into, and swims at the plan's speed. A
 * progress watch compares each step with its expected time, and a watch for circling notes it in her trace.
 * <p>The takeover (design sections 1, 3 and 7): every path asked of her navigation ({@link #createPath}) is planned by
 * Maid Brain's search, unless its scope is switched off ({@link Scope}), she's on a Sable ship or the goal is in one, or
 * the search finds no way at all and TLM's does: then TLM's pathfinder (this class's parent) plans it. An instant search
 * on the live world answers at once; when it runs out of steps, a full search on the worker thread (on a copy of the
 * chunks) follows, and its path replaces the first one where she is. She plans again when she falls behind, when a block
 * on her way ahead changes, and gives up after three plans that didn't get her on.
 */
public class MaidBrainNavigation extends MaidPathNavigation {
    private static final org.slf4j.Logger LOG = LogUtils.getLogger();
    /** The one worker thread for every maid's full searches (as MineColonies does): requests queue. */
    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "Maid Brain pathfinder");
        t.setDaemon(true);
        t.setPriority(Thread.NORM_PRIORITY - 1);
        return t;
    });
    /** How long an instant search's answer is kept for the same start and goal (TLM's tasks repeat their checks). */
    static final int CACHE_TICKS = 20;
    /** The farthest a full search's copy of the world reaches from her, in blocks. */
    static final int REACH_LIMIT = 192;

    /** Whose walk a request is (design section 1): each has its own setting. */
    public enum Scope { OWN, FOLLOW, TASKS }

    /** How close to a step's centre counts as there (the game's own figure for her width: 0.75 - 0.3). */
    static final double REACH = 0.45;
    /** Water's drag on her each tick (the game's, for a mob in water). */
    static final double DRAG = 0.8;
    /** How late she may be at a step before it counts as stuck: twice its expected time plus a second. */
    static final double LATE_FACTOR = 2.0, LATE_GRACE = 20;
    /**
     * Steering on land (0.16.1): how far ahead on a straight run she aims (blocks), and how many ticks of her drift across
     * the line she aims against. Simulated with her movement (friction 0.546 a tick, a 90-degree turn at full speed):
     * aiming at the step's centre she swings up to 0.47 blocks off the line (0.68 at the speed of getting to safety);
     * with these 0.19 (0.22), settled in five ticks without swinging back.
     */
    static final double LOOK = 1.0, DRIFT = 2.0;
    /** Her speed before a drop she'd otherwise fly past (the way on after it turns or goes up): a share of the speed asked for. */
    static final double DROP_SLOW = 0.6;
    /** Circling: within this many blocks of one spot (also up and down) for this many ticks while on her way (noted in her trace once per path). */
    static final double CIRCLE_RADIUS = 1.5;
    static final int CIRCLE_TICKS = 40;

    protected final EntityMaid maid;
    private boolean swimming;
    private double swimBps = Speeds.SWIM_BPS;
    private double currentFactor = 1.0;
    private int reachedAt;
    private int stuck;
    @Nullable
    private Terrain here;
    /** Someone asked to see her searches (0.16.1): her plans keep the blocks they looked at. */
    public volatile boolean recordSearch;
    /** For the self-test: other callers' paths are refused while a plan is being followed. */
    private boolean locked;
    /** A block changed near the path ahead since it was planned (the server's notice; the takeover plans again). */
    private boolean blockChanged;
    /** She has been in the water on the current stretch of water steps. */
    private boolean wet;
    // the watch for circling: where she was each tick lately, and whether this path's circling is already noted
    private final double[] recentX = new double[CIRCLE_TICKS + 1], recentY = new double[CIRCLE_TICKS + 1], recentZ = new double[CIRCLE_TICKS + 1];
    private int recentN;
    @Nullable
    private Path circlingNoted, circlingWatched;
    private int circlingNotedAt = -100000;
    // what the current path is for
    private Set<BlockPos> targets = Set.of();
    private int accuracy;
    @Nullable
    private BlockPos targetPos;
    private Scope scope = Scope.TASKS;
    private int replans;
    // the full search on the worker thread
    @Nullable
    private Future<Planner.Plan> pending;
    private Set<BlockPos> pendingTargets = Set.of();
    private int pendingAccuracy;
    /** 0.24.0, the outcome log: when the worker's search began (game time), and whether it was for her errand's walk. */
    private long pendingAt;
    private boolean pendingErrand;
    private final Map<Long, Cached> cache = new LinkedHashMap<>(16, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Long, Cached> e) {
            return size() > 32;
        }
    };

    /**
     * A plan kept for a second. 0.24.4: when (game time) it was searched, and the outcome log's action it was counted
     * for: a cached plan taken for her errand's walk counts there too, once (in play a walk home showed no plan of hers).
     */
    private static final class Cached {
        final Planner.Plan plan;
        final int tick;
        final long at;
        @Nullable String counted;

        Cached(Planner.Plan plan, int tick, long at) {
            this.plan = plan;
            this.tick = tick;
            this.at = at;
        }
    }

    public MaidBrainNavigation(EntityMaid maid, Level level) {
        super(maid, level);
        this.maid = maid;
    }

    /** Follows a plan at a speed modifier; false if it has no steps. */
    public boolean follow(Planner.Plan plan, BlockPos target, double speed, Speeds speeds) {
        if (plan.steps().isEmpty()) return false;
        BrainPath p = new BrainPath(plan, target);
        if (p.getNodeCount() > 1) p.advance(); // the first step is where she is
        swimBps = speeds.swim();
        currentFactor = speeds.currentFactor();
        boolean ok = super.moveTo(p, speed); // the game's way, so Lithium's watch over moving mobs sees it
        reachedAt = tick;
        stuck = 0;
        return ok;
    }

    @Nullable
    public BrainPath brainPath() {
        return path instanceof BrainPath b ? b : null;
    }

    public boolean swimming() {
        return swimming;
    }

    /** How many times she fell behind on the current path (the takeover plans again then). */
    public int stuck() {
        return stuck;
    }

    @Override
    public void stop() {
        if (locked && path instanceof BrainPath p && !p.isDone()) return;
        boolean ours = path instanceof BrainPath;
        super.stop();
        setSwimming(false);
        // her steering aims up to a block ahead: the move control would still take her one more step towards it (and turn
        // her) after the stop, as it did when she sat back down on her spot (0.16.1): it stops too
        if (ours && maid.getMoveControl() instanceof MoveHold h) h.maidbrain$hold();
    }

    @Override
    public void tick() {
        collect();
        if (!(path instanceof BrainPath p)) {
            setSwimming(false);
            super.tick();
            return;
        }
        tick++;
        if (takeBlockChanged() && !stillGood(p)) replan("a block on her way changed");
        if (p.isDone()) {
            setSwimming(false);
            return;
        }
        int i = p.getNextNodeIndex();
        Vec3 pos = maid.position();
        // reached the step, or a later one on the same level (she cut a corner)
        for (int k = i; k < Math.min(p.getNodeCount(), i + 3); k++) {
            if (reached(p, k, pos)) {
                p.setNextNodeIndex(k + 1);
                reachedAt = tick;
                if (p.isDone()) {
                    setSwimming(false);
                    return;
                }
                i = k + 1;
                break;
            }
            if (p.move(k) != Planner.Move.WALK && p.move(k) != Planner.Move.DIAGONAL) break;
        }
        i = passed(p, i, pos);
        if (p.isDone()) {
            setSwimming(false);
            return;
        }
        boolean inWater = maid.isInWater();
        if (inWater) wet = true;
        if (!inWater && wet && p.water(i) && maid.onGround()) {
            // out of the water before the plan's way out, nearer to it than to her water step (a current carried her
            // to another bit of bank): on to the first step after the water, rather than back in
            for (int k = i + 1; k < p.getNodeCount(); k++) {
                if (!p.water(k)) {
                    if (horizontal(p, k, pos) <= horizontal(p, i, pos)) {
                        p.setNextNodeIndex(k);
                        reachedAt = tick;
                        i = k;
                        wet = false;
                    }
                    break;
                }
            }
        }
        if (!p.water(i) && !inWater) wet = false;
        if (inWater && p.water(i)) {
            // a current won't let her hit each step: move on to whichever of the next few she's nearest
            int best = i;
            double bestD = horizontal(p, i, pos);
            for (int k = i + 1; k < Math.min(p.getNodeCount(), i + 6); k++) {
                double d = horizontal(p, k, pos);
                if (d < bestD) {
                    bestD = d;
                    best = k;
                }
            }
            if (best > i) {
                p.setNextNodeIndex(best);
                reachedAt = tick;
                i = best;
            }
        }
        Node n = p.getNode(i);
        setSwimming(inWater && (p.water(i) || p.move(i) == Planner.Move.OUT_OF_WATER));
        if (!swimming) steer(p, i, pos);
        watchCircling(p, i, pos);
        double expected = Math.max(1, p.ticks(i) - p.ticks(Math.max(0, i - 1)));
        if (tick - reachedAt > expected * LATE_FACTOR + LATE_GRACE) {
            stuck++;
            reachedAt = tick;
            if (!locked) replan("she fell behind at step " + i);
        }
    }

    // --- on land: steering and overshooting (0.16.1) ---------------------------------------------------------------------

    private static boolean flat(Planner.Move m) {
        return m == Planner.Move.WALK || m == Planner.Move.DIAGONAL;
    }

    /** A step on land she walks, steps, jumps or drops to (not water, not a ladder). */
    private static boolean onLand(BrainPath p, int k) {
        Planner.Move m = p.move(k);
        return !p.water(k) && m != Planner.Move.CLIMB_UP && m != Planner.Move.CLIMB_DOWN && m != Planner.Move.OFF_LADDER && m != Planner.Move.OUT_OF_WATER;
    }

    private int moveOn(BrainPath p, int k) {
        p.setNextNodeIndex(k);
        reachedAt = tick;
        return k;
    }

    /**
     * Steps she has been carried past count as reached: on the ground in the block of one of the next few steps, on its
     * level (a drop she flew past, a corner she cut); or past a step's centre on the line to the next one, at their height,
     * less than half a block off it. Without this she turned back for the step she had overshot (on a slope of drops,
     * 2026-11-22: twenty ticks back and forth).
     */
    private int passed(BrainPath p, int i, Vec3 pos) {
        if (maid.isInWater() || p.isDone()) return i;
        int count = p.getNodeCount();
        if (maid.onGround()) {
            int bx = Mth.floor(pos.x), bz = Mth.floor(pos.z);
            for (int k = Math.min(count - 1, i + 5); k > i; k--) {
                Node n = p.getNode(k);
                if (n.x == bx && n.z == bz && onLand(p, k) && Math.abs(pos.y - p.feet(k)) < 0.6) {
                    if (k + 1 >= count) return moveOn(p, count);
                    return moveOn(p, k + 1);
                }
            }
        }
        while (i + 1 < count && onLand(p, i) && onLand(p, i + 1)) {
            Node a = p.getNode(i), b = p.getNode(i + 1);
            double ux = b.x - a.x, uz = b.z - a.z, len = Math.sqrt(ux * ux + uz * uz);
            if (len < 1e-6) break;
            ux /= len;
            uz /= len;
            double rx = pos.x - (a.x + 0.5), rz = pos.z - (a.z + 0.5);
            double along = rx * ux + rz * uz, cross = Math.abs(-rx * uz + rz * ux);
            double lo = Math.min(p.feet(i), p.feet(i + 1)) - 0.6, hi = Math.max(p.feet(i), p.feet(i + 1)) + 0.6;
            if (along > 0 && along < len && cross < 0.5 && pos.y > lo && pos.y < hi) {
                i = moveOn(p, i + 1);
            } else {
                break;
            }
        }
        return i;
    }

    /**
     * Where she heads on land, and how fast. On a straight run of level steps she aims a block ahead along the line (not at
     * each step's centre, which she overshot at every turn: she moves 0.38 blocks a tick on an errand and keeps over half
     * of it each tick); on every land step the aim is moved against her drift across the line; before a drop she would
     * fly past (the way on after it turns, or goes up) she slows down.
     */
    private void steer(BrainPath p, int i, Vec3 pos) {
        Node n = p.getNode(i);
        double tx = n.x + 0.5, tz = n.z + 0.5, ty = p.feet(i), factor = 1.0;
        if (i > 0 && onLand(p, i) && !maid.isInWater()) {
            Node a = p.getNode(i - 1);
            double ax = a.x + 0.5, az = a.z + 0.5;
            double ux = tx - ax, uz = tz - az, len = Math.sqrt(ux * ux + uz * uz);
            if (len > 1e-6) {
                ux /= len;
                uz /= len;
                double rx = pos.x - ax, rz = pos.z - az;
                double along = rx * ux + rz * uz;
                if (flat(p.move(i))) {
                    // the straight run from here: level steps on in the same direction
                    double run = len;
                    int end = i;
                    while (end + 1 < p.getNodeCount() && flat(p.move(end + 1)) && !p.water(end + 1) && Math.abs(p.feet(end + 1) - p.feet(end)) < 0.05
                            && run < along + LOOK + 1) {
                        Node c = p.getNode(end), d = p.getNode(end + 1);
                        double vx = d.x - c.x, vz = d.z - c.z, vl = Math.sqrt(vx * vx + vz * vz);
                        if (vl < 1e-6 || Math.abs(vx / vl - ux) > 1e-3 || Math.abs(vz / vl - uz) > 1e-3) break;
                        if (opens(d) || opens(c)) break; // a door or gate: up to it, so it opens before she's at it
                        run += vl;
                        end++;
                    }
                    double t = Mth.clamp(along + LOOK, 0, run);
                    tx = ax + ux * t;
                    tz = az + uz * t;
                }
                Vec3 v = maid.getDeltaMovement();
                double drift = -v.x * uz + v.z * ux;
                tx -= -uz * drift * DRIFT;
                tz -= ux * drift * DRIFT;
                // a drop just ahead whose way on turns or changes level: slow, so she lands in its block
                int dropAt = -1;
                if (p.move(i) == Planner.Move.DROP) dropAt = i;
                else if (i + 1 < p.getNodeCount() && p.move(i + 1) == Planner.Move.DROP && Math.abs(pos.y - p.feet(i)) < 0.6) dropAt = i + 1;
                if (dropAt >= 0 && dropAt + 1 < p.getNodeCount() && maid.onGround()) {
                    Node d = p.getNode(dropAt), before = p.getNode(dropAt - 1), after = p.getNode(dropAt + 1);
                    // straight on, level or down again (a slope of drops: landing a block further on is landing on the way)
                    boolean straightOn = after.x - d.x == d.x - before.x && after.z - d.z == d.z - before.z && p.feet(dropAt + 1) < p.feet(dropAt) + 0.05
                            && onLand(p, dropAt + 1);
                    double toEdge = Math.sqrt(Math.pow(d.x + 0.5 - pos.x, 2) + Math.pow(d.z + 0.5 - pos.z, 2)) - 0.5;
                    if (!straightOn && toEdge < 1.2) factor = DROP_SLOW;
                }
            }
        }
        maid.getMoveControl().setWantedPosition(tx, ty, tz, speedModifier * factor);
    }

    /** A door, gate or trapdoor in the step's block (anything that opens): her steering doesn't look past it. */
    private boolean opens(Node n) {
        return maid.level().getBlockState(new BlockPos(n.x, n.y, n.z)).hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.OPEN)
                || maid.level().getBlockState(new BlockPos(n.x, n.y + 1, n.z)).hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.OPEN);
    }

    /**
     * Notes in her trace, in the log and in the counts when she goes round in circles on her way: within 1.5 blocks of one
     * spot (also up and down) for two seconds on one path while moving at least 3 blocks (standing still, waiting for a
     * door say, isn't circling); with what the path asks of her there. Once per path, at most every ten seconds.
     */
    private void watchCircling(BrainPath p, int i, Vec3 pos) {
        if (p != circlingWatched) {
            circlingWatched = p;
            recentN = 0;
        }
        int slot = recentN % recentX.length;
        recentX[slot] = pos.x;
        recentY[slot] = pos.y;
        recentZ[slot] = pos.z;
        recentN++;
        if (recentN < recentX.length || circlingNoted == p || tick - circlingNotedAt < 200 || maid.isPassenger()) return;
        double moved = 0;
        for (int k = 0; k < recentX.length; k++) {
            double dx = recentX[k] - pos.x, dy = recentY[k] - pos.y, dz = recentZ[k] - pos.z; // up or down a ladder isn't circling
            if (dx * dx + dy * dy + dz * dz > CIRCLE_RADIUS * CIRCLE_RADIUS) return;
            int prev = (k + recentX.length - 1) % recentX.length;
            if (k != recentN % recentX.length) {
                moved += Math.sqrt(Math.pow(recentX[k] - recentX[prev], 2) + Math.pow(recentZ[k] - recentZ[prev], 2));
            }
        }
        if (moved < 3) return;
        circlingNoted = p;
        circlingNotedAt = tick;
        Node n = p.getNode(i);
        PathTrace.circling(maid, String.format(java.util.Locale.ROOT, "near %d, %d, %d for %d ticks: step %d of %d (%s to %d, %d, %d, her feet %.2f there, hers %.2f; %s, %s)",
                Mth.floor(pos.x), Mth.floor(pos.y), Mth.floor(pos.z), CIRCLE_TICKS, i, p.getNodeCount(), p.move(i).name().toLowerCase(java.util.Locale.ROOT), n.x, n.y, n.z,
                p.feet(i), pos.y, maid.onGround() ? "on the ground" : "in the air", maid.isInWater() ? "in water" : "dry"), scope);
        local.maidbrain.outcomes.Outcomes.circling(maid); // 0.24.0
    }

    private static double horizontal(BrainPath p, int k, Vec3 pos) {
        Node n = p.getNode(k);
        double dx = pos.x - (n.x + 0.5), dz = pos.z - (n.z + 0.5);
        return Math.sqrt(dx * dx + dz * dz);
    }

    private boolean reached(BrainPath p, int k, Vec3 pos) {
        Node n = p.getNode(k);
        double dx = Math.abs(pos.x - (n.x + 0.5)), dz = Math.abs(pos.z - (n.z + 0.5));
        if (p.water(k)) return dx < 0.6 && dz < 0.6 && Math.abs(pos.y - n.y) < 1.2;
        Planner.Move m = p.move(k);
        if (m == Planner.Move.CLIMB_UP || m == Planner.Move.CLIMB_DOWN) return dx < 0.6 && dz < 0.6 && Math.abs(pos.y - p.feet(k)) < 0.4;
        return dx < REACH && dz < REACH && Math.abs(pos.y - p.feet(k)) < 1.0;
    }

    private void setSwimming(boolean on) {
        if (swimming == on) return;
        swimming = on;
        maid.getSwimManager().setWantToSwim(on); // TLM's swimming pose and size (0.6 high)
        if (!on) maid.getSwimManager().setReadyToLand(false);
    }

    // --- her own swimming ---------------------------------------------------------------------------------------------

    /** From her {@code travel}: true when Maid Brain moved her (swimming on its path), so TLM's swimming stays out of it. */
    public static boolean travel(EntityMaid maid) {
        if (!(maid.getNavigation() instanceof MaidBrainNavigation nav) || !nav.swimming || !maid.isInWater()) return false;
        if (!(nav.path instanceof BrainPath p) || p.isDone()) return false;
        nav.swim(p);
        return true;
    }

    private final double[] flow = new double[2];

    private void swim(BrainPath p) {
        int i = p.getNextNodeIndex();
        double s = swimBps / 20.0;
        // the current where she is, in blocks a tick
        double ux = 0, uz = 0;
        BlockPos at = maid.blockPosition();
        FluidState fs = maid.level().getFluidState(at);
        if (here == null) here = new LiveTerrain(maid.level(), null);
        if (Currents.at(here, at.getX(), at.getY(), at.getZ(), fs, flow)) {
            ux = flow[0] * currentFactor / 20.0;
            uz = flow[1] * currentFactor / 20.0;
        }
        // the first of the next few steps whose course she can hold (through the water at speed s, carried by the
        // current, along the straight line to it); none: straight across the current toward the next one
        int target = i;
        double dx = 0, dz = 0, dist = 0;
        boolean holdable = false;
        for (int k = i; k < Math.min(p.getNodeCount(), i + 4); k++) {
            Node m = p.getNode(k);
            double ex = m.x + 0.5 - maid.getX(), ez = m.z + 0.5 - maid.getZ();
            double el = Math.sqrt(ex * ex + ez * ez);
            if (el < 1e-3) continue;
            ex /= el;
            ez /= el;
            double cr = ux * ez - uz * ex, al = ux * ex + uz * ez;
            if (Math.abs(cr) < s * 0.95 && al + Math.sqrt(s * s - cr * cr) > 0.005) {
                target = k;
                dx = ex;
                dz = ez;
                dist = el;
                holdable = true;
                break;
            }
            if (k == i) {
                dx = ex;
                dz = ez;
                dist = el;
            }
        }
        Node n = p.getNode(target);
        double hx = 0, hz = 0;
        if (dist > 1e-3) {
            double cross = ux * dz - uz * dx, along = ux * dx + uz * dz;
            double wx, wz;
            if (holdable) {
                double g = along + Math.sqrt(s * s - cross * cross);
                wx = g * dx - ux;
                wz = g * dz - uz;
            } else {
                // can't hold any: swim straight across the current toward the side where the plan leaves the water,
                // and let the current carry her; the game's lift takes her over the bank wherever she touches it
                double sx = dx, sz = dz;
                for (int k = i; k < p.getNodeCount(); k++) {
                    if (!p.water(k)) {
                        Node out = p.getNode(k);
                        sx = out.x + 0.5 - maid.getX();
                        sz = out.z + 0.5 - maid.getZ();
                        break;
                    }
                }
                double ul = Math.sqrt(ux * ux + uz * uz);
                if (ul > 1e-6) {
                    double px = -uz / ul, pz = ux / ul;
                    if (px * sx + pz * sz < 0) {
                        px = -px;
                        pz = -pz;
                    }
                    wx = px;
                    wz = pz;
                } else {
                    wx = dx;
                    wz = dz;
                }
            }
            double wl = Math.sqrt(wx * wx + wz * wz);
            if (wl > 1e-6) {
                hx = wx / wl;
                hz = wz / wl;
            }
            float yaw = (float) (Mth.atan2(hz, hx) * (180.0 / Math.PI)) - 90.0F;
            maid.setYRot(yaw);
            maid.yBodyRot = yaw;
            maid.yHeadRot = yaw;
        }
        // up and down: float at the surface on a surface step, keep low under water, rise to climb out
        boolean out = p.move(target) == Planner.Move.OUT_OF_WATER || !p.water(target);
        double ty = out ? p.feet(target) + 0.2 : (j(p, target) ? n.y + 0.1 : n.y + 0.55);
        double yOld = maid.getY();
        Vec3 v = maid.getDeltaMovement();
        double a = s * (1 - DRAG); // she moves by (v + a) each tick and v settles at a * DRAG / (1 - DRAG): so she moves s a tick
        double vy = v.y + Mth.clamp((ty - yOld) * 0.08, -0.04, 0.05);
        maid.setDeltaMovement(v.x + a * hx, vy, v.z + a * hz);
        maid.move(MoverType.SELF, maid.getDeltaMovement());
        Vec3 after = maid.getDeltaMovement().multiply(DRAG, 0.8, DRAG);
        maid.setDeltaMovement(after);
        // the game's lift over an edge she swims into, with room above it: when she's making for the bank or up, not
        // when she's diving under something
        if ((out || ty > yOld) && maid.horizontalCollision && maid.isFree(after.x, after.y + 0.6 - maid.getY() + yOld, after.z)) {
            maid.setDeltaMovement(after.x, 0.3, after.z);
        }
        maid.calculateEntityAnimation(false);
    }

    /** Whether the step is under water (her head under), from the plan's point of view: deep water, not the surface. */
    private boolean j(BrainPath p, int i) {
        Node n = p.getNode(i);
        return maid.level().getFluidState(new BlockPos(n.x, n.y + 1, n.z)).isSource() || maid.level().isWaterAt(new BlockPos(n.x, n.y + 1, n.z));
    }

    @Override
    public boolean moveTo(@Nullable Path p, double speed) {
        if (locked && !(p instanceof BrainPath)) return false;
        if (!(p instanceof BrainPath)) {
            setSwimming(false);
            return super.moveTo(p, speed);
        }
        if (p != path) {
            BrainPath bp = (BrainPath) p;
            if (!bp.goals.isEmpty()) { // 0.17.6: what it's for becomes hers only now (createPath may be a check)
                targets = bp.goals;
                accuracy = bp.accuracy;
                targetPos = bp.getTarget();
                scope = bp.scope;
                replans = 0;
                if (bp.wantsFull) schedule(bp.scope, bp.goals, bp.accuracy, bp.about);
            }
            Speeds sp = speeds(scope, speed);
            swimBps = sp.swim();
            currentFactor = sp.currentFactor();
            reachedAt = tick;
            stuck = 0;
            if (p.getNextNodeIndex() == 0 && p.getNodeCount() > 1) p.advance(); // the first step is where she is
        }
        return super.moveTo(p, speed);
    }

    // --- the takeover ---------------------------------------------------------------------------------------------------

    /** Whether her own pathfinder is on (the setting; off while the config isn't loaded). */
    public static boolean on() {
        try {
            return MaidBrainConfig.PATH.get();
        } catch (IllegalStateException e) {
            return false;
        }
    }

    private static boolean setting(net.neoforged.neoforge.common.ModConfigSpec.BooleanValue v) {
        try {
            return v.get();
        } catch (IllegalStateException e) {
            return false;
        }
    }

    /**
     * Whose walk she's asked for now: an errand of Maid Brain's (getting to safety and sitting back down are errands too),
     * her master as the walk target, or TLM's (also in a routine's Work as step, where TLM's task walks her).
     */
    public Scope scope() {
        if (Errands.busy(maid) && !local.maidbrain.routines.WorkAs.working(maid)) return Scope.OWN; // 0.17.0: Work as walks are TLM's task's
        var target = maid.getBrain().getMemory(MemoryModuleType.WALK_TARGET);
        if (target.isPresent() && target.get().getTarget() instanceof EntityTracker t && t.getEntity() == maid.getOwner()) return Scope.FOLLOW;
        return Scope.TASKS;
    }

    /** Whether Maid Brain's search plans this request (else TLM's pathfinder does). */
    private boolean ours(Scope sc, Set<BlockPos> goals) {
        return notOurs(sc, goals) == null;
    }

    /** 0.25.2: why TLM's pathfinder plans this request and Maid Brain's doesn't (for {@code path stats}), or null. */
    @Nullable
    private String notOurs(Scope sc, Set<BlockPos> goals) {
        if (!on() || !(level instanceof ServerLevel)) return "her own pathfinder off";
        boolean wanted = switch (sc) {
            case OWN -> setting(MaidBrainConfig.PATH_OWN);
            case FOLLOW -> setting(MaidBrainConfig.PATH_FOLLOW);
            case TASKS -> setting(MaidBrainConfig.PATH_TASKS);
        };
        if (!wanted) return "this kind of walk off in the settings";
        if (Ships.on(maid)) return "she's on a ship";
        for (BlockPos g : goals) if (Ships.in(level, g)) return "the way's end on a ship";
        return null;
    }

    /** Her speeds for a scope at a speed modifier: her own walks swim faster (the {@code swimBoost} setting). */
    Speeds speeds(Scope sc, double modifier) {
        double attribute = maid.getAttributeValue(Attributes.MOVEMENT_SPEED);
        Speeds sp = Speeds.of(attribute, modifier, maid.getHealth(), maid.getMaxAirSupply());
        if (sc == Scope.OWN) {
            double boost = 1.3;
            try {
                boost = MaidBrainConfig.PATH_SWIM_BOOST.get();
            } catch (IllegalStateException ignored) {
            }
            sp = sp.withSwim(sp.swim() * boost);
        }
        return sp;
    }

    private double askedSpeed() {
        return maid.getBrain().getMemory(MemoryModuleType.WALK_TARGET).map(w -> (double) w.getSpeedModifier()).orElse(0.6);
    }

    @Nullable
    @Override
    protected Path createPath(Set<BlockPos> goals, int regionOffset, boolean offsetUpward, int acc, float followRange) {
        Scope sc = scope();
        String not = notOurs(sc, goals);
        if (not != null) {
            PathTrace.fallback(maid, sc, not, goals, acc);
            tlmPlanned(sc, goals);
            return super.createPath(goals, regionOffset, offsetUpward, acc, followRange);
        }
        if (goals.isEmpty() || maid.getY() < level.getMinBuildHeight() || !canUpdatePath()) return null;
        if (path instanceof BrainPath bp && !bp.isDone() && targetPos != null && goals.contains(targetPos) && acc == accuracy) {
            boolean mine = sc == Scope.OWN && PathTrace.errandWalk(maid, goals); // 0.24.4: the path she's on, for her errand's walk
            if (mine) bp.counted = countOnce(bp.counted, bp.plan, bp.searchedAt);
            local.maidbrain.outcomes.Outcomes.asked(maid, mine ? "reused" : "reused, " + notMine(sc));
            return path;
        }
        String about = sc == Scope.OWN ? PathTrace.about(maid, goals, acc) : "";
        Planner.Plan plan = instant(sc, goals, acc, about);
        if (plan.steps().isEmpty()) {
            PathTrace.fallback(maid, sc, plan.why(), goals, acc);
            tlmPlanned(sc, goals);
            return super.createPath(goals, regionOffset, offsetUpward, acc, followRange);
        }
        boolean wantsFull = false;
        if (!plan.reached()) {
            if (plan.why().startsWith("step budget") || plan.why().startsWith("time")) {
                wantsFull = true; // the worker searches on once she follows it (0.17.6: not for a check)
            } else {
                Path tlm = super.createPath(goals, regionOffset, offsetUpward, acc, followRange);
                if (tlm != null && tlm.canReach()) {
                    PathTrace.fallback(maid, sc, "TLM's found a way hers didn't (" + plan.why() + ")", goals, acc);
                    tlmPlanned(sc, goals);
                    return tlm;
                }
            }
        }
        BrainPath p = new BrainPath(plan, goalOf(goals, plan));
        p.searchedAt = level.getGameTime();
        if (sc == Scope.OWN && PathTrace.errandWalk(maid, goals)) p.counted = local.maidbrain.outcomes.Outcomes.actId(maid);
        p.goals = goals;
        p.accuracy = acc;
        p.scope = sc;
        p.wantsFull = wantsFull;
        p.about = about;
        return p;
    }

    @Nullable
    @Override
    public BlockPos getTargetPos() {
        return path instanceof BrainPath ? targetPos : super.getTargetPos();
    }

    @Override
    public boolean isStuck() {
        return path instanceof BrainPath ? replans >= 3 : super.isStuck();
    }

    /** The goal the plan reached, or the first one. */
    private static BlockPos goalOf(Set<BlockPos> goals, Planner.Plan plan) {
        if (plan.reached() && !plan.steps().isEmpty()) {
            Planner.Step last = plan.steps().get(plan.steps().size() - 1);
            BlockPos best = null;
            int bd = Integer.MAX_VALUE;
            for (BlockPos g : goals) {
                int d = Math.abs(g.getX() - last.x()) + Math.abs(g.getY() - last.y()) + Math.abs(g.getZ() - last.z());
                if (d < bd) {
                    bd = d;
                    best = g;
                }
            }
            return best;
        }
        return goals.iterator().next();
    }

    /**
     * 0.24.3: her errand's walk planned by TLM's pathfinder (a ship on the way or at the goal, her own pathfinder off, or a
     * way only TLM's found): the outcome log's step line counts it (`path.tlm`), so a walk with no expected ticks says why.
     * In play a walk home had none and no plan of hers (the user's test); the self-test's walk home has both.
     */
    private void tlmPlanned(Scope sc, Set<BlockPos> goals) {
        boolean mine = sc == Scope.OWN && PathTrace.errandWalk(maid, goals);
        if (mine) local.maidbrain.outcomes.Outcomes.plannedByTlm(maid);
        local.maidbrain.outcomes.Outcomes.asked(maid, mine ? "TLM's" : "TLM's, " + notMine(sc));
    }

    /**
     * 0.24.4: counts a plan for her errand's walk in the outcome log's action under way, unless it was counted there
     * already; the action's id it was counted for.
     */
    @Nullable
    private String countOnce(@Nullable String counted, Planner.Plan plan, long searchedAt) {
        String act = local.maidbrain.outcomes.Outcomes.actId(maid);
        if (act == null || act.equals(counted)) return counted;
        local.maidbrain.outcomes.Outcomes.planned(maid, plan, searchedAt);
        return act;
    }

    /** Why a request isn't her errand's walk, for the outcome log's diagnosis. */
    private String notMine(Scope sc) {
        if (sc != Scope.OWN) return "scope " + sc.name().toLowerCase();
        var wt = maid.getBrain().getMemory(MemoryModuleType.WALK_TARGET).orElse(null);
        if (wt == null) return "no walk target";
        return Errands.isErrandWalk(maid, wt) ? "another spot than her walk target" : "a walk target not her errand's";
    }

    /**
     * 0.24.5: where her own walks to a block plan to. The game's ground navigation moves a target in a solid block up to
     * the first free block above it, and one in the air down to the block above the ground: where the game's pathfinder
     * stands a mob on that block. Her search stands her feet in the block itself when its top is lower than a full
     * block (a chest, a slab, farmland, a bed), so the block above one was a goal she could never reach. Each time Skadi
     * went to her storage room's chest, her pathfinder spent an instant search of about 1,900 steps and a full one of
     * about 1,300 on "no way to the goal", and the same on her walk home to a spot set in a block (the user's Mind
     * trace, found by Planner, 2026-12-01). For her errands (and getting to safety, sitting back down) she now plans to
     * where she stands on it in her search's terms, and to a block she uses from beside it (a container, anything with a
     * block entity, a door, a gate, a trapdoor) also from beside it, a block higher or lower too: a chest under a shelf
     * is reached from its side. Going back to sit where she sat, only the spot itself. Following her master and her
     * pathfinder switched off keep the game's way.
     * <p>
     * 0.25.3: TLM's tasks' walks too, where she stands on the block only (not from beside it, which would move where
     * TLM's tasks stand). TLM's Farm task walks to the Farmland under a crop; the game moved that goal up into the crop,
     * where her search never stands her, so each such walk was a search with no way to the goal and then TLM's
     * pathfinder: 10 of about 120 walks in the user's 14 minutes of play on 0.25.2, all of them these (`path stats`).
     */
    @Nullable
    @Override
    public Path createPath(BlockPos pos, int accuracy) {
        if (on() && level instanceof ServerLevel && level.isLoaded(pos)) {
            Scope sc = scope();
            if (sc != Scope.FOLLOW) {
                Set<BlockPos> goals = goalsFor(pos, sc == Scope.OWN);
                if (goals != null && !goals.isEmpty() && ours(sc, goals)) return createPath(goals, accuracy);
            }
        }
        return super.createPath(pos, accuracy);
    }

    /** 0.24.5: her goals for a walk to this block; null where the game's own goal is one she can reach. */
    @Nullable
    Set<BlockPos> goalsFor(BlockPos pos) {
        return goalsFor(pos, true);
    }

    /** ... {@code beside}: also from beside a block she uses from there (her own walks; 0.25.3: not TLM's tasks'). */
    @Nullable
    @SuppressWarnings("deprecation") // isSolid: the game's own rule for this, kept the same
    Set<BlockPos> goalsFor(BlockPos pos, boolean beside) {
        BlockState st = level.getBlockState(pos);
        Set<BlockPos> out = new java.util.LinkedHashSet<>();
        if (st.isAir()) { // the game's way: down to the ground, then the block above it
            BlockPos g = pos.below();
            while (g.getY() > level.getMinBuildHeight() && level.isLoaded(g) && level.getBlockState(g).isAir()) g = g.below();
            if (!level.isLoaded(g) || level.getBlockState(g).isAir() || !g.equals(standOn(g))) return null; // on a full block: the same
            out.add(g);
            return out;
        }
        if (!st.isSolid()) return null; // the game keeps it as it is
        BlockPos top = pos; // the game's way: up to the first free block above
        while (top.getY() < level.getMaxBuildHeight() - 1 && level.isLoaded(top.above()) && level.getBlockState(top.above()).isSolid()) top = top.above();
        BlockPos on = standOn(top);
        if (on != null) out.add(on);
        local.maidbrain.world.Errand e = Errands.get(maid);
        boolean sitBack = e != null && e.step() != null && e.step().type() == local.maidbrain.world.Errand.Type.SIT;
        if (beside && !sitBack && usedFromBeside(pos, st)) out.addAll(beside(pos));
        return out;
    }

    /**
     * 0.24.5: where her feet are when she stands on this block, in her search's terms (see {@link Judge#floor}): in it
     * when its top is lower than a full block, on the block above a full one; null when its middle has nothing to stand on.
     */
    @Nullable
    BlockPos standOn(BlockPos b) {
        Shape s = Shape.of(level.getBlockState(b), level, b);
        if (s.centerEmpty()) return null;
        if (s.cMax < 0.999F) return s.cMin <= 0.01F ? b : null;
        return b.above();
    }

    /** 0.24.5: a block she goes to in order to use it, from beside it: a container or anything with a block entity, a door, a gate, a trapdoor. */
    private boolean usedFromBeside(BlockPos pos, BlockState st) {
        return level.getBlockEntity(pos) != null || st.getBlock() instanceof net.minecraft.world.level.block.DoorBlock
                || st.getBlock() instanceof net.minecraft.world.level.block.FenceGateBlock || st.getBlock() instanceof net.minecraft.world.level.block.TrapDoorBlock;
    }

    /**
     * 0.24.5: where she might stand beside a block, at its height, one higher or one lower (a chest on a shelf, one sunk
     * into the floor): no full block where her feet or her head would be. Her search finds which she can reach.
     */
    Set<BlockPos> beside(BlockPos pos) {
        Set<BlockPos> out = new java.util.LinkedHashSet<>();
        for (int dy : new int[]{0, -1, 1}) {
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos c = pos.relative(d).offset(0, dy, 0);
                if (level.isLoaded(c) && level.isLoaded(c.above()) && !full(c) && !full(c.above())) out.add(c);
            }
        }
        return out;
    }

    private boolean full(BlockPos p) {
        return level.getBlockState(p).isCollisionShapeFullBlock(level, p);
    }

    /** An instant search on the live world, kept for a second per start and goal. */
    private Planner.Plan instant(Scope sc, Set<BlockPos> goals, int acc, String about) {
        BlockPos start = maid.blockPosition();
        long key = start.asLong() * 31 + goals.hashCode() * 17L + acc * 7L + sc.ordinal();
        Cached c = cache.get(key);
        if (c != null && tick - c.tick <= CACHE_TICKS) {
            boolean mine = sc == Scope.OWN && PathTrace.errandWalk(maid, goals);
            if (mine) c.counted = countOnce(c.counted, c.plan, c.at);
            local.maidbrain.outcomes.Outcomes.asked(maid, mine ? "cached" : "cached, " + notMine(sc));
            return c.plan;
        }
        int budget = 2000;
        long nanos = 5_000_000L;
        try {
            budget = MaidBrainConfig.PATH_INSTANT.get();
            nanos = MaidBrainConfig.PATH_INSTANT_MS.get() * 1_000_000L;
        } catch (IllegalStateException ignored) {
        }
        Judge j = new Judge(new LiveTerrain(level, maid), Traits.of(maid, sc == Scope.TASKS));
        Planner.Plan plan = new Planner(j).record(recordSearch).search(new Planner.Request(start, List.copyOf(goals), acc, speeds(sc, askedSpeed()), budget, 1.0, nanos));
        Cached made = new Cached(plan, tick, level.getGameTime());
        cache.put(key, made);
        PathTrace.planned(maid, plan, sc, about);
        boolean mine = sc == Scope.OWN && PathTrace.errandWalk(maid, goals);
        if (mine) made.counted = countOnce(null, plan, made.at); // 0.24.0
        local.maidbrain.outcomes.Outcomes.asked(maid, mine ? "planned" : "planned, " + notMine(sc));
        return plan;
    }

    /** A full search on the worker thread, on a copy of the chunks between her and the goals. */
    private void schedule(Scope sc, Set<BlockPos> goals, int acc, String about) {
        if (pending != null && !pending.isDone() && goals.equals(pendingTargets)) return;
        if (pending != null) pending.cancel(true);
        BlockPos start = maid.blockPosition();
        int minX = start.getX(), maxX = minX, minY = start.getY(), maxY = minY, minZ = start.getZ(), maxZ = minZ;
        for (BlockPos g : goals) {
            minX = Math.min(minX, g.getX());
            maxX = Math.max(maxX, g.getX());
            minY = Math.min(minY, g.getY());
            maxY = Math.max(maxY, g.getY());
            minZ = Math.min(minZ, g.getZ());
            maxZ = Math.max(maxZ, g.getZ());
        }
        int dist = Math.max(maxX - minX, maxZ - minZ);
        int margin = Math.max(16, Math.min(48, dist / 2));
        minX = Math.max(start.getX() - REACH_LIMIT, minX - margin);
        maxX = Math.min(start.getX() + REACH_LIMIT, maxX + margin);
        minZ = Math.max(start.getZ() - REACH_LIMIT, minZ - margin);
        maxZ = Math.min(start.getZ() + REACH_LIMIT, maxZ + margin);
        SnapshotTerrain copy = SnapshotTerrain.copy((ServerLevel) level, maid, minX, minY - 16, minZ, maxX, maxY + 16, maxZ);
        Traits tr = Traits.of(maid, sc == Scope.TASKS);
        int budget = 40000;
        try {
            budget = MaidBrainConfig.PATH_NODES.get();
        } catch (IllegalStateException ignored) {
        }
        Planner.Request req = new Planner.Request(start, List.copyOf(goals), acc, speeds(sc, askedSpeed()), budget, dist > 64 ? 1.2 : 1.0, 2_000_000_000L);
        pendingTargets = goals;
        pendingAccuracy = acc;
        pendingAt = level.getGameTime();
        pendingErrand = sc == Scope.OWN && PathTrace.errandWalk(maid, goals);
        Scope sc0 = sc;
        long copyNanos = copy.copyNanos;
        boolean rec = recordSearch;
        pending = WORKER.submit(() -> {
            Planner.Plan plan = new Planner(new Judge(copy, tr)).record(rec).search(req);
            PathTrace.worker(maid, plan, sc0, copyNanos, about);
            return plan;
        });
    }

    /** The worker's answer, if it came: its path replaces hers where she is, if it's for the same goal and better. */
    private void collect() {
        if (pending == null || !pending.isDone()) return;
        Planner.Plan full;
        try {
            full = pending.get();
        } catch (Exception e) {
            full = null;
            LOG.warn("Maid Brain: a search on the worker thread failed", e);
        }
        pending = null;
        if (full == null || full.steps().isEmpty() || !(path instanceof BrainPath cur) || cur.isDone()) return;
        if (!pendingTargets.equals(targets) || pendingAccuracy != accuracy) return;
        if (!full.reached() && full.steps().size() <= cur.getNodeCount()) return;
        BrainPath np = new BrainPath(full, goalOf(targets, full));
        np.goals = targets;
        np.accuracy = accuracy;
        np.scope = scope;
        np.about = cur.about;
        int best = 1;
        double bd = Double.MAX_VALUE;
        Vec3 pos = maid.position();
        for (int k = 1; k < Math.min(np.getNodeCount(), 60); k++) {
            double d = horizontal(np, k, pos) + Math.abs(pos.y - np.feet(k));
            if (d < bd) {
                bd = d;
                best = k;
            }
        }
        np.setNextNodeIndex(best);
        targetPos = np.getTarget();
        double sp = speedModifier;
        super.moveTo(np, sp);
        reachedAt = tick;
        stuck = 0;
        if (pendingErrand) local.maidbrain.outcomes.Outcomes.planned(maid, full, pendingAt); // 0.24.0
    }

    /** Plans again from where she is to the same goal; after three that didn't get her on, she gives up (stops). */
    private void replan(String why) {
        if (targets.isEmpty()) return;
        if (++replans > 3) {
            PathTrace.gaveUp(maid, why);
            super.stop();
            setSwimming(false);
            return;
        }
        cache.clear();
        String about = path instanceof BrainPath cur ? cur.about : "";
        Planner.Plan plan = instant(scope, targets, accuracy, about);
        if (plan.steps().size() < 2) return;
        if (!plan.reached() && (plan.why().startsWith("step budget") || plan.why().startsWith("time"))) schedule(scope, targets, accuracy, about);
        BrainPath np = new BrainPath(plan, goalOf(targets, plan));
        np.goals = targets;
        np.accuracy = accuracy;
        np.scope = scope;
        np.about = about;
        np.advance();
        double sp = speedModifier;
        int keep = replans;
        super.moveTo(np, sp);
        replans = keep;
        reachedAt = tick;
        stuck = 0;
        PathTrace.replanned(maid, why);
    }

    /** Whether the next steps are still where she can be (after a block changed near her path). */
    private boolean stillGood(BrainPath p) {
        Judge j = new Judge(new LiveTerrain(level, maid), Traits.of(maid, scope == Scope.TASKS));
        for (int k = p.getNextNodeIndex(); k < Math.min(p.getNodeCount(), p.getNextNodeIndex() + 8); k++) {
            Node n = p.getNode(k);
            if (p.water(k)) {
                if (!j.water(n.x, n.y, n.z)) return false;
            } else if (p.move(k) == Planner.Move.CLIMB_UP || p.move(k) == Planner.Move.CLIMB_DOWN) {
                if (!j.ladder(n.x, n.y, n.z) && Double.isNaN(j.floor(n.x, n.y, n.z))) return false;
            } else if (Double.isNaN(j.floor(n.x, n.y, n.z))) {
                return false;
            }
        }
        return true;
    }

    /**
     * The server's notice that a block changed near her path (also a door opening for her). The game's own answer is a
     * new path from TLM's pathfinder, assigned without {@code moveTo}; with a plan of Maid Brain's she keeps it and the
     * change is noted for the takeover, which plans again with its own search when it matters.
     */
    @Override
    public void recomputePath() {
        if (path instanceof BrainPath) {
            blockChanged = true;
            return;
        }
        super.recomputePath();
    }

    /** Whether a block changed near her path since the last call (and clears it). */
    public boolean takeBlockChanged() {
        boolean b = blockChanged;
        blockChanged = false;
        return b;
    }

    /** For the self-test: while locked, other callers can't replace or stop the plan she follows. */
    public void lock(boolean on) {
        locked = on;
    }
}
