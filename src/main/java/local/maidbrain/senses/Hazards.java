package local.maidbrain.senses;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import local.maidbrain.MaidBrainConfig;
import local.maidbrain.report.ReportText;
import local.maidbrain.report.ReportTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * What could hurt someone, among the blocks she sees (0.19.0, seeing blocks phase 2): in her context ("hazards she's
 * seen nearby") and reported to her master as she sees it: fire or infection at or near one of her household's places,
 * an explosive armed or lit anywhere. A hearth fire (on netherrack, magma or anything else that burns forever) and a
 * campfire (a light, not fire) are no hazard.
 */
public final class Hazards {
    private Hazards() {}

    /** What a hazard is, most urgent first. */
    public enum What {
        FIRE("fire"), INFECTION("infection"), ARMED("armed explosive"), LAVA("lava"), THRUSTER("firing thruster"), SPAWNER("spawner"), OTHER("hazard");

        public final String words;

        What(String words) {
            this.words = words;
        }

        /** Reported as she sees it (the rest only in her context). */
        public boolean reported() {
            return this == FIRE || this == INFECTION || this == ARMED;
        }
    }

    /** Positions she saw new or changed in the glance under way, reported once it's done (so a fire is counted whole). */
    static final Map<EntityMaid, LongArrayList> PENDING = new WeakHashMap<>();
    /** Per maid, per hazard ("fire|the farm"), the game time it was last reported. */
    static final Map<UUID, Map<String, Long>> LAST = new HashMap<>();
    /** How long (ticks) after she last saw it a hazard is still in her context. */
    static final long CONTEXT_TICKS = 1200;
    /** How near her (blocks) a hazard must be for her context. */
    static final double CONTEXT_RANGE = 24;

    /** The hazard this block is (as she remembers it), or null. {@code level}: to tell a hearth fire (null: not checked). */
    @Nullable
    public static What of(@Nullable Level level, long p, Block b, String state, Noticeable.Kind kind) {
        return switch (kind) {
            case FIRE -> b instanceof BaseFireBlock ? (level != null && hearth(level, BlockPos.of(p)) ? null : What.FIRE)
                    : b instanceof LiquidBlock ? What.LAVA : What.OTHER;
            case INFECTION -> What.INFECTION;
            case EXPLOSIVE -> "armed".equals(BlockWords.state(kind, b, state)) || state.equals("lit=true") ? What.ARMED : null;
            case THRUSTER -> "firing".equals(BlockWords.state(kind, b, state)) ? What.THRUSTER : null;
            case SPAWNER -> What.SPAWNER;
            case HAZARD -> What.OTHER;
            default -> null;
        };
    }

    /** A fire that burns on something that burns forever (netherrack, magma...): a hearth, meant to be there. */
    public static boolean hearth(Level level, BlockPos fire) {
        BlockState below = level.getBlockState(fire.below());
        return below.is(BlockTags.INFINIBURN_OVERWORLD) || below.is(BlockTags.INFINIBURN_NETHER) || below.is(BlockTags.INFINIBURN_END);
    }

    /** She saw this block new or changed (BlockSight): the kinds that could be reported wait for the glance's end. */
    static void noticed(EntityMaid maid, long p, Noticeable.Kind kind) {
        if (kind != Noticeable.Kind.FIRE && kind != Noticeable.Kind.INFECTION && kind != Noticeable.Kind.EXPLOSIVE) return;
        PENDING.computeIfAbsent(maid, m -> new LongArrayList()).add(p);
    }

    /** Group of one hazard at one place, to report. */
    private static final class Found {
        What what;
        String place;
        BlockMemory.Entry entry;
        int count;
        double near = Double.MAX_VALUE;
        BlockPos nearest;
        Block block;
    }

    /** The glance is done: what she noticed that's worth reporting, reported (each hazard at each place once per cooldown). */
    static void flush(EntityMaid maid) {
        LongArrayList list = PENDING.remove(maid);
        if (list == null || list.isEmpty() || !reportsOn() || maid.getOwnerUUID() == null) return;
        Level level = maid.level();
        String dim = BlockMemory.dim(level);
        BlockMemory.Household home = BlockMemory.household(maid);
        Map<String, Found> found = new LinkedHashMap<>();
        Map<BlockMemory.Entry, Boolean> counted = new IdentityHashMap<>();
        for (int i = 0; i < list.size(); i++) {
            long p = list.getLong(i);
            BlockMemory.Entry e = BlockMemory.get(maid, dim, BlockPos.of(p));
            if (e == null) continue;
            What w = of(level, p, e.blockAt(p), e.stateAt(p), e.kind);
            if (w == null || !w.reported()) continue;
            int at = home.nearest(dim, p);
            if (at < 0 && w != What.ARMED) continue; // fire and infection: only at the household's places
            String place = at >= 0 ? home.names().get(at) : null;
            String key = w.name() + "|" + (place != null ? place : (BlockPos.getX(p) >> 3) + "," + (BlockPos.getY(p) >> 3) + "," + (BlockPos.getZ(p) >> 3));
            Found f = found.computeIfAbsent(key, k -> new Found());
            f.what = w;
            f.place = place;
            if (counted.put(e, Boolean.TRUE) == null) { // count an area's burning or infested blocks once
                f.entry = e;
                for (long q : e.positions()) if (of(level, q, e.blockAt(q), e.stateAt(q), e.kind) == w) f.count++;
            }
            double d = Math.sqrt(BlockPos.of(p).distToCenterSqr(maid.position()));
            if (d < f.near) {
                f.near = d;
                f.nearest = BlockPos.of(p);
                f.block = e.blockAt(p);
            }
        }
        for (Found f : found.values()) { // 0.21.5: an infection at a household place is a place of hers, until it's gone
            if (f.what == What.INFECTION && f.place != null && f.nearest != null) local.maidbrain.world.AutoPlaces.infection(maid, f.place, f.nearest);
        }
        long now = level.getGameTime();
        long cooldown = cooldown() * 20L;
        Map<String, Long> last = LAST.computeIfAbsent(maid.getUUID(), k -> new HashMap<>());
        for (Map.Entry<String, Found> en : found.entrySet()) {
            Long t = last.get(en.getKey());
            if (t != null && now - t < cooldown) continue;
            last.put(en.getKey(), now);
            Found f = en.getValue();
            String where = where(maid, f.nearest);
            Component text = switch (f.what) {
                case FIRE -> ReportText.tr("maidbrain.report.hazard_fire", f.place, blocks(f.count), where);
                case INFECTION -> ReportText.tr("maidbrain.report.hazard_infection", f.place, blocks(f.count), where);
                default -> ReportText.tr(f.place != null ? "maidbrain.report.hazard_armed_at" : "maidbrain.report.hazard_armed",
                        BlockWords.article(name(f.block)), where, f.place == null ? "" : f.place);
            };
            ReportTriggers.report(maid, "hazard", text);
        }
    }

    static String blocks(int n) {
        return n + (n == 1 ? " block" : " blocks");
    }

    /** "12 blocks north of her", "right by her". */
    static String where(EntityMaid maid, BlockPos p) {
        Vec3 at = Vec3.atCenterOf(p);
        String dir = Sight.direction(maid.position(), at);
        double d = Math.sqrt(p.distToCenterSqr(maid.position()));
        if (dir.startsWith("right here") || d < 1.5) return "right by her";
        String height = at.y - maid.getY() > 4 ? ", above her" : maid.getY() - at.y > 4 ? ", below her" : "";
        return BlockWords.dist(d, true) + " " + dir + " of her" + height;
    }

    static String name(Block b) {
        BlockKinds.Result r = BlockKinds.of(b);
        return r != null && r.name() != null ? r.name() : b.getName().getString();
    }

    static boolean reportsOn() {
        try {
            return MaidBrainConfig.REPORT_HAZARD.get();
        } catch (IllegalStateException e) {
            return true;
        }
    }

    static int cooldown() {
        try {
            return MaidBrainConfig.HAZARD_COOLDOWN.get();
        } catch (IllegalStateException e) {
            return 300;
        }
    }

    /**
     * Her context: the hazards she's seen in the last minute within {@value #CONTEXT_RANGE} blocks of where she is now,
     * most urgent and nearest first, at most four: "fire 6 blocks north (3 blocks burning); Powder Snow 3 blocks east".
     */
    public static String nearby(EntityMaid maid) {
        if (!maid.hasData(BlockMemory.DATA.get())) return "none";
        Level level = maid.level();
        String dim = BlockMemory.dim(level);
        long now = level.getGameTime();
        Vec3 from = maid.position();
        record Seen(What what, BlockMemory.Entry e, int count, BlockPos nearest, double dist) {}
        List<Seen> seen = new ArrayList<>();
        for (BlockMemory.Entry e : BlockMemory.of(maid).in(dim)) {
            if (now - e.last > CONTEXT_TICKS) continue;
            Map<What, int[]> counts = new java.util.EnumMap<>(What.class);
            Map<What, long[]> nearest = new java.util.EnumMap<>(What.class);
            for (long p : e.positions()) {
                double d = Math.sqrt(BlockPos.of(p).distToCenterSqr(from));
                if (d > CONTEXT_RANGE) continue;
                What w = of(level, p, e.blockAt(p), e.stateAt(p), e.kind);
                if (w == null) continue;
                counts.computeIfAbsent(w, k -> new int[1])[0]++;
                long[] n = nearest.get(w);
                if (n == null || d < Double.longBitsToDouble(n[1])) nearest.put(w, new long[]{p, Double.doubleToLongBits(d)});
            }
            counts.forEach((w, c) -> {
                long[] n = nearest.get(w);
                seen.add(new Seen(w, e, c[0], BlockPos.of(n[0]), Double.longBitsToDouble(n[1])));
            });
        }
        if (seen.isEmpty()) return "none";
        seen.sort(Comparator.comparingInt((Seen s) -> s.what().ordinal()).thenComparingDouble(Seen::dist));
        List<String> parts = new ArrayList<>();
        for (Seen s : seen.subList(0, Math.min(4, seen.size()))) {
            String where = where(maid, s.nearest()).replace(" of her", "").replace("right by her", "right by her");
            String what = switch (s.what()) {
                case FIRE -> "fire " + where + " (" + blocks(s.count()) + " burning)";
                case INFECTION -> "infection " + where + " (" + blocks(s.count()) + ")";
                case LAVA -> "lava " + where;
                case ARMED -> BlockWords.article("armed " + name(s.e().blockAt(s.nearest().asLong()))) + " " + where;
                case THRUSTER -> BlockWords.article("firing " + name(s.e().blockAt(s.nearest().asLong()))) + " " + where;
                case SPAWNER -> BlockWords.article(name(s.e().blockAt(s.nearest().asLong()))) + " " + where;
                case OTHER -> name(s.e().blockAt(s.nearest().asLong())) + " " + where + (s.count() > 1 ? " (" + blocks(s.count()) + ")" : "");
            };
            parts.add(what);
        }
        if (seen.size() > 4) parts.add("and more");
        return String.join("; ", parts);
    }

    /** Tests: forget when hazards were last reported (and any waiting). */
    public static void reset() {
        LAST.clear();
        PENDING.clear();
    }
}
