package local.maidbrain.senses;

import local.maidbrain.MaidBrainConfig;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Her sight's numbers (0.18.0): the config's values, or a value set for this session by {@code /maidbrain sight tune}, so
 * they can be tuned by eye with the ray visualiser without a restart. What works goes into the config file by hand.
 */
public final class SightTuning {
    /** A number of her sight: its name in the command, its bounds, and where its config value comes from. */
    public enum Key {
        RANGE("range", "the farthest she sees anything, in good light (blocks)", 4, 128, () -> MaidBrainConfig.SIGHT_RANGE.get(), 48),
        CENTRE("centre", "half the angle of the centre of her view, where she tells what she sees (degrees)", 5, 90, () -> MaidBrainConfig.SIGHT_CENTRE.get(), 60),
        SIDE("side", "half the angle of her whole field of view (degrees)", 10, 180, () -> MaidBrainConfig.SIGHT_SIDE.get(), 100),
        ANGLE("angle", "the smallest angular size she notices (radians; 0.015 is about 0.9 degrees)", 0.001, 0.2, () -> 0.015, 0.015),
        // 0.23.0: what someone holds, a small thing: made out at three quarters of where she'd notice a 0.5-block thing
        // made twice as hard to tell (0.5 / (2 x 0.015) = 17 blocks), in good light; the dark, rain and fog shorten it
        HAND("hand", "how far she makes out what someone holds, in good light (blocks)", 1, 64, () -> 12, 12),
        FULL_LIGHT("fullLight", "the light at which the dark stops shortening her sight (0-15)", 1, 15, () -> 8, 8),
        RAYS_PER_BLOCK("raysPerBlock", "lines she tries to each block until one gets through", 1, 6, () -> MaidBrainConfig.RAYS_PER_BLOCK.get(), 3),
        RAYS_PER_GLANCE("raysPerGlance", "most lines in one glance", 8, 4000, () -> MaidBrainConfig.RAYS_PER_GLANCE.get(), 160),
        GLANCE_TICKS("glanceTicks", "ticks between her passive glances", 2, 200, () -> MaidBrainConfig.GLANCE_TICKS.get(), 10),
        // 0.26.7: looking around in the background (Coverage)
        COVER_TASK("coverTask", "every direction seen within this during a task (ticks; 0: aimed glances off)", 0, 2400, () -> MaidBrainConfig.COVER_TASK.get(), 60),
        COVER_IDLE("coverIdle", "every direction seen within this while idle (ticks; 0: off while idle)", 0, 12000, () -> MaidBrainConfig.COVER_IDLE.get(), 200),
        AIM_EVERY("aimEvery", "one passive glance in this many may be aimed", 1, 10, () -> MaidBrainConfig.AIM_EVERY.get(), 3),
        CROP_STAGE("cropStageTicks", "her guess at a crop's ticks per growth stage", 100, 72000, () -> MaidBrainConfig.CROP_STAGE_TICKS.get(), 5000),
        RECHECK("recheckTicks", "how long a block seen as she remembers it, or hidden from about the same spot, isn't looked at again (ticks; 0: every glance)",
                0, 1200, () -> MaidBrainConfig.RECHECK_TICKS.get(), 60),
        // 0.22.0, her hearing: starting values, to tune by ear with /maidbrain sight show (no config entries yet)
        HEAR_THRESHOLD("hearThreshold", "the faintest sound she notices, as loudness at her ears (1: a sound at full volume right by her)",
                0.005, 1, () -> 0.05, 0.05),
        HEAR_RAYS("hearRays", "most new muffling lines per second for one maid (loudest sounds first; the rest go unheard)", 0, 1000, () -> 40, 40),
        MUFFLE_SOLID("muffleSolid", "share of a sound a solid block takes away", 0, 1, () -> 0.55, 0.55),
        MUFFLE_WOOL("muffleWool", "share a block of wool or carpet takes away", 0, 1, () -> 0.85, 0.85),
        MUFFLE_GLASS("muffleGlass", "share glass, panes and bars take away", 0, 1, () -> 0.25, 0.25),
        MUFFLE_LEAVES("muffleLeaves", "share leaves take away", 0, 1, () -> 0.1, 0.1),
        MUFFLE_LIQUID("muffleLiquid", "share water or lava takes away", 0, 1, () -> 0.35, 0.35),
        MUFFLE_DOOR("muffleDoor", "share a closed door, trapdoor or gate takes away", 0, 1, () -> 0.4, 0.4),
        MUFFLE_PARTIAL("mufflePartial", "share other blocks that aren't full (slabs, stairs, fences) take away", 0, 1, () -> 0.3, 0.3);

        public final String id, what;
        public final double min, max;
        private final Supplier<Number> config;
        private final double fallback;

        Key(String id, String what, double min, double max, Supplier<Number> config, double fallback) {
            this.id = id;
            this.what = what;
            this.min = min;
            this.max = max;
            this.config = config;
            this.fallback = fallback;
        }

        /** The config's value (its default before the config is loaded). */
        public double configured() {
            try {
                return config.get().doubleValue();
            } catch (IllegalStateException | NullPointerException e) {
                return fallback;
            }
        }

        public static Key byId(String id) {
            for (Key k : values()) if (k.id.equalsIgnoreCase(id)) return k;
            return null;
        }
    }

    private static final Map<Key, Double> SESSION = new EnumMap<>(Key.class);

    private SightTuning() {}

    public static double get(Key k) {
        Double v = SESSION.get(k);
        return v != null ? v : k.configured();
    }

    /** Sets a value for this session (clamped to its bounds); returns the value set. */
    public static double set(Key k, double v) {
        double c = Math.max(k.min, Math.min(k.max, v));
        SESSION.put(k, c);
        return c;
    }

    public static boolean tuned(Key k) {
        return SESSION.containsKey(k);
    }

    /** Back to the config's values (also when the server stops). */
    public static void reset() {
        SESSION.clear();
    }

    public static double range() {
        return get(Key.RANGE);
    }

    public static double centre() {
        return Math.toRadians(get(Key.CENTRE));
    }

    public static double side() {
        return Math.toRadians(get(Key.SIDE));
    }

    public static double angle() {
        return get(Key.ANGLE);
    }

    public static int fullLight() {
        return (int) Math.round(get(Key.FULL_LIGHT));
    }

    public static int raysPerBlock() {
        return (int) Math.round(get(Key.RAYS_PER_BLOCK));
    }

    public static int raysPerGlance() {
        return (int) Math.round(get(Key.RAYS_PER_GLANCE));
    }

    public static int recheckTicks() {
        return (int) Math.round(get(Key.RECHECK));
    }

    public static int glanceTicks() {
        return (int) Math.round(get(Key.GLANCE_TICKS));
    }

    public static int coverTask() {
        return (int) Math.round(get(Key.COVER_TASK));
    }

    public static int coverIdle() {
        return (int) Math.round(get(Key.COVER_IDLE));
    }

    public static int aimEvery() {
        return (int) Math.round(get(Key.AIM_EVERY));
    }

    public static double cropStageTicks() {
        return get(Key.CROP_STAGE);
    }
}
