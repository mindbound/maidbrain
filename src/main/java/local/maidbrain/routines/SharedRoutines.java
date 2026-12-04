package local.maidbrain.routines;

import local.maidbrain.MaidBrain;
import local.maidbrain.net.RoutinePayloads;
import local.maidbrain.routine.Calls;
import local.maidbrain.routine.Program;
import local.maidbrain.routine.ProgramJson;
import net.neoforged.fml.loading.FMLPaths;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

/**
 * 0.26.4 (phase 3's part 7): routines shared between worlds, in a folder of the game's config
 * ({@code config/maidbrain/routines}), one {@code .json} a routine, as the editor writes it; any {@code .json} put there
 * by hand counts too (named by its "routine", else by its file's name). Sharing a routine writes the routines it calls
 * with it; importing one brings in the routines it calls that the world doesn't have (the user's choice, 2026-12-04).
 */
public final class SharedRoutines {
    private SharedRoutines() {}

    /** At most this many files are read. */
    static final int MAX_FILES = 256;

    /** One shared routine: its name, its file and its JSON. */
    public record Shared(String name, Path file, String json) {}

    public static Path folder() {
        return FMLPaths.CONFIGDIR.get().resolve("maidbrain").resolve("routines");
    }

    /** Every routine in the folder, by name (one per name: the first file in name order), sorted by name. */
    public static List<Shared> all() {
        Path dir = folder();
        if (!Files.isDirectory(dir)) return List.of();
        Map<String, Shared> out = new LinkedHashMap<>();
        try (Stream<Path> files = Files.list(dir)) {
            for (Path f : files.filter(x -> x.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".json")).sorted().limit(MAX_FILES).toList()) {
                try {
                    if (Files.size(f) > RoutinePayloads.MAX_JSON) continue;
                    String json = Files.readString(f, StandardCharsets.UTF_8);
                    Program p = ProgramJson.read(json).program();
                    if (p == null) continue;
                    String stem = f.getFileName().toString().replaceAll("(?i)\\.json$", "");
                    String name = p.name != null && !p.name.isBlank() ? p.name.trim() : stem;
                    out.putIfAbsent(RoutineStore.key(name), new Shared(name, f, json));
                } catch (IOException | RuntimeException e) {
                    MaidBrain.LOG.warn("Maid Brain: couldn't read the shared routine {}", f, e);
                }
            }
        } catch (IOException e) {
            MaidBrain.LOG.warn("Maid Brain: couldn't list the shared routines in {}", dir, e);
        }
        List<Shared> list = new ArrayList<>(out.values());
        list.sort(Comparator.comparing(s -> s.name().toLowerCase(Locale.ROOT)));
        return list;
    }

    @Nullable
    public static Shared find(String name) {
        for (Shared s : all()) if (RoutineStore.key(s.name()).equals(RoutineStore.key(name))) return s;
        return null;
    }

    /** A file name for a routine's name: what Windows won't take turned into "_". */
    public static String fileName(String name) {
        String n = name.trim().replaceAll("[<>:\"/\\\\|?*\\p{Cntrl}]", "_");
        while (n.endsWith(".") || n.endsWith(" ")) n = n.substring(0, n.length() - 1);
        if (n.isEmpty()) n = "routine";
        if (n.length() > 64) n = n.substring(0, 64);
        return n + ".json";
    }

    /** Writes a routine (its name written in) to the folder: the file it's in already, else one by its name; whether it replaced one. */
    public static boolean write(String name, String json) throws IOException {
        Program p = ProgramJson.read(json).program();
        if (p == null) throw new IOException("\"" + name + "\" can't be read");
        p.name = name;
        Shared before = find(name);
        Path f = before != null ? before.file() : folder().resolve(fileName(name));
        Files.createDirectories(folder());
        Files.writeString(f, ProgramJson.write(p), StandardCharsets.UTF_8);
        return before != null;
    }

    /** The routine and every routine it calls, in turn, through these routines: the routine first. */
    public static List<String> withCalled(String name, Calls.Routines rs) {
        List<String> out = new ArrayList<>();
        List<String> todo = new ArrayList<>(List.of(name));
        while (!todo.isEmpty() && out.size() < 64) {
            String n = todo.removeFirst();
            Calls.Found f = rs.find(n);
            if (f == null || out.stream().anyMatch(x -> RoutineStore.key(x).equals(RoutineStore.key(f.name())))) continue;
            out.add(f.name());
            Program p = ProgramJson.read(f.json()).program();
            if (p != null) todo.addAll(Calls.called(p));
        }
        return out;
    }

    /** What sharing or importing came to: whether it was done, what to say, the routine's name here, the problems found. */
    public record Done(boolean ok, String text, String name, List<local.maidbrain.routine.Problem> problems) {}

    /** Shares a routine of her household and every routine it calls (as they are now, by the names they have now). */
    public static Done share(com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid maid, String name) {
        RoutineStore s = RoutineTools.store(maid);
        java.util.UUID owner = maid.getOwnerUUID();
        if (s == null || owner == null) return new Done(false, "No household routines.", "", List.of());
        RoutineStore.Entry e = s.find(owner, name);
        if (e == null) return new Done(false, "There's no routine called \"" + name + "\".", "", List.of());
        List<String> names = withCalled(e.name(), Runner.routines(maid));
        List<String> replaced = new ArrayList<>();
        try {
            for (String n : names) {
                RoutineStore.Entry en = s.current(owner, n);
                if (en != null && write(en.name(), RoutineTools.namesNow(maid, en.now().json()))) replaced.add(en.name());
            }
        } catch (IOException x) {
            return new Done(false, "Not shared: " + x.getMessage() + ".", e.name(), List.of());
        }
        return new Done(true, said(names, replaced), e.name(), List.of());
    }

    /**
     * A shared routine into her household, after the routines it calls that the household doesn't have (under their own
     * names, so its calls find them), each once what it calls in turn is there; those it has are left as they are (a
     * call that no longer fits them is the checker's error, said with the rest). 0.26.5 (the user's choice): a routine
     * of its name here gets it as its next version (its History keeps the one before); it was "Name (2)" beside it.
     */
    public static Done importShared(com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid maid, String name) {
        RoutineStore s = RoutineTools.store(maid);
        java.util.UUID owner = maid.getOwnerUUID();
        if (s == null || owner == null) return new Done(false, "No household routines.", "", List.of());
        Shared sh = find(name);
        if (sh == null) return new Done(false, "There's no shared routine called \"" + name + "\" any more.", "", List.of());
        Calls.Routines folder = routines();
        List<String> all = withCalled(sh.name(), folder);
        List<String> brought = new ArrayList<>(), kept = new ArrayList<>(), notes = new ArrayList<>();
        List<local.maidbrain.routine.Problem> problems = new ArrayList<>();
        List<Calls.Found> pending = new ArrayList<>();
        for (String n : all.subList(1, all.size())) {
            if (s.find(owner, n) != null) kept.add(s.find(owner, n).name());
            else pending.add(folder.find(n));
        }
        for (int pass = 0; pass < 64 && !pending.isEmpty(); pass++) {
            boolean progress = false;
            for (java.util.Iterator<Calls.Found> it = pending.iterator(); it.hasNext(); ) {
                Calls.Found f = it.next();
                Program fp = ProgramJson.read(f.json()).program();
                if (fp == null || !Calls.called(fp).stream().allMatch(c -> s.find(owner, c) != null)) continue;
                it.remove();
                progress = true;
                RoutineTools.Saved saved = RoutineTools.save(maid, f.name(), f.json(), RoutineStore.YOU);
                if (saved.saved()) brought.add(f.name());
                else {
                    notes.add("\"" + f.name() + "\" (which it calls) couldn't be brought in: " + saved.text());
                    problems.addAll(saved.problems());
                }
            }
            if (!progress) break;
        }
        for (Calls.Found f : pending) notes.add("\"" + f.name() + "\" (which it calls) couldn't be brought in: what it calls isn't here");
        RoutineStore.Entry here = s.find(owner, sh.name());
        String as = here != null ? here.name() : sh.name();
        int was = here == null ? 0 : here.now().n();
        RoutineTools.Saved saved = RoutineTools.save(maid, as, sh.json(), RoutineStore.YOU);
        problems.addAll(saved.problems());
        RoutineStore.Entry now = s.find(owner, as);
        int n = now == null ? 0 : now.now().n();
        String how = here == null ? "" : n == was ? ": the same as the one here, so nothing changed"
                : " as the next version of the one here (version " + n + "; its History has the one before)";
        StringBuilder text = new StringBuilder(saved.saved() ? "Imported \"" + as + "\" from the shared folder" + how : "Not imported: " + saved.text());
        if (!brought.isEmpty()) text.append(saved.saved() ? ", with " : ". Brought in: ").append(quoted(brought)).append(saved.saved() ? " (which it calls)" : "");
        if (!kept.isEmpty()) text.append(". Already here, left as they are: ").append(quoted(kept));
        text.append(".");
        for (String note : notes) text.append("\n").append(note);
        return new Done(saved.saved(), text.toString(), saved.saved() ? as : "", problems);
    }

    static String quoted(List<String> names) {
        return String.join(", ", names.stream().map(n -> "\"" + n + "\"").toList());
    }

    /** What sharing says: what it wrote, and which files it replaced. */
    public static String said(List<String> names, List<String> replaced) {
        StringBuilder b = new StringBuilder("Shared \"" + names.getFirst() + "\" to config/maidbrain/routines");
        if (names.size() > 1) b.append(", with ").append(String.join(", ", names.subList(1, names.size()).stream().map(n -> "\"" + n + "\"").toList()))
                .append(" (which it calls)");
        if (!replaced.isEmpty()) b.append("; replaced the shared ").append(String.join(", ", replaced.stream().map(n -> "\"" + n + "\"").toList()));
        return b.append(".").toString();
    }

    /** The shared folder as routines to call: by name. */
    public static Calls.Routines routines() {
        List<Shared> all = all();
        return n -> {
            for (Shared s : all) if (RoutineStore.key(s.name()).equals(RoutineStore.key(n))) return new Calls.Found(s.name(), s.json());
            return null;
        };
    }
}
