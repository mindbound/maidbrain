package local.maidbrain.context;

import static local.maidbrain.context.MaidContext.item;

import com.github.tartaricacid.touhoulittlemaid.ai.agent.context.GameContextRegister;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import local.maidbrain.MaidBrain;
import local.maidbrain.MaidBrainConfig;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.neoforged.fml.ModList;
import org.jetbrains.annotations.Nullable;

/**
 * Context from the pack's other mods, each registered only when that mod is installed ({@code context.pack}):
 *
 * <ul>
 *   <li>{@value #SEASON} (Ecliptic Seasons; a prompt category, in every message): the season and solar term. (Its
 *   weather line moved to TLM's own Weather line in 0.17.1, as her sense of the weather: {@code senses.Weather}.)</li>
 *   <li>{@value #SPORE} (Spore; a tool category, read when the AI asks for it): the infected around her, the Proto
 *   Hiveminds loaded in her dimension, and Mycelium infection on her or her master. By registry ids, no Spore classes.</li>
 *   <li>{@value #SURVIVAL} (Legendary Survival Overhaul; a tool category): the air temperature where she is, and her
 *   master's body temperature, thirst and hurt body parts.</li>
 * </ul>
 * Each value is a few plain words. The mods' classes are only touched inside the nested classes, which load only when
 * the mod is there.
 */
public final class PackContext {
    public static final String SEASON = "maidbrain_season", SPORE = "maidbrain_spore", SURVIVAL = "maidbrain_survival";

    private PackContext() {}

    static void register(GameContextRegister register) {
        if (!MaidBrainConfig.CONTEXT_PACK.get()) return;
        tryRegister("eclipticseasons", () -> Seasons.register(register));
        tryRegister("spore", () -> Spore.register(register));
        tryRegister("legendarysurvivaloverhaul", () -> Survival.register(register));
        // Minecraft Comes Alive: her master's name and pronouns (and what she calls them), in Maid Brain's own line
        tryRegister(MasterInfo.MCA, () -> register.registerContext(MaidContext.CATEGORY, MaidContext.item("maidbrain_master", "Her master", m -> {
            String d = MasterInfo.describe(m, false);
            return d == null ? "unknown" : d;
        })));
    }

    private static void tryRegister(String mod, Runnable r) {
        if (!ModList.get().isLoaded(mod)) return;
        try {
            r.run();
        } catch (RuntimeException | LinkageError e) {
            MaidBrain.LOG.warn("Maid Brain: no {} context ({})", mod, e.toString());
        }
    }

    /** "north-east" etc. for a step from one place to another (north is -z). */
    public static String direction(double dx, double dz) {
        if (dx * dx + dz * dz < 4) return "here";
        String[] names = {"south", "south-west", "west", "north-west", "north", "north-east", "east", "south-east"};
        double angle = Math.toDegrees(Math.atan2(-dx, dz)); // 0 = south (+z), 90 = west (-x)
        int i = (int) Math.floor(((angle + 360 + 22.5) % 360) / 45);
        return names[i];
    }

    static String words(String enumName) {
        return enumName.toLowerCase(Locale.ROOT).replace('_', ' ');
    }

    @Nullable
    static ServerPlayer owner(EntityMaid maid) {
        UUID id = maid.getOwnerUUID();
        return id == null || maid.getServer() == null ? null : maid.getServer().getPlayerList().getPlayer(id);
    }

    /** Ecliptic Seasons, through its public API. */
    static final class Seasons {
        private Seasons() {}

        static void register(GameContextRegister register) {
            register.registerCategory(SEASON, "Ecliptic Seasons: the season and solar term", true);
            register.registerContext(SEASON, item("maidbrain_season", "Season", Seasons::season));
        }

        static String term(EntityMaid maid) {
            var api = com.teamtea.eclipticseasons.api.EclipticSeasonsApi.getInstance();
            if (!api.isSeasonEnabled(maid.level())) return null;
            return api.getSolarTerm(maid.level()).name();
        }

        static String mainSeason(EntityMaid maid) {
            var api = com.teamtea.eclipticseasons.api.EclipticSeasonsApi.getInstance();
            if (!api.isSeasonEnabled(maid.level())) return "none";
            String sub = api.getSubSeason(maid.level()).name().toLowerCase(java.util.Locale.ROOT);
            for (String s : new String[]{"spring", "summer", "autumn", "winter"}) {
                if (sub.contains(s)) return Character.toUpperCase(s.charAt(0)) + s.substring(1);
            }
            return "none";
        }

        static String season(EntityMaid maid) {
            var api = com.teamtea.eclipticseasons.api.EclipticSeasonsApi.getInstance();
            var level = maid.level();
            if (!api.isSeasonEnabled(level)) return "no seasons here";
            String term = api.getSolarTerm(level).name();
            String sub = api.getSubSeason(level).name();
            int day = api.getDayInTerm(level) + 1, days = api.getLastingDaysOfEachTerm(level);
            String termWords = words(term);
            termWords = Character.toUpperCase(termWords.charAt(0)) + termWords.substring(1);
            return words(sub) + " (solar term " + termWords + ", day " + day + " of " + days + ")";
        }

    }

    /** Spore, by registry ids only: its infected (hostile mobs of the spore namespace), {@code spore:proto}, {@code spore:mycelium_ef}. */
    static final class Spore {
        static final ResourceLocation PROTO = ResourceLocation.fromNamespaceAndPath("spore", "proto");
        static final ResourceLocation MYCELIUM = ResourceLocation.fromNamespaceAndPath("spore", "mycelium_ef");
        static final int RANGE = 64;

        private Spore() {}

        static void register(GameContextRegister register) {
            register.registerCategory(SPORE, "Spore's infection: whether it has begun in this world, infected near her, Proto Hiveminds, Mycelium infection", false);
            register.registerContext(SPORE, item("maidbrain_spore_outbreak", "The infection in this world", Spore::outbreak));
            register.registerContext(SPORE, item("maidbrain_spore_infected", "Infected within " + RANGE + " blocks", Spore::infected));
            register.registerContext(SPORE, item("maidbrain_spore_hiveminds", "Proto Hiveminds loaded in this dimension", Spore::hiveminds));
            register.registerContext(SPORE, item("maidbrain_spore_mycelium", "Mycelium infection", Spore::mycelium));
        }

        /**
         * Whether the infection has begun, from packfixes' infection gate ({@code local.packfixes.sporegate.Gate}, read by
         * reflection): packfixes holds Spore's infected back until a day it rolls. Without packfixes, or with the gate
         * switched off, Spore's own rule holds: from the first night.
         */
        static String outbreak(EntityMaid maid) {
            Boolean open = GateReader.isOpen();
            if (open == null) return "begun (no infection gate in this pack: from the first night)";
            if (!open) return "not begun yet: no infected appear on their own (Spore's ruins still hold some)";
            long start = GateReader.startDay();
            if (start == -2) return "begun";
            if (start < 1) return "begun (the infection gate is off: from the first night)";
            if (maid.getServer() == null) return "begun on day " + start;
            long today = Math.floorDiv(maid.getServer().overworld().getDayTime(), 24000L) + 1, ago = today - start; // the gate's own day count
            return "begun on day " + start + (ago <= 0 ? ", today" : ago == 1 ? ", yesterday" : ", " + ago + " days ago");
        }

        static String infected(EntityMaid maid) {
            List<LivingEntity> found = new ArrayList<>(maid.level().getEntitiesOfClass(LivingEntity.class, maid.getBoundingBox().inflate(RANGE),
                    e -> e.isAlive() && e instanceof Enemy && "spore".equals(BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getNamespace())
                            && e.distanceToSqr(maid) <= (double) RANGE * RANGE));
            if (found.isEmpty()) return "none";
            found.sort(Comparator.comparingDouble(e -> e.distanceToSqr(maid)));
            Map<String, Integer> counts = new LinkedHashMap<>();
            for (LivingEntity e : found) counts.merge(e.getName().getString(), 1, Integer::sum);
            StringBuilder b = new StringBuilder();
            counts.forEach((name, n) -> b.append(b.length() > 0 ? ", " : "").append(n).append(' ').append(name));
            LivingEntity near = found.getFirst();
            return b + "; the nearest " + Math.round(Math.sqrt(near.distanceToSqr(maid))) + " blocks "
                    + direction(near.getX() - maid.getX(), near.getZ() - maid.getZ());
        }

        static String hiveminds(EntityMaid maid) {
            var type = BuiltInRegistries.ENTITY_TYPE.getOptional(PROTO).orElse(null);
            if (type == null || !(maid.level() instanceof ServerLevel level)) return "unknown";
            List<Entity> protos = new ArrayList<>();
            for (Entity e : level.getAllEntities()) if (e.getType() == type && e.isAlive()) protos.add(e);
            if (protos.isEmpty()) return "none";
            protos.sort(Comparator.comparingDouble(e -> e.distanceToSqr(maid)));
            Entity near = protos.getFirst();
            return protos.size() + "; the nearest " + Math.round(Math.sqrt(near.distanceToSqr(maid))) + " blocks "
                    + direction(near.getX() - maid.getX(), near.getZ() - maid.getZ());
        }

        static String mycelium(EntityMaid maid) {
            Holder<MobEffect> effect = maid.level().registryAccess().registryOrThrow(Registries.MOB_EFFECT).getHolder(MYCELIUM).orElse(null);
            if (effect == null) return "unknown";
            ServerPlayer owner = owner(maid);
            return "she " + infection(maid, effect) + "; her master " + (owner == null ? "not online" : infection(owner, effect));
        }

        private static String infection(LivingEntity e, Holder<MobEffect> effect) {
            MobEffectInstance i = e.getEffect(effect);
            return i == null ? "isn't infected" : "is infected (level " + (i.getAmplifier() + 1) + ")";
        }
    }

    /** packfixes' Spore infection gate, by reflection (no compile dependency); null results when packfixes isn't there. */
    static final class GateReader {
        private static java.lang.reflect.Method isOpen, startDay;
        private static boolean looked;

        private GateReader() {}

        private static synchronized void look() {
            if (looked) return;
            looked = true;
            if (!ModList.get().isLoaded("packfixes")) return;
            try {
                Class<?> gate = Class.forName("local.packfixes.sporegate.Gate");
                isOpen = gate.getMethod("isOpen");
                try {
                    startDay = gate.getMethod("startDay"); // packfixes 1.29.0 and later
                } catch (NoSuchMethodException e) {
                    startDay = null;
                }
            } catch (ReflectiveOperationException | LinkageError e) {
                MaidBrain.LOG.warn("Maid Brain: can't read packfixes' infection gate ({})", e.toString());
            }
        }

        @Nullable
        static Boolean isOpen() {
            look();
            try {
                return isOpen == null ? null : (Boolean) isOpen.invoke(null);
            } catch (ReflectiveOperationException e) {
                return null;
            }
        }

        /** The start day, -1 when not started, or -2 when packfixes can't say (an older version). */
        static long startDay() {
            look();
            try {
                return startDay == null ? -2 : (Long) startDay.invoke(null);
            } catch (ReflectiveOperationException e) {
                return -2;
            }
        }
    }

    /** Legendary Survival Overhaul, through its API and its attachment accessors. */
    static final class Survival {
        private Survival() {}

        static void register(GameContextRegister register) {
            register.registerCategory(SURVIVAL, "Survival: her master's body temperature, thirst and hurt body parts; the air temperature where she is", false);
            register.registerContext(SURVIVAL, item("maidbrain_air_temperature", "Air where she is", Survival::air));
            register.registerContext(SURVIVAL, item("maidbrain_master_temperature", "Master's body temperature", Survival::masterTemperature));
            register.registerContext(SURVIVAL, item("maidbrain_master_thirst", "Master's thirst", Survival::masterThirst));
            register.registerContext(SURVIVAL, item("maidbrain_master_injuries", "Master's hurt body parts", Survival::masterInjuries));
        }

        static String temperature(sfiomn.legendarysurvivaloverhaul.api.temperature.TemperatureEnum t) {
            return switch (t) {
                case FROSTBITE -> "freezing (frostbite)";
                case COLD -> "cold";
                case NORMAL -> "comfortable";
                case HOT -> "hot";
                case HEAT_STROKE -> "scorching (heat stroke)";
            };
        }

        static String air(EntityMaid maid) {
            float t = sfiomn.legendarysurvivaloverhaul.api.temperature.TemperatureUtil.getWorldTemperature(maid.level(), maid.blockPosition());
            return temperature(sfiomn.legendarysurvivaloverhaul.api.temperature.TemperatureEnum.get(t));
        }

        static String masterTemperature(EntityMaid maid) {
            ServerPlayer p = owner(maid);
            if (p == null) return "unknown (not online)";
            return temperature(sfiomn.legendarysurvivaloverhaul.util.AttachmentUtil.getTempAttachment(p).getTemperatureEnum());
        }

        static String masterThirst(EntityMaid maid) {
            ServerPlayer p = owner(maid);
            if (p == null) return "unknown (not online)";
            int h = sfiomn.legendarysurvivaloverhaul.util.AttachmentUtil.getThirstAttachment(p).getHydrationLevel();
            return "hydration " + h + " of 20" + (h <= 6 ? " (thirsty)" : "");
        }

        static String masterInjuries(EntityMaid maid) {
            ServerPlayer p = owner(maid);
            if (p == null) return "unknown (not online)";
            var body = sfiomn.legendarysurvivaloverhaul.util.AttachmentUtil.getBodyDamageAttachment(p);
            List<String> hurt = new ArrayList<>();
            for (var part : sfiomn.legendarysurvivaloverhaul.api.bodydamage.BodyPartEnum.values()) {
                float ratio = body.getBodyPartHealthRatio(part);
                if (ratio < 0.99f) hurt.add(words(part.name()) + " " + Math.round(ratio * 100) + "%");
            }
            return hurt.isEmpty() ? "none" : String.join(", ", hurt);
        }
    }

    /** For the self-test: a value by key. */
    /**
     * 0.17.0, the routine sensor season(): "Spring", "Summer", "Autumn" or "Winter" from Ecliptic Seasons, else "none"
     * (no seasons in this world or without the mod).
     */
    /** 0.24.0, for the outcome log: the solar term's name (Ecliptic Seasons' own, "GRAIN_BUDS"), or null without the mod or seasons. */
    @org.jetbrains.annotations.Nullable
    public static String solarTerm(EntityMaid maid) {
        if (!net.neoforged.fml.ModList.get().isLoaded("eclipticseasons")) return null;
        try {
            return Seasons.term(maid);
        } catch (RuntimeException | LinkageError e) {
            return null;
        }
    }

    public static String seasonName(EntityMaid maid) {
        if (!net.neoforged.fml.ModList.get().isLoaded("eclipticseasons")) return "none";
        try {
            return Seasons.mainSeason(maid);
        } catch (RuntimeException | LinkageError e) {
            return "none";
        }
    }

    public static String valueFor(String key, EntityMaid maid) {
        return switch (key) {
            case "maidbrain_season" -> Seasons.season(maid);
            case "maidbrain_spore_outbreak" -> Spore.outbreak(maid);
            case "maidbrain_spore_infected" -> Spore.infected(maid);
            case "maidbrain_spore_hiveminds" -> Spore.hiveminds(maid);
            case "maidbrain_spore_mycelium" -> Spore.mycelium(maid);
            case "maidbrain_air_temperature" -> Survival.air(maid);
            case "maidbrain_master_temperature" -> Survival.masterTemperature(maid);
            case "maidbrain_master_thirst" -> Survival.masterThirst(maid);
            case "maidbrain_master_injuries" -> Survival.masterInjuries(maid);
            default -> throw new IllegalArgumentException(key);
        };
    }
}
