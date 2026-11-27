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
        FULL_LIGHT("fullLight", "the light at which the dark stops shortening her sight (0-15)", 1, 15, () -> 8, 8),
        RAYS_PER_BLOCK("raysPerBlock", "lines she tries to each block until one gets through", 1, 6, () -> MaidBrainConfig.RAYS_PER_BLOCK.get(), 3),
        RAYS_PER_GLANCE("raysPerGlance", "most lines in one glance", 8, 4000, () -> MaidBrainConfig.RAYS_PER_GLANCE.get(), 160),
        GLANCE_TICKS("glanceTicks", "ticks between her passive glances", 2, 200, () -> MaidBrainConfig.GLANCE_TICKS.get(), 10),
        RECHECK("recheckTicks", "how long a block seen as she remembers it, or hidden from about the same spot, isn't looked at again (ticks; 0: every glance)",
                0, 1200, () -> MaidBrainConfig.RECHECK_TICKS.get(), 60);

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
}
