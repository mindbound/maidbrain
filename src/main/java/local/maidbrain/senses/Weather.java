package local.maidbrain.senses;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import local.maidbrain.MaidBrain;
import local.maidbrain.MaidBrainConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.fml.ModList;
import org.jetbrains.annotations.Nullable;

/**
 * Her sense of the weather (roadmap step 8, her senses; 0.17.1): what she sees, hears and feels of the weather where
 * she is. Not the world's single rain flag, which is what TLM's own "Weather" line and Maid Brain up to 0.17.0 read: with
 * Create: Atmospherics that flag is on while it rains anywhere near a player, and Ecliptic Seasons 0.15.5.1's
 * {@code isSnowAt} is true for rain too, so she spoke of snow on a dry summer day (2026-11-23).
 *
 * <p>Sources, the first that's installed:
 * <ul>
 *   <li>Create: Atmospherics ({@code aeronauticswinds}): its regional weather at her spot (the clouds, rain and storms the
 *   player sees), with how heavy it is, the wind, the air temperature, and what the sky does within the hour.</li>
 *   <li>Ecliptic Seasons: rain or snow from its season temperatures, while the world rains.</li>
 *   <li>The game's own: the world's rain and thunder, rain or snow by the biome.</li>
 * </ul>
 *
 * <p>What she perceives: under the open sky, all of it. Under cover, only what she can hear (rain, hail or a gale on a
 * roof up to {@link #ROOF} blocks above her head; thunder up to {@link #THUNDER} blocks) and the air's temperature (which
 * Atmospherics already gives for sheltered spots and caves). The wind and what the sky shows need the sky.
 */
public final class Weather {
    /** How deep under a roof she still hears rain or hail on it, and thunder. */
    static final int ROOF = 16, THUNDER = 48;
    static final int CACHE_TICKS = 20;
    public static final String ATMOSPHERICS = "aeronauticswinds";

    /** What comes down. */
    public enum Fall { NONE, RAIN, SNOW, HAIL, SAND }

    /**
     * The weather at her spot. {@code kind}: a few words ("light rain", "heavy thunderstorm", "fog", "dry"); {@code sky}:
     * she sees the sky (in the open, or through glass above her); {@code exposed}: nothing over her head stops rain (the
     * world's motion-blocking height); {@code roof}: blocks of cover over her head (0 when exposed); {@code heard}: under cover, what
     * she hears of it ("light rain on the roof", "thunder outside"; null for nothing); {@code heardFall}: that includes
     * the rain or hail itself; {@code windMs} and {@code airC} NaN when unknown; {@code outlook} null when nothing
     * changes or she can't see the sky.
     */
    public record Here(String kind, Fall fall, boolean thunder, boolean fog, double visibility, boolean sky, boolean exposed, int roof,
                       @Nullable String heard, boolean heardFall, double windMs, String windFrom, double airC,
                       @Nullable String outlook, String source) {
        /** Rain, snow or hail falling where she is, as far as she can tell (seen, or heard on the roof). */
        public boolean wet() {
            return fall != Fall.NONE && fall != Fall.SAND && (sky || heardFall);
        }
    }

    /** The world's truth at a spot, before her senses: what Atmospherics or the game says. */
    record Raw(String kind, Fall fall, boolean thunder, boolean fog, double visibility, boolean loud, double windMs, String windFrom,
               double airC, @Nullable String outlook, String source) {}

    private record Cached(long time, Here here) {}

    private static final Map<UUID, Cached> CACHE = new HashMap<>();
    private static boolean atmosphericsFailed;

    private Weather() {}

    /** Her weather, kept for a second per entity (sight asks often). */
    public static Here here(Entity e) {
        long now = e.level().getGameTime();
        Cached c = CACHE.get(e.getUUID());
        if (c != null && now - c.time() >= 0 && now - c.time() < CACHE_TICKS) return c.here();
        Here h = perceive(e.level(), BlockPos.containing(e.getEyePosition()));
        if (CACHE.size() > 256) CACHE.clear();
        CACHE.put(e.getUUID(), new Cached(now, h));
        return h;
    }

    /** 0.18.3: how far one sees in this weather alone, per entity, kept this long (ticks). */
    static final int VISIBILITY_TICKS = 100;
    private record Seen(long time, double visibility) {}
    private static final Map<UUID, Seen> VISIBILITY = new HashMap<>();

    /**
     * 0.18.3: only her weather's visibility (1 clear), for her glances at blocks: kept 100 ticks, and read without the
     * forecast that {@link #here} also asks Create: Atmospherics for (in the pack that made a glance slow every other time).
     */
    public static double visibility(Entity e) {
        long now = e.level().getGameTime();
        Seen v = VISIBILITY.get(e.getUUID());
        if (v != null && now - v.time() >= 0 && now - v.time() < VISIBILITY_TICKS) return v.visibility();
        Cached c = CACHE.get(e.getUUID());
        double vis = c != null && now - c.time() >= 0 && now - c.time() < CACHE_TICKS ? c.here().visibility()
                : visibilityAt(e.level(), BlockPos.containing(e.getEyePosition()));
        if (VISIBILITY.size() > 256) VISIBILITY.clear();
        VISIBILITY.put(e.getUUID(), new Seen(now, vis));
        return vis;
    }

    static double visibilityAt(Level level, BlockPos pos) {
        if (!atmosphericsFailed && ModList.get().isLoaded(ATMOSPHERICS)) {
            try {
                return Atmospherics.visibilityAt(level, pos);
            } catch (RuntimeException | LinkageError e) {
                atmosphericsFailed = true;
                MaidBrain.LOG.warn("Maid Brain: Create: Atmospherics' weather couldn't be read, falling back to the game's ({})", e.toString());
            }
        }
        return raw(level, pos).visibility();
    }

    /** Forgets the kept readings (the self-test changes the weather between readings). */
    public static void forget() {
        CACHE.clear();
        VISIBILITY.clear();
    }

    /** What she'd perceive with her head at {@code head}. */
    public static Here perceive(Level level, BlockPos head) {
        return perceive(level, head, raw(level, head));
    }

    /** The same from one source: "atmospherics", "eclipticseasons" or "vanilla" (for the self-test). */
    public static Here perceiveWith(String source, Level level, BlockPos head) {
        Raw r = switch (source) {
            case "atmospherics" -> Atmospherics.at(level, head);
            case "eclipticseasons" -> seasons(level, head);
            default -> vanilla(level, head);
        };
        return perceive(level, head, r);
    }

    static Here perceive(Level level, BlockPos head, Raw r) {
        int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, head.getX(), head.getZ());
        boolean exposed = head.getY() >= top;
        boolean sky = exposed || clearAbove(level, head, top);
        int roof = exposed ? 0 : Math.max(1, top - head.getY());
        String heard = null;
        boolean heardFall = false;
        if (!exposed) {
            boolean onRoof = r.loud() && roof <= ROOF;
            if (onRoof && (r.fall() == Fall.RAIN || r.fall() == Fall.HAIL)) {
                heard = rainWords(r) + " on the roof" + (r.thunder() ? " and thunder" : "");
                heardFall = true;
            } else if (onRoof) {
                heard = article(r.kind()) + " outside";
            } else if (r.thunder() && roof <= THUNDER) {
                heard = "thunder outside";
            }
        }
        return new Here(r.kind(), r.fall(), r.thunder(), r.fog(), r.visibility(), sky, exposed, roof, heard, heardFall,
                exposed ? r.windMs() : Double.NaN, exposed ? r.windFrom() : "", r.airC(), sky ? r.outlook() : null, r.source());
    }

    /** Whether every block between her head and the top lets the sky's light straight down (glass, panes, bars). */
    static boolean clearAbove(Level level, BlockPos head, int top) {
        BlockPos.MutableBlockPos p = head.mutable();
        for (int y = head.getY() + 1; y < top; y++) {
            p.setY(y);
            var state = level.getBlockState(p);
            if (!state.propagatesSkylightDown(level, p)) return false;
        }
        return true;
    }

    static Raw raw(Level level, BlockPos pos) {
        if (!atmosphericsFailed && ModList.get().isLoaded(ATMOSPHERICS)) {
            try {
                return Atmospherics.at(level, pos);
            } catch (RuntimeException | LinkageError e) {
                atmosphericsFailed = true;
                MaidBrain.LOG.warn("Maid Brain: Create: Atmospherics' weather couldn't be read, falling back to the game's ({})", e.toString());
            }
        }
        if (ModList.get().isLoaded("eclipticseasons")) {
            try {
                return seasons(level, pos);
            } catch (RuntimeException | LinkageError e) {
                MaidBrain.LOG.debug("Maid Brain: Ecliptic Seasons' weather couldn't be read ({})", e.toString());
            }
        }
        return vanilla(level, pos);
    }

    /** The game's own: the world's rain and thunder, rain or snow by the biome at the spot. */
    static Raw vanilla(Level level, BlockPos pos) {
        Biome.Precipitation p = level.isRaining() ? level.getBiome(pos).value().getPrecipitationAt(pos) : Biome.Precipitation.NONE;
        return plain(level, p, "the game's weather");
    }

    /** Ecliptic Seasons: rain or snow by its season temperatures, while the world rains (its precipitation type, not isSnowAt). */
    static Raw seasons(Level level, BlockPos pos) {
        Biome.Precipitation p = com.teamtea.eclipticseasons.api.EclipticSeasonsApi.getInstance().getCurrentPrecipitationAt(level, pos);
        return plain(level, p, "Ecliptic Seasons");
    }

    static Raw plain(Level level, Biome.Precipitation p, String source) {
        Fall fall = p == Biome.Precipitation.SNOW ? Fall.SNOW : p == Biome.Precipitation.RAIN ? Fall.RAIN : Fall.NONE;
        boolean thunder = fall != Fall.NONE && level.isThundering();
        String kind = switch (fall) {
            case RAIN -> thunder ? "thunderstorm" : "rain";
            case SNOW -> thunder ? "snowstorm with thunder" : "snow";
            default -> "dry";
        };
        double vis = thunder ? 0.6 : fall == Fall.RAIN ? 0.75 : fall == Fall.SNOW ? 0.7 : 1;
        return new Raw(kind, fall, thunder, false, vis, fall == Fall.RAIN, Double.NaN, "", Double.NaN, null, source);
    }

    // --- words ------------------------------------------------------------------------------------------------------

    /** The Beaufort scale's words for a wind in m/s. */
    public static String windWords(double ms) {
        if (ms < 0.3) return "no wind";
        if (ms < 1.6) return "a breath of air";
        if (ms < 3.4) return "a light breeze";
        if (ms < 5.5) return "a gentle breeze";
        if (ms < 8.0) return "a moderate breeze";
        if (ms < 10.8) return "a fresh breeze";
        if (ms < 13.9) return "a strong breeze";
        if (ms < 17.2) return "a near gale";
        if (ms < 20.8) return "a gale";
        if (ms < 24.5) return "a strong gale";
        if (ms < 28.5) return "a storm-force wind";
        if (ms < 32.7) return "a violent storm wind";
        return "a hurricane-force wind";
    }

    /** "west" etc. for where a wind blowing along (x, z) comes from (north is -z). */
    public static String from(double x, double z) {
        if (x * x + z * z < 1e-6) return "";
        String[] names = {"south", "south-west", "west", "north-west", "north", "north-east", "east", "south-east"};
        double angle = Math.toDegrees(Math.atan2(x, -z)); // where it comes from: the vector reversed; 0 = south (+z)
        int i = (int) Math.floor(((angle + 360 + 22.5) % 360) / 45);
        return names[i];
    }

    /** One line for her context: "light rain; a gentle breeze from the west; 14 °C; ...". */
    public static String describe(Here h) {
        StringBuilder b = new StringBuilder();
        if (h.exposed()) {
            b.append(h.kind());
        } else if (h.sky()) {
            b.append("under a roof she can see through; ").append(h.kind()).append(" outside");
            if (h.heard() != null) b.append("; she hears ").append(h.heard());
        } else {
            b.append(h.roof() > ROOF ? "underground" : "under cover").append(", she can't see the sky");
            if (h.heard() != null) b.append("; she hears ").append(h.heard());
        }
        if (!Double.isNaN(h.windMs())) {
            String w = windWords(h.windMs());
            b.append("; ").append(w);
            if (h.windMs() >= 0.3 && !h.windFrom().isEmpty()) b.append(" from the ").append(h.windFrom());
        }
        if (!Double.isNaN(h.airC())) b.append("; ").append(Math.round(h.airC())).append(" °C");
        if (h.outlook() != null) b.append("; ").append(h.outlook());
        return b.toString();
    }

    /** TLM's "Weather" line in every message, when {@code context.weather} is on (null: TLM's own). */
    @Nullable
    public static String contextValue(Entity maid) {
        try {
            if (!MaidBrainConfig.CONTEXT_WEATHER.get()) return null;
        } catch (IllegalStateException e) {
            return null;
        }
        return describe(here(maid));
    }

    /** "hail", "light rain", "heavy rain" or "rain", for what she hears on a roof. */
    static String rainWords(Raw r) {
        if (r.fall() == Fall.HAIL) return "hail";
        String k = r.kind();
        if (k.contains("drizzle") || k.contains("light")) return "light rain";
        if (k.startsWith("heavy") || k.startsWith("severe") || k.startsWith("extreme") || k.contains("monsoon") || k.contains("hurricane")) return "heavy rain";
        return "rain";
    }

    static String article(String words) {
        return (words.matches("^[aeiou].*") ? "an " : "a ") + words;
    }

    // --- Create: Atmospherics ---------------------------------------------------------------------------------------

    /** Its regional weather, read through its simulation (only touched with the mod installed). */
    public static final class Atmospherics {
        private Atmospherics() {}

        /** 0.18.3: the visibility alone (no forecast). */
        static double visibilityAt(Level level, BlockPos pos) {
            var s = com.enzonic.aeronauticswinds.WindsSim.forLevel(level).sample(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
            return visibility(s.weather(), s.extra());
        }

        static Raw at(Level level, BlockPos pos) {
            var sim = com.enzonic.aeronauticswinds.WindsSim.forLevel(level);
            var s = sim.sample(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
            var type = s.weather();
            String kind = kind(type, s.extra());
            Fall fall = fall(type);
            boolean thunder = type.thunders();
            boolean fog = type.isFoggy();
            var w = s.wind();
            String outlook = outlook(type, sim.forecast(level, pos.getX() + 0.5, pos.getZ() + 0.5, 1000));
            boolean loud = type.isWet() || type == com.enzonic.aeronauticswinds.weather.WeatherType.HAIL || type.isStormy() || s.windSpeed() >= 17.2;
            return new Raw(kind, fall, thunder, fog, visibility(type, s.extra()), loud, s.windSpeed(), from(w.x, w.z), s.temperatureC(), outlook,
                    "Create: Atmospherics");
        }

        public static String kind(com.enzonic.aeronauticswinds.weather.WeatherType type, double extra) {
            String base = switch (type.name()) {
                case "NONE", "CLEAR" -> "clear";
                case "BREEZE" -> "clear and breezy";
                case "WINDY" -> "windy";
                case "STORM" -> "storm";
                case "DEEP_FREEZE" -> "deep freeze";
                case "MONSOON" -> "monsoon rain";
                default -> type.getDisplayName().toLowerCase(Locale.ROOT);
            };
            var level = com.enzonic.aeronauticswinds.weather.WeatherLevel.of(extra);
            if (level != com.enzonic.aeronauticswinds.weather.WeatherLevel.NORMAL && com.enzonic.aeronauticswinds.weather.WeatherLevel.applies(type)) {
                base = level.name().toLowerCase(Locale.ROOT) + " " + base;
            }
            return base;
        }

        public static Fall fall(com.enzonic.aeronauticswinds.weather.WeatherType type) {
            return switch (type.name()) {
                case "HAIL" -> Fall.HAIL;
                case "SNOW", "BLIZZARD" -> Fall.SNOW;
                case "SANDSTORM" -> Fall.SAND;
                default -> type.isWet() ? Fall.RAIN : Fall.NONE;
            };
        }

        public static double visibility(com.enzonic.aeronauticswinds.weather.WeatherType type, double extra) {
            double v = switch (type.name()) {
                case "DRIZZLE", "LIGHT_RAIN" -> 0.85;
                case "RAIN", "HAIL", "SNOW" -> 0.75;
                case "MIST" -> 0.6;
                case "STORM", "THUNDERSTORM", "MONSOON", "SQUALL", "ICE_STORM" -> 0.6;
                case "HURRICANE" -> 0.4;
                case "BLIZZARD" -> 0.35;
                case "FOG" -> 0.35;
                case "SANDSTORM" -> 0.3;
                default -> 1.0;
            };
            return v < 1 ? v * (1 - 0.25 * Math.max(0, Math.min(1, extra))) : v;
        }

        /** What she reads in the sky for the next game hour: only a change into or out of rain, snow or a storm. */
        @Nullable
        public static String outlook(com.enzonic.aeronauticswinds.weather.WeatherType now, com.enzonic.aeronauticswinds.weather.WeatherRegions.WeatherState ahead) {
            var next = ahead.type;
            boolean fallsNow = now.precipitates(), fallsNext = next.precipitates();
            if (!now.isStormy() && next.isStormy()) return "the sky suggests " + article(kind(next, ahead.extra)) + " coming within the hour";
            if (!fallsNow && fallsNext) return "the sky suggests " + kind(next, ahead.extra) + " within the hour";
            if (fallsNow && !fallsNext) return "the sky suggests it will clear within the hour";
            return null;
        }
    }
}
