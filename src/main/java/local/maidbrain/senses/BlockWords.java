package local.maidbrain.senses;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Blocks in her words (0.18.0): the state that matters ("open", "lit", "ripe"), and what a look round saw, grouped
 * ("a Chest 3 blocks east; a lit Furnace 5 blocks north; 12 Wheat Crops 6 to 9 blocks north, mostly ripe").
 */
public final class BlockWords {
    private BlockWords() {}

    /** Kinds she mentions first: what could hurt someone. */
    static final Set<Noticeable.Kind> HAZARDS = Set.of(Noticeable.Kind.FIRE, Noticeable.Kind.INFECTION, Noticeable.Kind.EXPLOSIVE,
            Noticeable.Kind.HAZARD, Noticeable.Kind.SPAWNER, Noticeable.Kind.THRUSTER);

    /**
     * The state in words ("open", "shut", "lit", "ripe", "taken"...), from "property=value" as her memory keeps it;
     * null when there's nothing to say. {@code block} gives a crop's last stage.
     */
    @Nullable
    public static String state(Noticeable.Kind kind, @Nullable Block block, String state) {
        int eq = state.indexOf('=');
        if (eq < 0) return null;
        String p = state.substring(0, eq), v = state.substring(eq + 1);
        boolean yes = v.equals("true");
        return switch (p) {
            case "open" -> yes ? "open" : kind == Noticeable.Kind.DOOR ? "shut" : null;
            case "lit" -> yes ? "lit" : kind == Noticeable.Kind.LIGHT ? "unlit" : kind == Noticeable.Kind.FIRE ? "out" : null;
            case "powered" -> kind == Noticeable.Kind.THRUSTER ? (yes ? "firing" : "idle") : kind == Noticeable.Kind.WARNING ? (yes ? "on" : null)
                    : kind == Noticeable.Kind.MACHINE || kind == Noticeable.Kind.LIGHT ? (yes ? "on" : "off") : null;
            case "active", "running", "firing" -> yes ? (kind == Noticeable.Kind.THRUSTER ? "firing" : "running") : null;
            case "occupied" -> yes ? "taken" : "free";
            case "age" -> ripeness(block, v);
            case "berries" -> yes ? "with berries" : null;
            case "has_book" -> yes ? "with a book" : null;
            case "has_record" -> yes ? "with a record" : null;
            case "unstable", "armed", "primed" -> yes ? "armed" : null;
            case "honey_level" -> v.equals("5") ? "honey ready" : null;
            case "level" -> block instanceof net.minecraft.world.level.block.ComposterBlock ? (v.equals("8") ? "ready to empty" : v.equals("0") ? "empty" : null)
                    : v.equals("0") ? "empty" : null;
            case "charges" -> v.equals("0") ? "uncharged" : v + (v.equals("1") ? " charge" : " charges");
            default -> null;
        };
    }

    /** "ripe", "growing", "just planted", by the crop's last stage. */
    @Nullable
    static String ripeness(@Nullable Block block, String v) {
        int age;
        try {
            age = Integer.parseInt(v);
        } catch (NumberFormatException e) {
            return null;
        }
        int max = maxAge(block);
        if (max > 0 && age >= max) return "ripe";
        return age == 0 ? "just planted" : "growing";
    }

    /** The last value of a block's {@code age} state (7 for wheat), or -1 when it has none. */
    public static int maxAge(@Nullable Block block) {
        if (block == null) return -1;
        Property<?> p = block.getStateDefinition().getProperty("age");
        return p instanceof IntegerProperty ip ? ip.getPossibleValues().stream().mapToInt(Integer::intValue).max().orElse(-1) : -1;
    }

    /** " (open)", or "" when there's nothing to say. */
    public static String stateSuffix(Noticeable.Kind kind, @Nullable Block block, String state) {
        String w = state(kind, block, state);
        return w == null ? "" : " (" + w + ")";
    }

    /** Her name for the block: the data map's, else its own. */
    public static String name(BlockSight.Look l) {
        return l.kind() != null && l.kind().name() != null ? l.kind().name() : l.state().getBlock().getName().getString();
    }

    /**
     * What she saw, grouped (the same thing, in about the same direction, once with how many), what could hurt first,
     * then what matters most, nearest first; at most {@code max} groups.
     */
    public static String describe(EntityMaid maid, List<BlockSight.Look> seen, int max) {
        Vec3 from = maid.position();
        final class Group {
            String name, dir;
            Noticeable.Kind kind;
            int weight, n, ripe, aged;
            double near = Double.MAX_VALUE, far;
            String words;
        }
        Map<String, Group> groups = new LinkedHashMap<>();
        for (BlockSight.Look l : seen) {
            if (l.kind() == null || l.status() != BlockSight.Status.SEEN) continue;
            Vec3 at = Vec3.atCenterOf(l.pos());
            String dir = Sight.direction(from, at);
            String height = at.y - from.y > 4 ? " above you" : from.y - at.y > 4 ? " below you" : "";
            String state = BlockMemory.stateOf(l.state(), l.kind());
            boolean aging = state.startsWith("age=");
            String words = aging ? null : state(l.kind().kind(), l.state().getBlock(), state);
            String key = name(l) + "|" + (words == null ? "" : words) + "|" + dir + height;
            Group g = groups.computeIfAbsent(key, k -> new Group());
            g.name = name(l);
            g.dir = dir + height;
            g.kind = l.kind().kind();
            g.weight = l.kind().weight();
            g.words = words;
            g.n++;
            g.near = Math.min(g.near, l.distance());
            g.far = Math.max(g.far, l.distance());
            if (aging) {
                g.aged++;
                if ("ripe".equals(state(l.kind().kind(), l.state().getBlock(), state))) g.ripe++;
            }
        }
        List<Group> list = new ArrayList<>(groups.values());
        list.sort(Comparator.comparing((Group g) -> !HAZARDS.contains(g.kind)).thenComparing(g -> -g.weight).thenComparingDouble(g -> g.near));
        List<String> parts = new ArrayList<>();
        for (Group g : list) {
            if (parts.size() >= max) {
                parts.add("and more");
                break;
            }
            String what = g.n == 1 ? article(g.words == null ? g.name : g.words + " " + g.name) : g.n + " " + (g.words == null ? g.name : g.words + " " + g.name);
            String where;
            if (g.dir.startsWith("right here")) where = "right by you";
            else if (g.n > 1 && Math.round(g.far) - Math.round(g.near) >= 2) where = dist(g.near, false) + " to " + dist(g.far, true) + " " + g.dir;
            else where = dist(g.near, true) + " " + g.dir;
            String ripe = g.aged == 0 ? "" : g.ripe == g.aged ? ", ripe" : g.ripe * 2 >= g.aged ? ", mostly ripe" : g.ripe > 0 ? ", some ripe" : ", growing";
            parts.add(what + " " + where + ripe);
        }
        return String.join("; ", parts);
    }

    /**
     * 0.19.0: something she remembers, in words: "a lit Furnace", "a shut Oak Door", "a field of 24 Wheat Crops, 18
     * ripe", "a vein of 5 Copper Ore", "a patch of 7 infested blocks", "fire, 6 blocks burning".
     */
    public static String entry(BlockMemory.Entry e) {
        String name = e.name();
        if (!e.isArea() || e.count() == 1) {
            boolean aging = e.state.startsWith("age=");
            String w = aging ? null : state(e.kind, e.block, e.state);
            String s = article(w == null ? name : w + " " + name);
            String r = aging ? state(e.kind, e.block, e.state) : null;
            return r == null ? s : s + " (" + r + ")";
        }
        int n = e.count();
        String what = switch (e.kind) {
            case CROP -> (n >= 6 ? "a field of " : "a patch of ") + n + " " + name;
            case ORE -> "a vein of " + n + " " + name;
            case GLOW -> "a cluster of " + n + " " + name;
            case INFECTION -> "a patch of " + n + " infested blocks";
            case FIRE -> fireWords(e);
            case HAZARD -> "a patch of " + n + " " + name;
            case WARNING -> "hazard markings (" + n + " blocks)";
            default -> n + " " + name;
        };
        if (e.kind == Noticeable.Kind.CROP) {
            int[] r = e.ripeness();
            if (r[1] > 0) what += r[0] == r[1] ? ", all ripe" : r[0] == 0 ? ", none ripe yet" : ", " + r[0] + " ripe";
        }
        return what;
    }

    /** "fire, 6 blocks burning", "a pool of lava (12 blocks)", "Magma Block (4 blocks)". */
    private static String fireWords(BlockMemory.Entry e) {
        int fire = 0, lava = 0, other = 0;
        Block otherBlock = null;
        for (long p : e.positions()) {
            Block b = e.blockAt(p);
            if (b instanceof net.minecraft.world.level.block.BaseFireBlock) fire++;
            else if (b instanceof net.minecraft.world.level.block.LiquidBlock) lava++;
            else {
                other++;
                otherBlock = b;
            }
        }
        List<String> parts = new ArrayList<>();
        if (fire > 0) parts.add("fire, " + fire + (fire == 1 ? " block" : " blocks") + " burning");
        if (lava > 0) parts.add(lava == 1 ? "lava" : "a pool of lava (" + lava + " blocks)");
        if (other > 0) parts.add(otherBlock.getName().getString() + " (" + other + (other == 1 ? " block)" : " blocks)"));
        return String.join(" and ", parts);
    }

    /** "3 blocks", "about 15 blocks" (near: exact; farther: to 5), as her sight of creatures says it. */
    static String dist(double d, boolean unit) {
        long n = d < 8 ? Math.max(1, Math.round(d)) : Math.round(d / 5.0) * 5;
        String s = (d < 8 ? "" : "about ") + n;
        return unit ? s + (n == 1 ? " block" : " blocks") : s;
    }

    /** "a Chest", "an Oak Door". */
    public static String withArticle(String s) {
        return article(s);
    }

    static String article(String s) {
        if (s.isEmpty()) return s;
        char c = Character.toLowerCase(s.charAt(0));
        return ("aeiou".indexOf(c) >= 0 ? "an " : "a ") + s;
    }
}
