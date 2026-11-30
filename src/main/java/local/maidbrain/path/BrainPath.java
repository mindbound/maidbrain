package local.maidbrain.path;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathType;

/**
 * A plan as the game's own {@link Path} (pathfinder design, section 1), so everything that reads her path keeps working:
 * the walk-target behaviour, 0.15.0's doors and TLM's door behaviour (they read the path memory), TLM's ladder check
 * (stacked nodes), the game's debug views. Each node is the block her feet are in; next to the nodes it keeps each step's
 * move, the height of her feet and the expected time (ticks since the start), for her movement and its progress watch.
 */
public final class BrainPath extends Path {
    final Planner.Move[] moves;
    final float[] feet;
    final float[] ticks;
    public final Planner.Plan plan;
    /**
     * What it's for (0.17.6), set by the navigation's {@code createPath}: her navigation takes it over when she follows the
     * path, not when the path is only asked for (a reachability check), and the full search on the worker thread starts
     * then too ({@code wantsFull}). {@code about} names the target and who asked, for her trace.
     */
    java.util.Set<BlockPos> goals = java.util.Set.of();
    int accuracy;
    MaidBrainNavigation.Scope scope = MaidBrainNavigation.Scope.TASKS;
    boolean wantsFull;
    String about = "";
    /** 0.24.4, the outcome log: when it was searched (game time), and the action it was counted for. */
    long searchedAt;
    @org.jetbrains.annotations.Nullable String counted;

    BrainPath(Planner.Plan plan, BlockPos target) {
        super(nodes(plan), target, plan.reached());
        this.plan = plan;
        int n = plan.steps().size();
        moves = new Planner.Move[n];
        feet = new float[n];
        ticks = new float[n];
        for (int i = 0; i < n; i++) {
            Planner.Step s = plan.steps().get(i);
            moves[i] = s.move();
            feet[i] = s.feet();
            ticks[i] = s.ticks();
        }
    }

    private static List<Node> nodes(Planner.Plan plan) {
        List<Node> l = new ArrayList<>(plan.steps().size());
        for (Planner.Step s : plan.steps()) {
            Node n = new Node(s.x(), s.y(), s.z());
            n.type = switch (s.move()) {
                case SWIM, INTO_WATER -> PathType.WATER;
                default -> PathType.WALKABLE;
            };
            l.add(n);
        }
        return l;
    }

    public Planner.Move move(int i) {
        return moves[i];
    }

    public float feet(int i) {
        return feet[i];
    }

    public float ticks(int i) {
        return ticks[i];
    }

    /** Whether her feet are meant to be in water at this step. */
    boolean water(int i) {
        return moves[i] == Planner.Move.SWIM || moves[i] == Planner.Move.INTO_WATER;
    }
}
