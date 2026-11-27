package local.maidbrain.senses;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * The look of where she is (0.19.0, seeing blocks phase 2): a few coarse lines from her eyes, all round, up and at the
 * ground ahead, in words: "indoors, a small room (about 4 by 5 blocks, ceiling 3 up), windows to the north, a doorway
 * to the east", "a cave, rock all round, open to the west", "outdoors, open ground, water to the east, a drop to the
 * north". About 40 lines and a couple of hundred block reads: on a look round, an errand's arrival, and her context
 * (kept a few seconds while she stays put).
 * <p>
 * Walls are what stops a line (solid blocks); a window is where a line that stops at the wall goes on when it only
 * looks (glass has no look to stop it: {@link ClipContext.Block#VISUAL}). Natural walls (stone, dirt, sand, ores...)
 * make a cave of a room.
 */
public final class PlaceLook {
    private PlaceLook() {}

    /** Directions all round (16), north first, clockwise. */
    static final int DIRS = 16;
    /** How far the lines all round go. */
    static final double REACH = 24;
    /** Nearer than this a wall closes her in. */
    static final double CLOSE = 12;
    static final String[] EIGHT = {"north", "north-east", "east", "south-east", "south", "south-west", "west", "north-west"};

    /** What the lines found, kept for the self-test as well as the words. */
    public record Look(String words, boolean covered, boolean sky, double ceiling, double[] walls, boolean[] window, boolean[] natural,
                       Set<String> water, Set<String> drops, int light) {}

    private record Kept(Vec3 at, long time, Look look) {}

    private static final Map<EntityMaid, Kept> KEPT = new WeakHashMap<>();

    /** Her context: the look kept while she's within 2 blocks and it's under 5 seconds old. */
    public static Look cached(EntityMaid maid) {
        Kept k = KEPT.get(maid);
        long now = maid.level().getGameTime();
        if (k != null && now - k.time() < 100 && k.at().distanceToSqr(maid.position()) < 4) return k.look();
        Look l = of(maid);
        KEPT.put(maid, new Kept(maid.position(), now, l));
        return l;
    }

    public static Look of(EntityMaid maid) {
        Level level = maid.level();
        Vec3 eye = maid.getEyePosition();
        int light = level.getMaxLocalRawBrightness(BlockPos.containing(eye));
        if (maid.isUnderWater()) {
            return new Look("underwater" + lightWords(maid, light), false, false, 0, new double[DIRS], new boolean[DIRS], new boolean[DIRS],
                    Set.of(), Set.of(), light);
        }
        // up: straight and four slanting
        boolean sky = level.canSeeSky(BlockPos.containing(eye).above());
        BlockHitResult up = clip(level, maid, eye, eye.add(0, REACH, 0), ClipContext.Block.COLLIDER);
        double ceiling = up.getType() == HitResult.Type.MISS ? -1 : up.getLocation().y - maid.getY();
        int naturalHits = 0, hits = 0;
        if (ceiling >= 0) {
            hits++;
            if (natural(level.getBlockState(up.getBlockPos()))) naturalHits++;
        }
        int slants = 0;
        for (int i = 0; i < 4; i++) {
            double a = Math.PI / 2 * i;
            Vec3 to = eye.add(Math.sin(a) * 12, 12, -Math.cos(a) * 12);
            BlockHitResult h = clip(level, maid, eye, to, ClipContext.Block.COLLIDER);
            if (h.getType() != HitResult.Type.MISS) slants++;
        }
        boolean covered = ceiling >= 0 && ceiling <= CLOSE && slants >= 3;
        // all round, at eye height
        double[] walls = new double[DIRS];
        boolean[] window = new boolean[DIRS], nat = new boolean[DIRS], leaves = new boolean[DIRS];
        for (int i = 0; i < DIRS; i++) {
            Vec3 d = dir(i);
            BlockHitResult h = clip(level, maid, eye, eye.add(d.scale(REACH)), ClipContext.Block.COLLIDER);
            if (h.getType() == HitResult.Type.MISS) {
                walls[i] = REACH;
                continue;
            }
            walls[i] = h.getLocation().distanceTo(eye);
            BlockState st = level.getBlockState(h.getBlockPos());
            hits++;
            if (natural(st)) {
                nat[i] = true;
                naturalHits++;
            }
            leaves[i] = st.is(BlockTags.LEAVES) || st.is(BlockTags.LOGS);
            BlockHitResult v = clip(level, maid, eye, eye.add(d.scale(REACH)), ClipContext.Block.VISUAL);
            window[i] = v.getType() == HitResult.Type.MISS || v.getLocation().distanceTo(eye) > walls[i] + 0.75;
        }
        // the ground ahead: a drop, water or lava, in eight directions (where no wall is in the way)
        Set<String> water = new LinkedHashSet<>(), lava = new LinkedHashSet<>(), drops = new LinkedHashSet<>();
        BlockPos feet = maid.blockPosition();
        for (int i = 0; i < DIRS; i += 2) {
            Vec3 d = dir(i);
            for (int dist : new int[]{2, 4, 6}) {
                if (walls[i] < dist + 0.5) break;
                BlockPos col = BlockPos.containing(feet.getX() + 0.5 + d.x * dist, feet.getY(), feet.getZ() + 0.5 + d.z * dist);
                String g = ground(level, col);
                if (g.equals("drop")) drops.add(EIGHT[i / 2]);
                else if (g.equals("water")) water.add(EIGHT[i / 2]);
                else if (g.equals("lava")) lava.add(EIGHT[i / 2]);
                if (!g.equals("ground")) break;
            }
        }
        int closed = 0, enclosed = 0, leafy = 0;
        for (int i = 0; i < DIRS; i++) {
            if (walls[i] < CLOSE) closed++;
            if (walls[i] < REACH) enclosed++;
            if (leaves[i]) leafy++;
        }
        boolean cave = hits > 0 && naturalHits * 10 >= hits * 6;
        List<String> parts = new ArrayList<>();
        if (covered && enclosed >= 12) {
            double w = walls[4] + walls[12], dpt = walls[0] + walls[8]; // east-west, north-south
            String size = Math.max(w, dpt) < 7 ? "small" : Math.max(w, dpt) < 16 ? "" : "large";
            if (cave) parts.add((size.isEmpty() ? "a cave" : "a " + size + " cave") + ", rock all round");
            else parts.add("indoors, " + (size.isEmpty() ? "a room" : "a " + size + " room") + " (about " + Math.round(w) + " by " + Math.round(dpt)
                    + " blocks, " + (ceiling <= 6 ? "ceiling " + Math.max(2, Math.round(ceiling)) + " up" : "a high ceiling") + ")");
            List<String> wins = names(window, walls, true);
            if (!wins.isEmpty() && !cave) parts.add((wins.size() == 1 ? "a window to the " : "windows to the ") + and(wins));
            List<String> open = openings(walls);
            parts.addAll(open);
        } else if (covered) {
            parts.add(cave ? "under an overhang of rock" : "under a roof, open at the sides");
        } else if (closed >= 12) {
            parts.add(cave ? "between rock walls, open to the sky" : "inside walls, open to the sky");
            parts.addAll(openings(walls));
        } else {
            parts.add(leafy >= 5 ? "outdoors, among trees" : closed <= 3 ? "outdoors, open ground" : "outdoors");
        }
        if (!water.isEmpty()) parts.add("water to the " + and(new ArrayList<>(water)));
        if (!lava.isEmpty()) parts.add("lava to the " + and(new ArrayList<>(lava)));
        if (!drops.isEmpty()) parts.add((drops.size() == 1 ? "a drop to the " : "drops to the ") + and(new ArrayList<>(drops)));
        String words = String.join(", ", parts) + lightWords(maid, light);
        return new Look(words, covered, sky, ceiling, walls, window, nat, water, drops, light);
    }

    /** "; dark" or "; dim" (nothing in good light, or with night vision). */
    static String lightWords(EntityMaid maid, int light) {
        if (maid.hasEffect(net.minecraft.world.effect.MobEffects.NIGHT_VISION)) return "";
        return light < 4 ? "; dark" : light < 8 ? "; dim" : "";
    }

    /**
     * Ways out in a closed place: where a line goes well past the walls (twice the middle distance to them, and 6 blocks
     * more at least), a narrow gap ("a doorway to the east") or a wide one ("open to the west").
     */
    static List<String> openings(double[] walls) {
        double[] sorted = walls.clone();
        java.util.Arrays.sort(sorted);
        double med = (sorted[DIRS / 2 - 1] + sorted[DIRS / 2]) / 2, past = Math.max(med * 2, med + 6);
        boolean[] open = new boolean[DIRS];
        for (int i = 0; i < DIRS; i++) open[i] = walls[i] > past;
        List<String> narrow = new ArrayList<>(), wide = new ArrayList<>();
        boolean[] done = new boolean[DIRS];
        for (int i = 0; i < DIRS; i++) {
            if (!open[i] || done[i]) continue;
            int run = 0;
            for (int j = i; open[Math.floorMod(j, DIRS)] && run < DIRS; j++, run++) done[Math.floorMod(j, DIRS)] = true;
            for (int j = i - 1; open[Math.floorMod(j, DIRS)] && run < DIRS; j--, run++) done[Math.floorMod(j, DIRS)] = true;
            String name = EIGHT[Math.floorMod(Math.round(i / 2f), 8)];
            if (run <= 1) narrow.add(name);
            else if (!wide.contains(name)) wide.add(name);
        }
        List<String> out = new ArrayList<>();
        if (!narrow.isEmpty()) out.add((narrow.size() == 1 ? "a doorway to the " : "doorways to the ") + and(dedupe(narrow)));
        if (!wide.isEmpty()) out.add("open to the " + and(dedupe(wide)));
        return out;
    }

    /** The eight-way names of the directions flagged (windows: only where a wall is near). */
    static List<String> names(boolean[] flag, double[] walls, boolean nearOnly) {
        List<String> out = new ArrayList<>();
        for (int i = 0; i < DIRS; i++) {
            if (!flag[i] || nearOnly && walls[i] >= CLOSE) continue;
            String n = EIGHT[Math.floorMod(Math.round(i / 2f), 8)];
            if (!out.contains(n)) out.add(n);
        }
        return out;
    }

    private static List<String> dedupe(List<String> l) {
        return new ArrayList<>(new LinkedHashSet<>(l));
    }

    /** "north", "north and east", "north, east and south". */
    static String and(List<String> l) {
        if (l.size() == 1) return l.getFirst();
        return String.join(", ", l.subList(0, l.size() - 1)) + " and " + l.getLast();
    }

    /** Direction {@code i} of {@value #DIRS}, north (−z) first, clockwise. */
    static Vec3 dir(int i) {
        double a = 2 * Math.PI * i / DIRS;
        return new Vec3(Math.sin(a), 0, -Math.cos(a));
    }

    /** What's under a column from her feet' height down: "ground", "water", "lava", or "drop" (nothing within 4). */
    static String ground(Level level, BlockPos col) {
        for (int dy = 0; dy >= -4; dy--) {
            BlockPos p = col.offset(0, dy, 0);
            BlockState st = level.getBlockState(p);
            if (st.getFluidState().is(FluidTags.WATER)) return "water";
            if (st.getFluidState().is(FluidTags.LAVA)) return "lava";
            if (dy < 0 && !st.getCollisionShape(level, p).isEmpty()) return "ground";
            if (dy == 0 && !st.getCollisionShape(level, p).isEmpty()) return "ground"; // a step up
        }
        return "drop";
    }

    /** Rock, earth, sand, ore, ice: the ground's own stuff, not built (terracotta and obsidian, which people build with too, aren't). */
    static boolean natural(BlockState st) {
        return st.is(BlockTags.BASE_STONE_OVERWORLD) || st.is(BlockTags.BASE_STONE_NETHER) || st.is(BlockTags.DIRT) || st.is(BlockTags.SAND)
                || st.is(Tags.Blocks.ORES) || st.is(Tags.Blocks.GRAVELS) || st.is(BlockTags.ICE) || st.is(BlockTags.SNOW)
                || st.is(net.minecraft.world.level.block.Blocks.CALCITE) || st.is(net.minecraft.world.level.block.Blocks.DRIPSTONE_BLOCK)
                || st.is(net.minecraft.world.level.block.Blocks.SMOOTH_BASALT);
    }

    private static BlockHitResult clip(Level level, EntityMaid maid, Vec3 from, Vec3 to, ClipContext.Block how) {
        return level.clip(new ClipContext(from, to, how, ClipContext.Fluid.NONE, maid));
    }
}
