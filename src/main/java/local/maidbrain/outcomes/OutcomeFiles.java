package local.maidbrain.outcomes;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import local.maidbrain.MaidBrain;
import net.neoforged.fml.ModList;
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
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * The outcome log's files (0.24.0): {@code data/maidbrain/outcomes/<her uuid>.jsonl} in the world, one JSON object a
 * line, written on a thread of its own as her journal is. The first line written to a file in a server's run first
 * drops what is older than {@code outcomes.days} game days (by game time, which a day set by command doesn't move),
 * except a routine's {@code def} lines and Work as steps, which are kept with no limit (the planner's ask, 2026-11-29).
 * A {@code def} line (the routine's JSON) goes in before the first line that names a hash the file doesn't hold yet.
 * 0.24.8 (Planner's want): a {@code version} line ({@code mod}, {@code t}, {@code day}) goes in before the first line a
 * version of Maid Brain writes to a file whose last version line names another (or that has none), so lines can be told
 * apart by the version that wrote them: {@code expected} is her pathfinder's estimate, and 0.24.5 and 0.24.7 changed it.
 * Version lines are kept with no limit, like def lines. 0.25.2: a {@code feedback} line goes when the line it marks goes.
 */
public final class OutcomeFiles {
    private OutcomeFiles() {}

    @Nullable private static ExecutorService io;
    /** Per file, in this server's run: the hashes it holds a def line for (read the first time the file is written to). */
    private static final Map<Path, Set<String>> DEFS = new HashMap<>();
    /** 0.24.8: per file, in this server's run: the version its last version line names ("" for none). */
    private static final Map<Path, String> MODS = new HashMap<>();

    public static Path dir(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT).resolve("data").resolve("maidbrain").resolve("outcomes");
    }

    public static Path file(MinecraftServer server, UUID maid) {
        return dir(server).resolve(maid + ".jsonl");
    }

    /** A routine's JSON, for its def line. */
    /** 0.26.3: with calls, the routine as run with every call filled in ({@code expanded}) and that's steps' hash. */
    record Def(String routine, String hash, String json, @Nullable String expanded, @Nullable String stepsHash) {
        Def(String routine, String hash, String json) {
            this(routine, hash, json, null, null);
        }

        /** What a def line is known by: its hash, and with calls the filled-in steps' hash too (a callee changed: a new def). */
        String key() {
            return expanded == null ? hash : hash + "/" + stepsHash;
        }
    }

    /** Writes a line (and a def line first, if the file has none for its routine's hash yet). */
    static void write(MinecraftServer server, UUID maid, JsonObject line, @Nullable Def def, long now, int days) {
        Path path = file(server, maid);
        String text = line.toString() + "\n";
        long day = line.has("day") && line.get("day").isJsonPrimitive() ? line.get("day").getAsLong() : -1;
        String mod = modVersion();
        executor().execute(() -> append(path, text, def, now, days, mod, day));
    }

    /** 0.24.8: Maid Brain's version, as its mods.toml gives it. */
    public static String modVersion() {
        return ModList.get() == null ? "?" : ModList.get().getModContainerById(MaidBrain.MODID).map(c -> c.getModInfo().getVersion().toString()).orElse("?");
    }

    private static void append(Path path, String text, @Nullable Def def, long now, int days, String mod, long day) {
        try {
            Set<String> defs;
            boolean first;
            synchronized (OutcomeFiles.class) {
                defs = DEFS.get(path);
                first = defs == null;
                if (first) {
                    defs = java.util.Collections.synchronizedSet(new HashSet<>());
                    DEFS.put(path, defs);
                }
            }
            if (first) {
                String[] last = {""};
                prune(path, now, days, defs, last);
                synchronized (OutcomeFiles.class) {
                    MODS.put(path, last[0]);
                }
            }
            Files.createDirectories(path.getParent());
            StringBuilder sb = new StringBuilder();
            boolean newVersion;
            synchronized (OutcomeFiles.class) {
                newVersion = !mod.equals(MODS.get(path));
                if (newVersion) MODS.put(path, mod);
            }
            if (newVersion) {
                JsonObject vl = new JsonObject();
                vl.addProperty("v", Outcomes.V);
                vl.addProperty("kind", "version");
                vl.addProperty("mod", mod);
                vl.addProperty("t", now);
                if (day >= 0) vl.addProperty("day", day);
                sb.append(vl).append('\n');
            }
            if (def != null && !def.hash().isEmpty() && defs.add(def.key())) {
                JsonObject d = new JsonObject();
                d.addProperty("v", Outcomes.V);
                d.addProperty("kind", "def");
                d.addProperty("t", now);
                d.addProperty("routine", def.routine());
                d.addProperty("hash", def.hash());
                d.addProperty("json", def.json());
                if (def.expanded() != null) { // 0.26.3 (Planner's ask): what ran, with its calls filled in
                    d.addProperty("steps_hash", def.stepsHash());
                    d.addProperty("expanded", def.expanded());
                }
                sb.append(d).append('\n');
            }
            sb.append(text);
            Files.writeString(path, sb.toString(), StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException | RuntimeException e) {
            MaidBrain.LOG.warn("Maid Brain: couldn't write to the outcome log {}", path, e);
        }
    }

    /**
     * Drops lines older than {@code days} game days (their {@code t}), keeping def lines and Work as steps; collects the
     * hashes the file has def lines for. Rewrites the file only when something went.
     */
    public static int prune(Path path, long now, int days, Set<String> defs) throws IOException {
        return prune(path, now, days, defs, new String[1]);
    }

    /**
     * ... and gives the version its last version line names in {@code lastMod[0]} (0.24.8; kept with no limit, as defs).
     * 0.25.2: a {@code feedback} line (her master's mark) is kept exactly as long as the line its {@code on} names, not by
     * its own age: a mark made days after its outcome no longer outlives it, and a mark on a Work as step stays with it.
     */
    public static int prune(Path path, long now, int days, Set<String> defs, String[] lastMod) throws IOException {
        if (!Files.isRegularFile(path)) return 0;
        List<String> lines = Files.readAllLines(path, StandardCharsets.UTF_8);
        List<String> kept = new ArrayList<>(lines.size());
        List<String> marks = new ArrayList<>(); // feedback lines, by the index in kept they stand at
        List<String> marksOn = new ArrayList<>();
        Set<String> keptIds = new HashSet<>();
        long oldest = now - days * 24000L;
        int dropped = 0;
        for (String line : lines) {
            if (line.isBlank()) continue;
            JsonObject o;
            try {
                o = JsonParser.parseString(line).getAsJsonObject();
            } catch (RuntimeException e) {
                kept.add(line); // not ours to judge: kept as it is
                continue;
            }
            String kind = str(o, "kind");
            if (kind.equals("version")) {
                lastMod[0] = str(o, "mod");
                kept.add(line);
                continue;
            }
            if (kind.equals("def")) {
                defs.add(o.has("expanded") ? str(o, "hash") + "/" + str(o, "steps_hash") : str(o, "hash"));
                kept.add(line);
                continue;
            }
            if (kind.equals("feedback")) { // judged below, once it is known whether its line stays
                kept.add(null);
                marks.add(line);
                marksOn.add(str(o, "on"));
                continue;
            }
            JsonElement t = o.get("t");
            boolean old = t != null && t.isJsonPrimitive() && t.getAsLong() < oldest;
            if (old && !"work_as".equals(str(o, "op"))) {
                dropped++;
                continue;
            }
            kept.add(line);
            String id = str(o, "id");
            if (!id.isEmpty()) keptIds.add(id);
        }
        List<String> keep = new ArrayList<>(kept.size());
        int mark = 0;
        for (String l : kept) {
            if (l != null) {
                keep.add(l);
                continue;
            }
            if (keptIds.contains(marksOn.get(mark))) keep.add(marks.get(mark));
            else dropped++;
            mark++;
        }
        if (dropped > 0) {
            StringBuilder sb = new StringBuilder();
            for (String l : keep) sb.append(l).append('\n');
            Path tmp = path.resolveSibling(path.getFileName() + ".tmp");
            Files.writeString(tmp, sb.toString(), StandardCharsets.UTF_8);
            Files.move(tmp, path, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        }
        return dropped;
    }

    private static String str(JsonObject o, String k) {
        JsonElement e = o.get(k);
        return e == null || !e.isJsonPrimitive() ? "" : e.getAsString();
    }

    /**
     * Her log follows her to a new UUID (TLM's film brings a dead maid back as a new entity), as her journal does: the
     * old lines first, then anything already written under the new UUID.
     */
    public static void move(MinecraftServer server, UUID from, UUID to) {
        if (from.equals(to)) return;
        flush();
        TrackRecord.forget(from); // 0.25.0: read again from the moved file
        TrackRecord.forget(to);
        Path a = file(server, from), b = file(server, to);
        try {
            if (!Files.isRegularFile(a)) return;
            String old = Files.readString(a, StandardCharsets.UTF_8);
            String now = Files.isRegularFile(b) ? Files.readString(b, StandardCharsets.UTF_8) : "";
            Files.createDirectories(b.getParent());
            Files.writeString(b, old + now, StandardCharsets.UTF_8);
            Files.deleteIfExists(a);
            synchronized (OutcomeFiles.class) {
                DEFS.remove(a);
                DEFS.remove(b);
                MODS.remove(a);
                MODS.remove(b);
            }
        } catch (IOException e) {
            MaidBrain.LOG.warn("Maid Brain: couldn't move an outcome log from {} to {}", from, to, e);
        }
    }

    /** Waits for the lines written so far to reach the disk. */
    public static void flush() {
        ExecutorService ex;
        synchronized (OutcomeFiles.class) {
            ex = io;
        }
        if (ex == null) return;
        try {
            ex.submit(() -> {}).get(10, TimeUnit.SECONDS);
        } catch (Exception e) {
            MaidBrain.LOG.warn("Maid Brain: waiting for the outcome log took too long", e);
        }
    }

    /** At server stop: write everything; the next world has its own files. */
    public static void stop() {
        ExecutorService ex;
        synchronized (OutcomeFiles.class) {
            ex = io;
            io = null;
        }
        if (ex != null) {
            ex.shutdown();
            try {
                if (!ex.awaitTermination(10, TimeUnit.SECONDS)) MaidBrain.LOG.warn("Maid Brain: outcome lines still unwritten at shutdown");
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        synchronized (OutcomeFiles.class) {
            DEFS.clear();
        }
        Outcomes.clear();
    }

    /** For the self-test: the file's lines as JSON (after the writes so far). */
    public static List<JsonObject> read(MinecraftServer server, UUID maid) {
        flush();
        List<JsonObject> out = new ArrayList<>();
        Path path = file(server, maid);
        if (!Files.isRegularFile(path)) return out;
        try {
            for (String line : Files.readAllLines(path, StandardCharsets.UTF_8)) {
                if (line.isBlank()) continue;
                try {
                    out.add(JsonParser.parseString(line).getAsJsonObject());
                } catch (RuntimeException ignored) {
                }
            }
        } catch (IOException e) {
            MaidBrain.LOG.warn("Maid Brain: couldn't read the outcome log {}", path, e);
        }
        return out;
    }

    /** For the self-test: the next write to this file prunes it again (as at the first write of a run). */
    public static void forget(MinecraftServer server, UUID maid) {
        flush();
        TrackRecord.forget(maid);
        synchronized (OutcomeFiles.class) {
            DEFS.remove(file(server, maid));
            MODS.remove(file(server, maid));
        }
    }

    private static synchronized ExecutorService executor() {
        if (io == null) {
            io = Executors.newSingleThreadExecutor(r -> {
                Thread t = new Thread(r, "Maid Brain outcome log");
                t.setDaemon(true);
                return t;
            });
        }
        return io;
    }
}
