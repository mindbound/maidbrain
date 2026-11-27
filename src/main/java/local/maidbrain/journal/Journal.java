package local.maidbrain.journal;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import local.maidbrain.MaidBrain;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Each maid's journal: what she was told, saw, what happened to her, what she felt and thought, and her diary. One
 * JSON Lines file per maid in the world, {@code data/maidbrain/journal/<her uuid>.jsonl}, one entry per line, only ever
 * added to. Plain text, so her master can read it outside the game too. Loaded on first use and kept in memory; new
 * lines are written in order on a background thread ({@link #flush} waits for them).
 *
 * <p>Writers: Maid Brain's sensors ({@link JournalSensors}, from the reports), her AI ({@link JournalTools}, the
 * {@code journal_write} tool) and her end-of-day diary ({@link Diary}). Readers: her context in every message
 * ({@link JournalContext}), her search tools, and the Journal view in Maid Brain's screen (read only).
 */
public final class Journal {
    /** told: heard from someone; saw: noticed around her; happened: to her; felt; thought: her conclusions; diary. */
    public static final List<String> KINDS = List.of("told", "saw", "happened", "felt", "thought", "diary");
    /** Kinds her AI and her diary may write as entries (the diary paragraph is the diary's own). */
    public static final Set<String> ENTRY_KINDS = Set.of("told", "saw", "happened", "felt", "thought");
    /** sensor: Maid Brain's reports; self: her AI through journal_write; diary: her end-of-day diary. */
    public static final String SENSOR = "sensor", SELF = "self", DIARY = "diary";
    public static final int MAX_TEXT = 500, MAX_DIARY = 1500;
    static final int TICKS_PER_DAY = 24000;

    /**
     * One entry. {@code n} counts from 1 in her journal; {@code day} is the world's day number (from 1) and
     * {@code clock} the time of day on the game clock when it was written; {@code gameTime} the game's tick count;
     * {@code real} the real time (seconds since 1970). {@code dim} and {@code pos}: where she was, when it matters.
     */
    public record Entry(int n, long gameTime, long day, String clock, String kind, String source, String text, int importance,
                        @Nullable String dim, @Nullable BlockPos pos, long real) {
        public boolean isDiary() {
            return "diary".equals(kind);
        }
    }

    private static final Map<UUID, List<Entry>> CACHE = new HashMap<>();
    @Nullable private static ExecutorService io;

    private Journal() {}

    public static Path dir(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT).resolve("data").resolve("maidbrain").resolve("journal");
    }

    public static Path file(MinecraftServer server, UUID maid) {
        return dir(server).resolve(maid + ".jsonl");
    }

    /** Her journal, oldest first. */
    public static synchronized List<Entry> entries(MinecraftServer server, UUID maid) {
        return List.copyOf(load(server, maid));
    }

    public static synchronized int size(MinecraftServer server, UUID maid) {
        return load(server, maid).size();
    }

    private static List<Entry> load(MinecraftServer server, UUID maid) {
        return CACHE.computeIfAbsent(maid, id -> read(file(server, id)));
    }

    /** Adds an entry where she is now, dated by the overworld's clock. */
    public static Entry add(EntityMaid maid, String kind, String source, String text, int importance, boolean withPlace) {
        MinecraftServer server = maid.getServer();
        if (server == null) throw new IllegalStateException("not on a server");
        return add(server, maid.getUUID(), kind, source, text, importance,
                withPlace ? maid.level().dimension().location().toString() : null, withPlace ? maid.blockPosition() : null);
    }

    public static synchronized Entry add(MinecraftServer server, UUID maid, String kind, String source, String text, int importance,
                                         @Nullable String dim, @Nullable BlockPos pos) {
        List<Entry> list = load(server, maid);
        long dayTime = server.overworld().getDayTime();
        int max = "diary".equals(kind) ? MAX_DIARY : MAX_TEXT;
        Entry e = new Entry(list.size() + 1, server.overworld().getGameTime(), day(dayTime), clock(dayTime),
                KINDS.contains(kind) ? kind : "thought", source, clean(text, max), Math.max(1, Math.min(5, importance)),
                dim, pos, System.currentTimeMillis() / 1000);
        list.add(e);
        String line = toJson(e).toString() + "\n";
        Path path = file(server, maid);
        executor().execute(() -> append(path, line));
        return e;
    }

    /**
     * Moves a journal to her new UUID: TLM's film brings a dead maid back as a new entity (with her data but a new
     * UUID), and her journal comes back with her. Anything already written under the new UUID follows the old journal.
     */
    public static synchronized void move(MinecraftServer server, UUID from, UUID to) {
        if (from.equals(to)) return;
        flush();
        List<Entry> old = load(server, from);
        if (old.isEmpty()) return;
        List<Entry> merged = new ArrayList<>(old);
        merged.addAll(load(server, to));
        List<Entry> renumbered = new ArrayList<>(merged.size());
        for (int i = 0; i < merged.size(); i++) {
            Entry e = merged.get(i);
            renumbered.add(new Entry(i + 1, e.gameTime(), e.day(), e.clock(), e.kind(), e.source(), e.text(), e.importance(), e.dim(), e.pos(), e.real()));
        }
        StringBuilder sb = new StringBuilder();
        for (Entry e : renumbered) sb.append(toJson(e)).append('\n');
        try {
            Files.createDirectories(dir(server));
            Files.writeString(file(server, to), sb.toString(), StandardCharsets.UTF_8);
            Files.deleteIfExists(file(server, from));
        } catch (IOException e) {
            MaidBrain.LOG.warn("Maid Brain: couldn't move a journal from {} to {}", from, to, e);
            return;
        }
        CACHE.put(to, renumbered);
        CACHE.remove(from);
    }

    /** Waits for the lines written so far to reach the disk. */
    public static void flush() {
        ExecutorService ex;
        synchronized (Journal.class) {
            ex = io;
        }
        if (ex == null) return;
        try {
            ex.submit(() -> {}).get(10, TimeUnit.SECONDS);
        } catch (Exception e) {
            MaidBrain.LOG.warn("Maid Brain: waiting for the journal files took too long", e);
        }
    }

    /** At server stop: write everything, forget the cache (the next world has its own journals). */
    public static void stop() {
        ExecutorService ex;
        synchronized (Journal.class) {
            ex = io;
            io = null;
        }
        if (ex != null) {
            ex.shutdown();
            try {
                if (!ex.awaitTermination(10, TimeUnit.SECONDS)) MaidBrain.LOG.warn("Maid Brain: journal lines still unwritten at shutdown");
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        synchronized (Journal.class) {
            CACHE.clear();
        }
    }

    /** For the self-test: forget what's loaded, so the next read comes from the files. */
    public static void reload() {
        flush();
        synchronized (Journal.class) {
            CACHE.clear();
        }
    }

    private static synchronized ExecutorService executor() {
        if (io == null) {
            io = Executors.newSingleThreadExecutor(r -> {
                Thread t = new Thread(r, "Maid Brain journal");
                t.setDaemon(true);
                return t;
            });
        }
        return io;
    }

    private static void append(Path path, String line) {
        try {
            Files.createDirectories(path.getParent());
            Files.writeString(path, line, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            MaidBrain.LOG.warn("Maid Brain: couldn't write to the journal {}", path, e);
        }
    }

    private static List<Entry> read(Path path) {
        List<Entry> out = new ArrayList<>();
        if (!Files.isRegularFile(path)) return out;
        try {
            int bad = 0;
            for (String line : Files.readAllLines(path, StandardCharsets.UTF_8)) {
                if (line.isBlank()) continue;
                try {
                    out.add(fromJson(JsonParser.parseString(line).getAsJsonObject(), out.size() + 1));
                } catch (RuntimeException e) {
                    bad++;
                }
            }
            if (bad > 0) MaidBrain.LOG.warn("Maid Brain: skipped {} unreadable lines in the journal {}", bad, path);
        } catch (IOException e) {
            MaidBrain.LOG.warn("Maid Brain: couldn't read the journal {}", path, e);
        }
        return out;
    }

    static JsonObject toJson(Entry e) {
        JsonObject o = new JsonObject();
        o.addProperty("n", e.n());
        o.addProperty("day", e.day());
        o.addProperty("clock", e.clock());
        o.addProperty("kind", e.kind());
        o.addProperty("source", e.source());
        o.addProperty("importance", e.importance());
        o.addProperty("text", e.text());
        if (e.dim() != null) o.addProperty("dim", e.dim());
        if (e.pos() != null) {
            JsonArray p = new JsonArray();
            p.add(e.pos().getX());
            p.add(e.pos().getY());
            p.add(e.pos().getZ());
            o.add("pos", p);
        }
        o.addProperty("gameTime", e.gameTime());
        o.addProperty("real", e.real());
        return o;
    }

    static Entry fromJson(JsonObject o, int fallbackN) {
        BlockPos pos = null;
        if (o.has("pos") && o.get("pos").isJsonArray()) {
            JsonArray p = o.getAsJsonArray("pos");
            pos = new BlockPos(p.get(0).getAsInt(), p.get(1).getAsInt(), p.get(2).getAsInt());
        }
        return new Entry(o.has("n") ? o.get("n").getAsInt() : fallbackN, opt(o, "gameTime", 0L), opt(o, "day", 1L),
                str(o, "clock", ""), str(o, "kind", "thought"), str(o, "source", SELF), str(o, "text", ""),
                (int) opt(o, "importance", 2L), o.has("dim") ? o.get("dim").getAsString() : null, pos, opt(o, "real", 0L));
    }

    private static long opt(JsonObject o, String k, long d) {
        JsonElement e = o.get(k);
        return e == null || !e.isJsonPrimitive() ? d : e.getAsLong();
    }

    private static String str(JsonObject o, String k, String d) {
        JsonElement e = o.get(k);
        return e == null || !e.isJsonPrimitive() ? d : e.getAsString();
    }

    /** The world's day number, from 1. */
    public static long day(long dayTime) {
        return dayTime / TICKS_PER_DAY + 1;
    }

    /** The game clock: day time 0 is 06:00. */
    public static String clock(long dayTime) {
        long t = Math.floorMod(dayTime, TICKS_PER_DAY);
        long hour = (t / 1000 + 6) % 24;
        long minute = (t % 1000) * 60 / 1000;
        return String.format(java.util.Locale.ROOT, "%02d:%02d", hour, minute);
    }

    public static long today(MinecraftServer server) {
        return day(server.overworld().getDayTime());
    }

    /** One paragraph at most {@code max} characters: no control characters, runs of spaces folded, blank lines kept single. */
    public static String clean(String s, int max) {
        if (s == null) return "";
        String t = s.replace("\r", "").replaceAll("[\\p{Cntrl}&&[^\n]]", " ").replaceAll("[ \t]+", " ")
                .replaceAll(" *\n *", "\n").replaceAll("\n{3,}", "\n\n").trim();
        return t.length() <= max ? t : t.substring(0, max - 1).trim() + "…";
    }
}
