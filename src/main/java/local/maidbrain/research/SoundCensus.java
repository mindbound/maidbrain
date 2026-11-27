package local.maidbrain.research;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import local.maidbrain.MaidBrain;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.VanillaGameEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A research tool for step 8 (her senses): which sounds and game events the server sees at all, how often, how loud,
 * from what, and how close to a maid; the level events (block breaking, dispensers, doors of old, ...: the client turns
 * them into sounds and particles); and (in single player, where the client runs in the same game) which sounds only
 * the client plays. {@code /maidbrain census start}, play for a while, {@code /maidbrain census stop}: the summary goes
 * to {@code logs/maidbrain-census-<time>.txt}. Nothing is recorded while it isn't running; it changes nothing in the game.
 */
public final class SoundCensus {
    /** Server sounds ({@code PlayLevelSoundEvent}), level events ({@code ServerLevel.levelEvent}), game events
     *  ({@code VanillaGameEvent}), sounds the client played. */
    enum Kind { SERVER_SOUND, LEVEL_EVENT, GAME_EVENT, CLIENT_SOUND }

    static final int MAX_KEYS = 4000, SAMPLES = 4;
    static final double NEAR_MAID = 32;

    /** One kind of sound: how often, how loud, from what, how near a maid. */
    static final class Stat {
        final Kind kind;
        final String id, category;
        long count, nearMaid;
        double volume, nearest = Double.MAX_VALUE;
        final Set<String> sources = new TreeSet<>();
        /** Client sounds: how many of each kind ("loop", "plain", ...), since one sound can be played both ways (0.12.0). */
        final Map<String, Long> kinds = new TreeMap<>();

        Stat(Kind kind, String id, String category) {
            this.kind = kind;
            this.id = id;
            this.category = category;
        }

        synchronized void add(float vol, @Nullable String source, double maidDistance) {
            count++;
            volume += vol;
            if (kind == Kind.CLIENT_SOUND) {
                String k = source == null ? "plain" : source;
                if (kinds.containsKey(k) || kinds.size() < SAMPLES) kinds.merge(k, 1L, Long::sum);
            } else if (source != null && sources.size() < SAMPLES) sources.add(source);
            if (maidDistance < nearest) nearest = maidDistance;
            if (maidDistance <= NEAR_MAID) nearMaid++;
        }
    }

    private static volatile boolean running;
    private static volatile long startedNanos;
    private static final Map<String, Stat> STATS = new ConcurrentHashMap<>();
    /** The maids in each level (refreshed every second while running), for the distance to the nearest. */
    private static final Map<ResourceKey<Level>, List<Vec3>> MAIDS = new ConcurrentHashMap<>();
    /** {@link LevelEvent}'s names by number. */
    private static volatile Map<Integer, String> levelEventNames;
    private static volatile int dropped;

    private SoundCensus() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(SoundCensus::onCommands);
        NeoForge.EVENT_BUS.addListener(SoundCensus::onSound);
        NeoForge.EVENT_BUS.addListener(SoundCensus::onGameEvent);
        NeoForge.EVENT_BUS.addListener(SoundCensus::onServerTick);
    }

    public static boolean running() {
        return running;
    }

    /** Set by the client (single player): lists the sounds already playing when a census starts (loops, 0.11.1). */
    public static volatile Runnable onStart;

    public static void start() {
        STATS.clear();
        MAIDS.clear();
        dropped = 0;
        startedNanos = System.nanoTime();
        running = true;
        Runnable r = onStart;
        if (r != null) r.run();
    }

    static void record(Kind kind, String id, String category, float volume, @Nullable String source, double maidDistance) {
        if (!running) return;
        String key = kind.ordinal() + "|" + id + "|" + category;
        Stat s = STATS.get(key);
        if (s == null) {
            if (STATS.size() >= MAX_KEYS) {
                dropped++;
                return;
            }
            s = STATS.computeIfAbsent(key, k -> new Stat(kind, id, category));
        }
        s.add(volume, source, maidDistance);
    }

    /** For the client side (single player): a sound the client played, where (null: not placed, like music or the UI). */
    public static void recordClient(ResourceLocation id, String category, @Nullable ResourceKey<Level> dimension, @Nullable Vec3 at) {
        recordClient(id, category, dimension, at, null);
    }

    /** The same, with what kind of sound it is ("loop", "follows something", "playing at start"). */
    public static void recordClient(ResourceLocation id, String category, @Nullable ResourceKey<Level> dimension, @Nullable Vec3 at, @Nullable String notes) {
        record(Kind.CLIENT_SOUND, id.toString(), category, 0f, notes, dimension == null || at == null ? Double.MAX_VALUE : nearestMaid(dimension, at));
    }

    /** From the {@code ServerLevel.levelEvent} mixin: a level event (the client makes sounds or particles of it). */
    public static void onLevelEvent(ServerLevel level, int type, BlockPos pos, int data, @Nullable Entity by, boolean global) {
        if (!running) return;
        String source = by != null ? type(by) : null;
        if (type == LevelEvent.PARTICLES_DESTROY_BLOCK) { // data is the block state broken
            source = BuiltInRegistries.BLOCK.getKey(Block.stateById(data).getBlock()).toString();
        }
        record(Kind.LEVEL_EVENT, levelEventName(type), global ? "global" : "-", 1f, source, nearestMaid(level.dimension(), Vec3.atCenterOf(pos)));
    }

    /** "loop 3; plain 1": each kind with its count. */
    static String kinds(Stat s) {
        synchronized (s) {
            List<String> out = new ArrayList<>();
            s.kinds.forEach((k, n) -> out.add(k + " " + n));
            return String.join("; ", out);
        }
    }

    static String levelEventName(int type) {
        Map<Integer, String> names = levelEventNames;
        if (names == null) {
            names = new HashMap<>();
            for (Field f : LevelEvent.class.getFields()) {
                if (f.getType() == int.class && Modifier.isStatic(f.getModifiers())) {
                    try {
                        names.merge(f.getInt(null), f.getName().toLowerCase(Locale.ROOT), (a, b) -> a + "/" + b);
                    } catch (IllegalAccessException ignored) {
                    }
                }
            }
            levelEventNames = names;
        }
        String name = names.get(type);
        return type + (name == null ? " (not vanilla)" : " " + name);
    }

    static void onSound(PlayLevelSoundEvent event) {
        if (!running || !(event.getLevel() instanceof ServerLevel level)) return;
        String id = event.getSound() == null ? "?" : event.getSound().unwrapKey().map(k -> k.location().toString())
                .orElseGet(() -> event.getSound().value().getLocation().toString());
        Vec3 at;
        String source = null;
        if (event instanceof PlayLevelSoundEvent.AtEntity e) {
            at = e.getEntity().position();
            source = type(e.getEntity());
        } else if (event instanceof PlayLevelSoundEvent.AtPosition p) {
            at = p.getPosition();
        } else {
            return;
        }
        record(Kind.SERVER_SOUND, id, event.getSource().getName(), event.getOriginalVolume(), source, nearestMaid(level.dimension(), at));
    }

    static void onGameEvent(VanillaGameEvent event) {
        if (!running || !(event.getLevel() instanceof ServerLevel level)) return;
        String id = event.getVanillaEvent().unwrapKey().map(k -> k.location().toString()).orElse("?");
        Entity cause = event.getCause();
        record(Kind.GAME_EVENT, id, "-", 1f, cause == null ? null : type(cause), nearestMaid(level.dimension(), event.getEventPosition()));
    }

    static void onServerTick(ServerTickEvent.Post event) {
        if (!running || event.getServer().getTickCount() % 20 != 0) return;
        for (ServerLevel level : event.getServer().getAllLevels()) {
            List<Vec3> list = new ArrayList<>();
            for (EntityMaid m : level.getEntities(EntityTypeTest.forClass(EntityMaid.class), e -> true)) list.add(m.position());
            MAIDS.put(level.dimension(), list);
        }
    }

    static double nearestMaid(ResourceKey<Level> dimension, Vec3 at) {
        double best = Double.MAX_VALUE;
        for (Vec3 m : MAIDS.getOrDefault(dimension, List.of())) best = Math.min(best, m.distanceToSqr(at));
        return best == Double.MAX_VALUE ? best : Math.sqrt(best);
    }

    static String type(Entity e) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString();
    }

    /** Stops and writes the summary; the file, or null if it couldn't be written. */
    @Nullable
    public static Path stop(@Nullable MinecraftServer server) {
        running = false;
        double minutes = Math.max(1e-9, (System.nanoTime() - startedNanos) / 60e9);
        String text = summary(minutes, server == null || !server.isDedicatedServer());
        Path dir = FMLPaths.GAMEDIR.get().resolve("logs");
        Path file = dir.resolve("maidbrain-census-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")) + ".txt");
        try {
            Files.createDirectories(dir);
            Files.writeString(file, text);
            return file;
        } catch (IOException e) {
            MaidBrain.LOG.warn("Maid Brain: couldn't write the sound census", e);
            return null;
        }
    }

    static String summary(double minutes, boolean clientToo) {
        List<Stat> all = new ArrayList<>(STATS.values());
        all.sort(Comparator.comparingLong((Stat s) -> -s.count).thenComparing(s -> s.id));
        StringBuilder sb = new StringBuilder();
        sb.append("Maid Brain sound census, ").append(String.format(Locale.ROOT, "%.1f", minutes)).append(" minutes\n");
        sb.append("Server sounds: every sound the server played (PlayLevelSoundEvent): what a server-side hearing could hear.\n");
        sb.append("Level events: every level event (ServerLevel.levelEvent): the client makes sounds or particles of them; block breaking (2001, with the block) is one.\n");
        sb.append("Game events: every vanilla game event (VanillaGameEvent): steps, blocks, containers, projectiles, ...\n");
        sb.append("Client sounds' kind: loop (keeps playing until stopped: a machine's hum, counted once per start), follows something (moves with it),\n"
                + "playing at start (already playing when the census started: a loop started earlier, counted once).\n");
        sb.append(clientToo ? "Client sounds: sounds the client played (single player); those the server never played are marked client only.\n"
                : "Client sounds: not recorded (dedicated server).\n");
        sb.append("Near maid: how many came from within ").append((int) NEAR_MAID).append(" blocks of a maid; nearest: how close (in blocks) the closest one was to a maid.\n");
        if (dropped > 0) sb.append("(").append(dropped).append(" records not kept: more than ").append(MAX_KEYS).append(" kinds)\n");
        Map<String, Long> serverCounts = new HashMap<>();
        for (Stat s : all) if (s.kind == Kind.SERVER_SOUND) serverCounts.merge(s.id, s.count, Long::sum);
        for (Kind kind : Kind.values()) {
            List<Stat> part = all.stream().filter(s -> s.kind == kind).toList();
            long total = part.stream().mapToLong(s -> s.count).sum();
            sb.append("\n== ").append(switch (kind) {
                case SERVER_SOUND -> "Server sounds";
                case LEVEL_EVENT -> "Level events";
                case GAME_EVENT -> "Game events";
                case CLIENT_SOUND -> "Client sounds";
            }).append(": ").append(part.size()).append(" kinds, ").append(total).append(" in all (")
                    .append(String.format(Locale.ROOT, "%.1f", total / minutes)).append("/min)\n");
            sb.append(switch (kind) {
                case SERVER_SOUND -> "count\t/min\tnear maid\tnearest\tavg volume\tcategory\tsound\tfrom\n";
                case LEVEL_EVENT -> "count\t/min\tnear maid\tnearest\tevent\tscope\tfrom (block broken, or who)\n";
                case GAME_EVENT -> "count\t/min\tnear maid\tnearest\tevent\tcaused by\n";
                case CLIENT_SOUND -> "count\t/min\tnear maid\tnearest\tcategory\tsound\tserver too? (its count there)\tkind\n";
            });
            for (Stat s : part) {
                String perMin = String.format(Locale.ROOT, "%.1f", s.count / minutes);
                String near = s.nearest == Double.MAX_VALUE ? "-" : String.valueOf(Math.round(s.nearest));
                String vol = String.format(Locale.ROOT, "%.2f", s.volume / Math.max(1, s.count));
                sb.append(switch (kind) {
                    case LEVEL_EVENT -> s.count + "\t" + perMin + "\t" + s.nearMaid + "\t" + near + "\t" + s.id + "\t" + s.category + "\t" + String.join(", ", s.sources);
                    case GAME_EVENT -> s.count + "\t" + perMin + "\t" + s.nearMaid + "\t" + near + "\t" + s.id + "\t" + String.join(", ", s.sources);
                    case SERVER_SOUND -> s.count + "\t" + perMin + "\t" + s.nearMaid + "\t" + near + "\t" + vol + "\t" + s.category + "\t" + s.id + "\t"
                            + String.join(", ", s.sources);
                    case CLIENT_SOUND -> s.count + "\t" + perMin + "\t" + s.nearMaid + "\t" + near + "\t" + s.category + "\t" + s.id + "\t"
                            + (serverCounts.containsKey(s.id) ? "yes (" + serverCounts.get(s.id) + ")" : "client only") + "\t" + kinds(s);
                }).append('\n');
            }
        }
        return sb.toString();
    }

    /** {@code /maidbrain census start|stop|status}; anyone may use it (it only counts). */
    static void onCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> d = event.getDispatcher();
        d.register(Commands.literal("maidbrain").then(Commands.literal("census")
                .then(Commands.literal("start").executes(SoundCensus::cmdStart))
                .then(Commands.literal("stop").executes(SoundCensus::cmdStop))
                .then(Commands.literal("status").executes(SoundCensus::cmdStatus))));
    }

    static int cmdStart(CommandContext<CommandSourceStack> c) {
        start();
        c.getSource().sendSuccess(() -> Component.literal("Maid Brain: sound census started. Play as usual; /maidbrain census stop writes the summary."), false);
        return 1;
    }

    static int cmdStop(CommandContext<CommandSourceStack> c) {
        if (!running) {
            c.getSource().sendFailure(Component.literal("Maid Brain: no sound census running (/maidbrain census start)."));
            return 0;
        }
        long kinds = STATS.size(), total = STATS.values().stream().mapToLong(s -> s.count).sum();
        Path file = stop(c.getSource().getServer());
        c.getSource().sendSuccess(() -> Component.literal("Maid Brain: sound census stopped: " + total + " sounds and events of " + kinds + " kinds; "
                + (file == null ? "the file couldn't be written (see the log)." : "summary in logs/" + file.getFileName() + ".")), false);
        return 1;
    }

    static int cmdStatus(CommandContext<CommandSourceStack> c) {
        long total = STATS.values().stream().mapToLong(s -> s.count).sum();
        double minutes = running ? (System.nanoTime() - startedNanos) / 60e9 : 0;
        c.getSource().sendSuccess(() -> Component.literal(running ? String.format(Locale.ROOT, "Maid Brain: sound census running for %.1f minutes, %d so far (%d kinds).",
                minutes, total, STATS.size()) : "Maid Brain: no sound census running."), false);
        return 1;
    }

    /** For the self-test: the summary so far. */
    public static String peek() {
        return summary(Math.max(1e-9, (System.nanoTime() - startedNanos) / 60e9), true);
    }
}
