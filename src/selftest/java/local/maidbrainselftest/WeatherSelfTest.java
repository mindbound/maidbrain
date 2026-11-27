package local.maidbrainselftest;

import static local.maidbrainselftest.SelfTest.check;

import com.github.tartaricacid.touhoulittlemaid.ai.manager.entity.UserPromptContexts;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import local.maidbrain.MaidBrainConfig;
import local.maidbrain.senses.Weather;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.fml.ModList;

/**
 * 0.17.1, her sense of the weather ({@link Weather}): TLM's Weather line carries it (and is TLM's own with
 * {@code context.weather} off); with Create: Atmospherics, its forced weathers read as she'd perceive them under the
 * open sky and under a roof, sight shortens in fog, the routines' raining() follows; the game's own and Ecliptic
 * Seasons' readings with the world raining (Ecliptic Seasons' precipitation type, not its isSnowAt, which is true for
 * rain too). With Personality and packfixes 1.33.0: Calm's monster hunt leaves a maid on an errand alone. The mods'
 * types stay in nested classes.
 */
final class WeatherSelfTest {
    private WeatherSelfTest() {}

    static String weatherLine(String prompt) {
        for (String l : prompt.split("\n")) if (l.contains("- Weather: ")) return l.trim();
        return "(none)";
    }

    static void run(MinecraftServer server) {
        ServerLevel ow = server.overworld();
        BlockPos sp = ow.getSharedSpawnPos();
        EntityMaid sora = SelfTest.maid(ow, sp.offset(4, 0, 12), "Sora", SelfTest.p.getUUID());
        SelfTest.spawned.add(sora);
        BlockPos head = BlockPos.containing(sora.getEyePosition());

        Weather.forget();
        String prompt = UserPromptContexts.addContext(sora, "Hi");
        String mine = Weather.contextValue(sora);
        check("weather: TLM's Weather line tells her own sense of the weather", mine != null && prompt.contains("- Weather: " + mine),
                mine + " | " + weatherLine(prompt));
        MaidBrainConfig.CONTEXT_WEATHER.set(false);
        String theirs = UserPromptContexts.addContext(sora, "Hi");
        MaidBrainConfig.CONTEXT_WEATHER.set(true);
        check("weather: context.weather off: TLM's own line (the world's weather)", Weather.contextValue(sora) != null
                && !weatherLine(theirs).equals("- Weather: " + mine) && theirs.contains("- Weather: "), weatherLine(theirs));

        if (ModList.get().isLoaded(Weather.ATMOSPHERICS)) {
            Atmos.run(ow, sora, head);
        } else {
            check("weather: without Create: Atmospherics the line comes from Ecliptic Seasons or the game", !Weather.here(sora).source().contains("Atmospherics"),
                    Weather.here(sora).source());
        }

        // the game's own and Ecliptic Seasons', with the world raining
        float rain0 = ow.getRainLevel(1), thunder0 = ow.getThunderLevel(1);
        try {
            ow.setWeatherParameters(0, 6000, true, false);
            ow.setRainLevel(1);
            ow.setThunderLevel(0);
            Weather.Here van = Weather.perceiveWith("vanilla", ow, head);
            check("weather: the game's own: the world raining, rain on the plains, she sees it", van.kind().equals("rain") && van.fall() == Weather.Fall.RAIN
                    && van.sky() && van.wet() && Double.isNaN(van.windMs()), Weather.describe(van));
            if (ModList.get().isLoaded("eclipticseasons")) Seasons.run(ow, head);
            ow.setWeatherParameters(6000, 0, false, false);
            ow.setRainLevel(0);
            Weather.Here dry = Weather.perceiveWith("vanilla", ow, head);
            check("weather: the game's own: no rain, dry", dry.kind().equals("dry") && !dry.wet(), Weather.describe(dry));
        } finally {
            ow.setRainLevel(rain0);
            ow.setThunderLevel(thunder0);
            Weather.forget();
        }

        if (ModList.get().isLoaded("touhou_little_maid_personality")) Calm.run(ow, sp);
    }

    /** Create: Atmospherics: forced weathers at her spot, read as she perceives them. */
    static final class Atmos {
        private Atmos() {}

        static Weather.Here force(ServerLevel ow, BlockPos head, String type, double intensity) {
            var sim = com.enzonic.aeronauticswinds.WindsSim.forLevel(ow);
            sim.weather.setWorldOverride(com.enzonic.aeronauticswinds.weather.WeatherType.valueOf(type), intensity, 6000, ow.getGameTime(),
                    head.getX(), head.getZ());
            Weather.forget();
            return Weather.perceiveWith("atmospherics", ow, head);
        }

        static void run(ServerLevel ow, EntityMaid sora, BlockPos head) {
            var sim = com.enzonic.aeronauticswinds.WindsSim.forLevel(ow);
            try {
                check("weather: with Create: Atmospherics, her weather comes from it", Weather.here(sora).source().equals("Create: Atmospherics"),
                        Weather.here(sora).source());
                Weather.Here rain = force(ow, head, "RAIN", 0.6);
                check("weather: Atmospherics: rain under the open sky: she sees it fall, feels the wind and the air, no change ahead",
                        rain.kind().contains("rain") && rain.fall() == Weather.Fall.RAIN && rain.sky() && rain.exposed() && rain.wet() && !rain.thunder()
                                && !Double.isNaN(rain.windMs()) && !Double.isNaN(rain.airC()) && rain.outlook() == null
                                && Weather.describe(rain).startsWith(rain.kind() + "; ") && Weather.describe(rain).contains(" °C"),
                        Weather.describe(rain));
                Weather.Here storm = force(ow, head, "THUNDERSTORM", 0.8);
                check("weather: Atmospherics: a thunderstorm: rain and thunder, sight shorter than in rain",
                        storm.kind().contains("thunderstorm") && storm.thunder() && storm.fall() == Weather.Fall.RAIN && storm.visibility() < rain.visibility(),
                        Weather.describe(storm) + " | " + storm.visibility() + " < " + rain.visibility());
                Weather.Here snow = force(ow, head, "SNOW", 0.6);
                Weather.Here hail = force(ow, head, "HAIL", 0.6);
                check("weather: Atmospherics: snow and hail", snow.kind().contains("snow") && snow.fall() == Weather.Fall.SNOW && snow.wet()
                        && hail.fall() == Weather.Fall.HAIL && hail.wet(), Weather.describe(snow) + " | " + Weather.describe(hail));
                Weather.Here fog = force(ow, head, "FOG", 0.6);
                check("weather: Atmospherics: fog: nothing falls, she sees much less", fog.fog() && fog.fall() == Weather.Fall.NONE && !fog.wet()
                        && fog.visibility() <= 0.35, Weather.describe(fog) + " | " + fog.visibility());

                // sight: a Husk 10 blocks off in the open
                Mob husk = EntityType.HUSK.create(ow);
                husk.moveTo(sora.getX() + 10, sora.getY(), sora.getZ(), 90, 0);
                husk.setNoAi(true);
                ow.addFreshEntity(husk);
                double inFog = local.maidbrain.senses.Sight.reach(sora, husk);
                Weather.Here clear = force(ow, head, "CLEAR", 0);
                double inClear = local.maidbrain.senses.Sight.reach(sora, husk);
                husk.discard();
                check("weather: Atmospherics: clear, nothing falls; her sight reaches far less in fog than in clear air",
                        clear.kind().equals("clear") && clear.fall() == Weather.Fall.NONE && !clear.wet() && inFog < inClear * 0.5,
                        Weather.describe(clear) + " | sight " + Math.round(inFog) + " in fog, " + Math.round(inClear) + " clear");

                String comes = Weather.Atmospherics.outlook(com.enzonic.aeronauticswinds.weather.WeatherType.CLEAR,
                        new com.enzonic.aeronauticswinds.weather.WeatherRegions.WeatherState(com.enzonic.aeronauticswinds.weather.WeatherType.RAIN, 0.5));
                String clears = Weather.Atmospherics.outlook(com.enzonic.aeronauticswinds.weather.WeatherType.RAIN,
                        new com.enzonic.aeronauticswinds.weather.WeatherRegions.WeatherState(com.enzonic.aeronauticswinds.weather.WeatherType.CLOUDY, 0.3));
                String storms = Weather.Atmospherics.outlook(com.enzonic.aeronauticswinds.weather.WeatherType.CLOUDY,
                        new com.enzonic.aeronauticswinds.weather.WeatherRegions.WeatherState(com.enzonic.aeronauticswinds.weather.WeatherType.THUNDERSTORM, 0.8));
                String same = Weather.Atmospherics.outlook(com.enzonic.aeronauticswinds.weather.WeatherType.RAIN,
                        new com.enzonic.aeronauticswinds.weather.WeatherRegions.WeatherState(com.enzonic.aeronauticswinds.weather.WeatherType.LIGHT_RAIN, 0.3));
                check("weather: what the sky shows for the next hour: rain coming, clearing, a storm coming; nothing for rain going on",
                        "the sky suggests rain within the hour".equals(comes) && "the sky suggests it will clear within the hour".equals(clears)
                                && "the sky suggests a thunderstorm coming within the hour".equals(storms) && same == null,
                        comes + " | " + clears + " | " + storms + " | " + same);

                // under a roof three blocks over her head
                for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) ow.setBlockAndUpdate(head.offset(dx, 2, dz), Blocks.STONE.defaultBlockState());
                Weather.Here under = force(ow, head, "RAIN", 0.6);
                Weather.Here thunder = force(ow, head, "THUNDERSTORM", 0.8);
                Weather.Here underSnow = force(ow, head, "SNOW", 0.6);
                Weather.Here underClear = force(ow, head, "CLEAR", 0);
                Weather.forget();
                boolean sensor = false;
                force(ow, head, "RAIN", 0.6);
                sensor = Weather.here(sora).wet();
                for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) ow.setBlockAndUpdate(head.offset(dx, 2, dz), Blocks.GLASS.defaultBlockState());
                Weather.Here glass = force(ow, head, "RAIN", 0.6);
                for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) ow.setBlockAndUpdate(head.offset(dx, 2, dz), Blocks.AIR.defaultBlockState());
                check("weather: under a glass roof: she sees the rain outside and hears it on the roof, feels no wind",
                        glass.sky() && !glass.exposed() && glass.wet() && Double.isNaN(glass.windMs())
                                && Weather.describe(glass).startsWith("under a roof she can see through; " + glass.kind() + " outside; she hears rain on the roof; "),
                        Weather.describe(glass));
                check("weather: under a roof: she hears the rain on it (raining() true), no wind or sky; thunder with it; snow and clear air unheard",
                        !under.sky() && !under.exposed() && under.roof() == 3 && "rain on the roof".equals(under.heard()) && under.wet() && Double.isNaN(under.windMs())
                                && under.outlook() == null && !Double.isNaN(under.airC())
                                && Weather.describe(under).startsWith("under cover, she can't see the sky; she hears rain on the roof; ")
                                && "rain on the roof and thunder".equals(thunder.heard())
                                && underSnow.heard() == null && !underSnow.wet() && underClear.heard() == null && sensor,
                        Weather.describe(under) + " | " + thunder.heard() + " | " + Weather.describe(underSnow) + " | sensor " + sensor);
            } finally {
                sim.weather.clearWorldOverride();
                Weather.forget();
            }
        }
    }

    /** Ecliptic Seasons: its precipitation type at the spot, while the world rains. */
    static final class Seasons {
        private Seasons() {}

        static void run(ServerLevel ow, BlockPos head) {
            var api = com.teamtea.eclipticseasons.api.EclipticSeasonsApi.getInstance();
            var p = api.getCurrentPrecipitationAt(ow, head);
            boolean snowAt = api.isSnowAt(ow, head);
            Weather.Here es = Weather.perceiveWith("eclipticseasons", ow, head);
            String expected = p == net.minecraft.world.level.biome.Biome.Precipitation.RAIN ? "rain"
                    : p == net.minecraft.world.level.biome.Biome.Precipitation.SNOW ? "snow" : "dry";
            check("weather: Ecliptic Seasons: its precipitation type at her spot (" + p + "), not isSnowAt (" + snowAt + ", true for rain too)",
                    es.kind().equals(expected) && es.source().equals("Ecliptic Seasons")
                            && (p != net.minecraft.world.level.biome.Biome.Precipitation.RAIN || !es.kind().equals("snow")),
                    Weather.describe(es) + " | isSnowAt " + snowAt);
        }
    }

    /** packfixes' personality_calm_seek with Maid Brain's errands: Calm leaves a maid on an errand alone. */
    static final class Calm {
        private Calm() {}

        static boolean fixThere() {
            try {
                Class.forName("local.packfixes.CalmSeek");
                return ModList.get().isLoaded("packfixes");
            } catch (ClassNotFoundException e) {
                return false;
            }
        }

        static void clear(Mob m) {
            m.setTarget(null);
            m.getBrain().eraseMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.ATTACK_TARGET);
        }

        static void run(ServerLevel ow, BlockPos sp) {
            if (!fixThere()) {
                check("calm: packfixes with personality_calm_seek not in run-selftest/mods (skipped)", true, "skipped");
                return;
            }
            EntityMaid m = SelfTest.maid(ow, sp.offset(-4, 0, 18), "Shizuka", SelfTest.p.getUUID());
            SelfTest.spawned.add(m);
            m.setNoAi(true);
            cn.blockforge.touhou_little_maid_personality.capability.PersonalityCapabilities.of(m).orElseThrow().setRolls(30, 0);
            Mob husk = EntityType.HUSK.create(ow);
            husk.moveTo(m.getX() + 6, m.getY(), m.getZ(), 90, 0);
            husk.setNoAi(true);
            ow.addFreshEntity(husk);
            try {
                var tick = cn.blockforge.touhou_little_maid_personality.PersonalityLogic.class
                        .getDeclaredMethod("calmTick", net.minecraft.world.entity.LivingEntity.class);
                tick.setAccessible(true);
                clear(m);
                tick.invoke(null, m);
                boolean free = m.getTarget() == husk;
                clear(m);
                m.getBrain().setMemory(local.maidbrain.world.Errands.ON_ERRAND.get(), net.minecraft.util.Unit.INSTANCE);
                tick.invoke(null, m);
                boolean onErrand = m.getTarget() == husk;
                m.getBrain().eraseMemory(local.maidbrain.world.Errands.ON_ERRAND.get());
                check("calm (packfixes' personality_calm_seek): a Calm maid takes a Husk in view as her target, but not while she's on an errand",
                        free && !onErrand, "free " + free + ", on an errand " + onErrand);
            } catch (ReflectiveOperationException e) {
                check("calm: Personality's calmTick callable", false, e);
            } finally {
                clear(m);
                husk.discard();
            }
        }
    }
}
