package local.maidbrain.outcomes;

import com.github.tartaricacid.touhoulittlemaid.ai.agent.context.GameContextRegister;
import com.github.tartaricacid.touhoulittlemaid.entity.ai.brain.MaidSchedule;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import local.maidbrain.MaidBrain;
import local.maidbrain.MaidBrainConfig;
import local.maidbrain.context.MaidContext;
import local.maidbrain.journal.Journal;
import local.maidbrain.journal.JournalContext;
import local.maidbrain.journal.JournalText;
import local.maidbrain.routines.RoutineStore;
import local.maidbrain.routines.Runner;
import local.maidbrain.world.Errand;
import local.maidbrain.world.Errands;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

/**
 * What she makes of her outcome log (0.25.0, roadmap step 12 phase 1's second half). Code does the counting; she reads
 * the result:
 * <ul>
 *   <li>her track record, a block in every message (TLM context category {@code maidbrain_outcomes}): per routine, errand
 *   kind, place reached and container place, the counts over {@code outcomes.trackDays}, the run of successes since the
 *   last failure, that failure with its day and why, the usual time, and whether the routine changed since;</li>
 *   <li>the daily line: at the end of her work shift (at dusk on the all-day schedule), one sensor entry in her journal per
 *   routine she ran as her task, the same words in the shift-over report;</li>
 *   <li>detail where it tells something: a failed or stopped errand or run says how the failing step went (time on it,
 *   plans, the longest, circling, how far short), a done one that took unusually long says that, in its report.</li>
 * </ul>
 * Her recent lines are kept in memory (stripped), read from her file once per server run and fed by every line written
 * since ({@link #written}).
 */
public final class TrackRecord {
    public static final String CATEGORY = "maidbrain_outcomes";
    /** The report kinds a detail is added to. */
    static final Set<String> DETAIL_KINDS = Set.of("errand_done", "errand_failed", "errand_cancelled", "routine_stopped");
    /** What of a line the track record needs. */
    private static final Set<String> KEEP = Set.of("id", "in", "t", "day", "tod", "kind", "what", "routine", "hash", "as", "outcome",
            "by", "how", "why", "ticks", "paused", "op", "place", "errand", "walk", "path", "fit", "gain", "items", "line", "ended");

    private static final Map<UUID, Cache> CACHE = new HashMap<>();
    private static final Map<UUID, Object[]> DETAIL = new HashMap<>();
    private static final Map<UUID, Long> LAST_DAILY = new HashMap<>();

    private TrackRecord() {}

    /** How her outcome lines are worded: a why ({key, args}) and an item id. */
    public record Words(Function<JsonObject, String> why, Function<String, String> item) {}

    /** In the game: the why in the same words as her reports, items by their names. */
    static final Words GAME = new Words(TrackRecord::whyWords, TrackRecord::itemName);

    // --- her recent lines ------------------------------------------------------------------------------------------------

    /** Her recent run, errand and step lines (stripped), oldest first; per run or errand, what its steps added up to. */
    static final class Cache {
        final ArrayDeque<JsonObject> lines = new ArrayDeque<>();
        final Set<String> ids = new HashSet<>();
        /** "routine\0hash" → the first day a run of that version ended (over the whole file). */
        final Map<String, Long> firstDay = new HashMap<>();
        final Map<String, int[]> walked = bounded();
        final Map<String, Map<String, Integer>> gain = bounded();
        final Map<String, JsonObject> failedStep = bounded();

        private static <V> Map<String, V> bounded() {
            return new LinkedHashMap<>() {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, V> eldest) {
                    return size() > 300;
                }
            };
        }

        /** Adds a line; false when it isn't one the track record keeps (or it's here already). */
        boolean add(JsonObject full) {
            String kind = str(full, "kind");
            if (!"run".equals(kind) && !"errand".equals(kind) && !"step".equals(kind)) return false;
            String id = str(full, "id");
            if (id != null && !ids.add(id)) return false;
            JsonObject o = new JsonObject();
            for (String k : KEEP) if (full.has(k)) o.add(k, full.get(k));
            if (kind.equals("step")) {
                String in = str(o, "in");
                if (in != null) {
                    walked.computeIfAbsent(in, k -> new int[1])[0] += (int) num(o, "path", "walked");
                    JsonObject g = obj(o, "gain");
                    if (g != null) {
                        Map<String, Integer> m = gain.computeIfAbsent(in, k -> new LinkedHashMap<>());
                        for (Map.Entry<String, JsonElement> e : g.entrySet()) {
                            int n = e.getValue().isJsonPrimitive() ? e.getValue().getAsInt() : 0;
                            if (n > 0) m.merge(e.getKey(), n, Integer::sum);
                        }
                    }
                    String out = str(o, "outcome");
                    if ("failed".equals(out) || "stopped".equals(out)) failedStep.put(in, o);
                }
            } else {
                int[] w = id == null ? null : walked.remove(id);
                o.addProperty("walked_sum", w == null ? 0 : w[0]);
                Map<String, Integer> g = id == null ? null : gain.remove(id);
                if (g != null && !g.isEmpty()) {
                    JsonObject gs = new JsonObject();
                    g.forEach(gs::addProperty);
                    o.add("gain_sum", gs);
                }
                JsonObject f = id == null ? null : failedStep.remove(id);
                if (f != null && !"done".equals(str(o, "outcome"))) {
                    if (str(f, "what") != null) o.addProperty("at_what", str(f, "what"));
                    if (f.has("why")) o.add("at_why", f.get("why"));
                }
                if (kind.equals("run") && str(o, "routine") != null)
                    firstDay.merge(str(o, "routine") + "\0" + str(o, "hash"), num(o, "day"), Math::min);
            }
            lines.add(o);
            return true;
        }

        /** Drops the lines from before {@code fromDay}. */
        void prune(long fromDay) {
            while (!lines.isEmpty() && num(lines.peekFirst(), "day") < fromDay) {
                JsonObject o = lines.pollFirst();
                String id = str(o, "id");
                if (id != null) ids.remove(id);
            }
        }
    }

    /** For the self-test: raw lines as her track record keeps them (with what each run's steps added up to); fills {@code firstDay}. */
    public static List<JsonObject> recent(List<JsonObject> raw, Map<String, Long> firstDay) {
        Cache c = new Cache();
        for (JsonObject o : raw) c.add(o);
        firstDay.putAll(c.firstDay);
        return List.copyOf(c.lines);
    }

    private static synchronized Cache cache(MinecraftServer server, UUID maid) {
        Cache c = CACHE.get(maid);
        if (c == null) {
            c = new Cache();
            for (JsonObject o : OutcomeFiles.read(server, maid)) c.add(o); // waits for the lines written so far
            CACHE.put(maid, c);
        }
        c.prune(Journal.today(server) - MaidBrainConfig.OUTCOME_TRACK_DAYS.get() + 1);
        return c;
    }

    /**
     * A line is about to be written (server thread, from {@link Outcomes}): it joins her recent lines; for a done errand or
     * a run once, its detail when it took unusually long (for its report, the same tick).
     */
    static void written(EntityMaid maid, JsonObject o, long now) {
        MinecraftServer server = maid.getServer();
        if (server == null) return;
        String kind = str(o, "kind");
        if ("begin".equals(kind)) return; // 0.26.6: what she believed as a run or errand began, not an outcome
        try {
            synchronized (TrackRecord.class) {
                Cache c;
                if ("run".equals(kind) || "errand".equals(kind)) c = cache(server, maid.getUUID()); // seeds once, before the line is in
                else c = CACHE.get(maid.getUUID()); // a step: only when there are recent lines to join (else the file has it)
                if (c == null) return;
                if (MaidBrainConfig.OUTCOME_DETAIL.get() && "done".equals(str(o, "outcome"))
                        && ("errand".equals(kind) || "run".equals(kind) && "once".equals(str(o, "as")))) {
                    String id = str(o, "id");
                    int[] w = id == null ? null : c.walked.get(id);
                    String d = unusual(List.copyOf(c.lines), o, w == null ? -1 : w[0], MaidBrainConfig.OUTCOME_UNUSUAL.get());
                    if (d != null) stash(maid.getUUID(), now, d);
                }
                c.add(o);
            }
        } catch (RuntimeException e) {
            MaidBrain.LOG.warn("Maid Brain: her track record couldn't take an outcome line", e);
        }
    }

    /** Her file moved to a new UUID (TLM's film) or is gone: read again when next needed. */
    static synchronized void forget(UUID maid) {
        CACHE.remove(maid);
        DETAIL.remove(maid);
        LAST_DAILY.remove(maid);
    }

    /** At server stop. */
    static synchronized void clear() {
        CACHE.clear();
        DETAIL.clear();
        LAST_DAILY.clear();
    }

    // --- detail for reports ----------------------------------------------------------------------------------------------

    /** A detail for the report she gives this tick (the first one stashed this tick wins). */
    public static synchronized void stash(UUID maid, long now, String text) {
        Object[] d = DETAIL.get(maid);
        if (d != null && (Long) d[0] == now) return;
        DETAIL.put(maid, new Object[]{now, text});
    }

    /** For {@code ReportTriggers}: the detail for a report of this kind now, or null (taken once). */
    @Nullable
    public static String detailFor(EntityMaid maid, String kind, long now) {
        return detailFor(maid.getUUID(), kind, now);
    }

    @Nullable
    public static synchronized String detailFor(UUID maid, String kind, long now) {
        if (!DETAIL_KINDS.contains(kind)) return null;
        Object[] d = DETAIL.remove(maid);
        return d == null || (Long) d[0] != now ? null : (String) d[1];
    }

    /**
     * The failing or stopped step, in a few words, when that tells something: "(still 11 blocks short; 70 s on this step,
     * 58 new plans, none longer than 6 blocks)". Only when her way was the trouble: it failed on the way (no way, too long),
     * or she kept making new plans (3 or more) or was seen circling; else null. {@code whyKey}: the failure's why, if any.
     */
    @Nullable
    public static String stepDetail(boolean failed, @Nullable String whyKey, int shortBy, long seconds, int plans, int longest, int circling) {
        boolean wayFailed = failed && whyKey != null && (whyKey.startsWith("no_way") || whyKey.equals("too_long"));
        boolean trouble = plans >= 3 || circling > 0;
        if (!wayFailed && !trouble) return null;
        List<String> how = new ArrayList<>();
        how.add(seconds + " s on this step");
        if (plans >= 3) how.add(plans + " new plans" + (longest > 0 ? ", none longer than " + longest + " block" + (longest == 1 ? "" : "s") : ""));
        if (circling > 0) how.add("circling seen " + (circling == 1 ? "once" : circling + " times"));
        boolean whySaysShort = "no_way".equals(whyKey); // "she found no way to X (stuck N blocks short)"
        String stuck = shortBy <= 0 || whySaysShort ? null
                : (!failed ? "" : whyKey != null && whyKey.startsWith("no_way") ? "stuck " : "still ") + shortBy + " block" + (shortBy == 1 ? "" : "s") + " short";
        return "(" + (stuck == null ? "" : stuck + "; ") + String.join(", ", how) + ")";
    }

    /**
     * A done errand or run that took unusually long: "(took 3.1 min, usually 2.2 min: her way was 60 blocks longer)", or
     * null. Compared with the earlier done ones of the same subject in {@code earlier} (an errand: same kind and place; a
     * run: same routine and version), when there are at least 5.
     */
    @Nullable
    public static String unusual(List<JsonObject> earlier, JsonObject o, int walked, double factor) {
        List<JsonObject> same = new ArrayList<>();
        for (JsonObject x : earlier) if ("done".equals(str(x, "outcome")) && sameSubject(x, o)) same.add(x);
        if (same.size() < 5) return null;
        long active = active(o);
        long usualT = median(same.stream().map(TrackRecord::active).toList());
        long usualW = median(same.stream().map(x -> num(x, "walked_sum")).toList());
        boolean slow = active > factor * usualT && active - usualT >= 200;
        boolean far = walked >= 0 && usualW >= 0 && walked > factor * Math.max(usualW, 1) && walked - usualW >= 10;
        if (!slow && !far) return null;
        if (slow) {
            String way = walked < 0 ? "" : far ? ": her way was " + (walked - usualW) + " blocks longer"
                    : Math.abs(walked - usualW) <= Math.max(10, usualW / 5) ? ": her way was the usual length" : "";
            return "(took " + duration(active) + ", usually " + duration(usualT) + way + ")";
        }
        return "(her way was " + (walked - usualW) + " blocks longer than usual: " + walked + ", usually " + usualW + ")";
    }

    private static boolean sameSubject(JsonObject a, JsonObject b) {
        String kind = str(b, "kind");
        if (!java.util.Objects.equals(kind, str(a, "kind"))) return false;
        if ("run".equals(kind)) return java.util.Objects.equals(str(a, "routine"), str(b, "routine")) && java.util.Objects.equals(str(a, "hash"), str(b, "hash"));
        return java.util.Objects.equals(str(a, "errand"), str(b, "errand")) && java.util.Objects.equals(str(a, "place"), str(b, "place"));
    }

    // --- her track record in every message ----------------------------------------------------------------------------

    public static void register(GameContextRegister register) {
        if (!MaidBrainConfig.OUTCOMES.get() || MaidBrainConfig.OUTCOME_CONTEXT_CHARS.get() <= 0) return;
        register.registerCategory(CATEGORY, "Her track record: how her routines, errands and walks turned out lately, counted by Maid Brain", true);
        register.registerContext(CATEGORY, MaidContext.item("maidbrain_outcomes", "Her track record", TrackRecord::value));
    }

    static String value(EntityMaid maid) {
        MinecraftServer server = maid.getServer();
        if (server == null) return "unknown";
        try {
            List<JsonObject> lines;
            Map<String, Long> firstDay;
            synchronized (TrackRecord.class) {
                Cache c = cache(server, maid.getUUID());
                lines = List.copyOf(c.lines);
                firstDay = Map.copyOf(c.firstDay);
            }
            return block(lines, firstDay, Journal.today(server), MaidBrainConfig.OUTCOME_TRACK_DAYS.get(), JournalContext.MESSAGE.get(),
                    current(maid), hashes(maid, lines), GAME, MaidBrainConfig.OUTCOME_CONTEXT_CHARS.get());
        } catch (RuntimeException e) {
            MaidBrain.LOG.warn("Maid Brain: couldn't put {}'s track record together", maid.getName().getString(), e);
            return "unknown";
        }
    }

    /** For the self-test: what TLM's context would hold for her with this message. */
    public static String forMessage(EntityMaid maid, String message) {
        JournalContext.MESSAGE.set(message);
        try {
            return value(maid);
        } finally {
            JournalContext.MESSAGE.remove();
        }
    }

    /** What she's on now: "routine:<name>", "errand:<kind>", "place:<name>". */
    static Set<String> current(EntityMaid maid) {
        Set<String> out = new HashSet<>();
        Errand e = Errands.get(maid);
        if (e != null) {
            if (Runner.isRoutine(e)) {
                Runner.Run r = Runner.run(maid, e);
                if (r != null) out.add("routine:" + r.name);
            } else out.add("errand:" + e.kind);
            for (Errand.Step s : e.steps) {
                String p = s.pos() == null ? null : Outcomes.placeName(maid, s.label());
                if (p != null) out.add("place:" + p);
            }
        }
        if (Runner.onTask(maid)) {
            String t = Runner.taskRoutineNow(maid);
            if (!t.isEmpty()) out.add("routine:" + t);
        }
        return out;
    }

    /** Routine name → the hash of its saved version now (missing: not saved any more). */
    static Map<String, String> hashes(EntityMaid maid, List<JsonObject> lines) {
        Map<String, String> out = new HashMap<>();
        MinecraftServer server = maid.getServer();
        if (server == null || maid.getOwnerUUID() == null) return out;
        RoutineStore store = RoutineStore.get(server);
        for (JsonObject o : lines) {
            String name = "run".equals(str(o, "kind")) ? str(o, "routine") : null;
            if (name == null || out.containsKey(name)) continue;
            RoutineStore.Entry e = store.find(maid.getOwnerUUID(), name);
            if (e != null && e.now() != null) out.put(name, Outcomes.hash(e.now().json()));
        }
        return out;
    }

    /** One subject of her record: a routine, an errand kind, a place she walked to, a container place. */
    static final class Subject {
        final String type, name;
        final List<JsonObject> lines = new ArrayList<>();
        long lastBad = -1;
        String text = "";
        int rank; // 0: what she's on, 1: named in the message, 2: other

        Subject(String type, String name) {
            this.type = type;
            this.name = name;
        }

        boolean isPlace() {
            return type.equals("reach") || type.equals("store") || type.equals("take");
        }
    }

    /**
     * The block for these lines; public for the self-test. {@code current}: what she's on ("routine:X", "errand:K",
     * "place:P"); {@code hashes}: each routine's saved version now; {@code budget}: the room, in characters.
     */
    public static String block(List<JsonObject> lines, Map<String, Long> firstDay, long today, int days, @Nullable String message,
                               Set<String> current, Map<String, String> hashes, Words words, int budget) {
        long from = today - days + 1;
        Map<String, Subject> subjects = new LinkedHashMap<>();
        for (JsonObject o : lines) {
            if (num(o, "day") < from) continue;
            String kind = str(o, "kind"), out = str(o, "outcome");
            if ("run".equals(kind) && str(o, "routine") != null) add(subjects, "routine", str(o, "routine"), o, out);
            else if ("errand".equals(kind) && str(o, "errand") != null && !"sit_back".equals(str(o, "errand")))
                add(subjects, "errand", str(o, "errand"), o, out);
            else if ("step".equals(kind) && str(o, "place") != null) {
                JsonObject w = obj(o, "walk");
                int reach = reach(o);
                if (w != null && reach != 0) add(subjects, "reach", str(o, "place"), o, reach < 0 ? "failed" : "done");
                String op = str(o, "op");
                if (("store".equals(op) || "take".equals(op)) && reach >= 0 && ("done".equals(out) || "failed".equals(out)))
                    add(subjects, op, str(o, "place"), o, out);
            }
        }
        String head = "counted by Maid Brain, last " + days + " day" + (days == 1 ? "" : "s") + "; today is day " + today;
        if (subjects.isEmpty()) return "nothing counted in the last " + days + " day" + (days == 1 ? "" : "s") + " (counted by Maid Brain; today is day " + today + ")";

        Set<String> asked = JournalText.terms(message);
        for (Subject s : subjects.values()) {
            String key = (s.type.equals("routine") ? "routine:" : s.type.equals("errand") ? "errand:" : "place:") + s.name;
            if (current.contains(key)) s.rank = 0;
            else if (!asked.isEmpty() && named(s, asked)) s.rank = 1;
            else s.rank = 2;
            s.text = switch (s.type) {
                case "routine" -> routineLine(s, firstDay, hashes, words);
                case "errand" -> errandLine(s, words);
                case "reach" -> reachPart(s);
                default -> containerLine(s);
            };
        }
        List<Subject> order = new ArrayList<>(subjects.values());
        order.sort(Comparator.<Subject>comparingInt(s -> s.rank).thenComparing(Comparator.<Subject>comparingLong(s -> s.lastBad).reversed())
                .thenComparing(Comparator.<Subject>comparingInt(s -> s.lines.size()).reversed()));

        // Pick in that order while there's room; the places reached go on one line, where the first of them was picked.
        int room = budget - head.length() - 40;
        List<Subject> picked = new ArrayList<>();
        boolean reaching = false;
        for (Subject s : order) {
            int len = s.type.equals("reach") ? s.text.length() + (reaching ? 2 : "\n  - reaching: ".length()) : s.text.length() + 5;
            if (len > room) continue;
            room -= len;
            picked.add(s);
            if (s.type.equals("reach")) reaching = true;
        }
        StringBuilder sb = new StringBuilder(head);
        if (picked.size() < order.size()) sb.append("; the ").append(picked.size()).append(" of ").append(order.size()).append(" that fit");
        sb.append(':');
        boolean reachDone = false;
        for (Subject s : picked) {
            if (s.type.equals("reach")) {
                if (reachDone) continue;
                reachDone = true;
                List<String> parts = new ArrayList<>();
                for (Subject r : picked) if (r.type.equals("reach")) parts.add(r.text);
                sb.append("\n  - reaching: ").append(String.join(", ", parts));
            } else sb.append("\n  - ").append(s.text);
        }
        return sb.toString();
    }

    private static void add(Map<String, Subject> subjects, String type, String name, JsonObject o, @Nullable String out) {
        Subject s = subjects.computeIfAbsent(type + "\0" + name, k -> new Subject(type, name));
        s.lines.add(o);
        if ("failed".equals(out) || "stopped".equals(out)) s.lastBad = Math.max(s.lastBad, num(o, "t"));
    }

    private static boolean named(Subject s, Set<String> asked) {
        String words = s.name.replace('_', ' ');
        if (s.type.equals("store")) words += " store";
        if (s.type.equals("take")) words += " take";
        for (String t : JournalText.terms(words)) if (asked.contains(t)) return true;
        return false;
    }

    /** A step's walk: 1 reached, -1 missed (failed short of it), 0 neither (cancelled, stopped, left, no walk). */
    static int reach(JsonObject o) {
        JsonObject w = obj(o, "walk");
        if (w == null) return 0;
        if (w.has("left") && w.get("left").getAsBoolean()) return 0;
        int shortBy = w.has("short") ? w.get("short").getAsInt() : 0;
        String out = str(o, "outcome");
        if (shortBy > 0) return "failed".equals(out) ? -1 : 0;
        return num(w, "actual") > 0 || "done".equals(out) ? 1 : 0;
    }

    static String routineLine(Subject s, Map<String, Long> firstDay, Map<String, String> hashes, Words words) {
        List<JsonObject> runs = s.lines;
        int task = 0, done = 0, failed = 0, stopped = 0, cancelled = 0;
        JsonObject lastBad = null;
        int streak = 0;
        JsonObject streakStart = null;
        for (JsonObject o : runs) {
            if ("task".equals(str(o, "as"))) task++;
            switch (String.valueOf(str(o, "outcome"))) {
                case "done" -> {
                    done++;
                    if (streak++ == 0) streakStart = o;
                }
                case "failed" -> {
                    failed++;
                    lastBad = o;
                    streak = 0;
                }
                case "stopped" -> {
                    stopped++;
                    lastBad = o;
                    streak = 0;
                }
                default -> cancelled++;
            }
        }
        int n = runs.size(), once = n - task;
        StringBuilder sb = new StringBuilder("routine \"").append(s.name).append("\": ").append(n).append(n == 1 ? " run" : " runs");
        sb.append(task > 0 && once > 0 ? " (" + task + " as her task, " + once + " run once)" : task > 0 ? " (as her task)" : " (run once)");
        if (done == n) sb.append(n == 1 ? ", done" : ", all done");
        else sb.append(": ").append(counts(done, failed, stopped, cancelled));
        String now = hashes.get(s.name);
        if (lastBad != null) {
            if (streak > 0 && streakStart != null) sb.append("; ").append(streak).append(" done in a row since ").append(when(streakStart));
            sb.append("; last ").append("stopped".equals(str(lastBad, "outcome")) ? "stop " : "failure ").append(when(lastBad));
            sb.append(failure(lastBad, words));
            if (now != null && !now.equals(str(lastBad, "hash"))) sb.append(" (before its last change)");
        }
        List<JsonObject> timed = new ArrayList<>();
        for (JsonObject o : runs) if ("done".equals(str(o, "outcome")) && (now == null || now.equals(str(o, "hash")))) timed.add(o);
        if (timed.isEmpty()) for (JsonObject o : runs) if ("done".equals(str(o, "outcome"))) timed.add(o);
        if (timed.size() == 1) sb.append("; a run took ").append(duration(active(timed.getFirst())));
        else if (timed.size() > 1) {
            List<Long> t = timed.stream().map(TrackRecord::active).sorted().toList();
            sb.append("; a run takes ").append(duration(median(t)));
            if (!duration(t.getFirst()).equals(duration(t.getLast())))
                sb.append(" (").append(number(t.getFirst(), t.getLast())).append(" to ").append(duration(t.getLast())).append(')');
        }
        if (now != null) {
            Long since = firstDay.get(s.name + "\0" + now);
            long newer = runs.stream().filter(o -> now.equals(str(o, "hash"))).count();
            if (since == null) sb.append("; changed since its last run");
            else if (newer < n) sb.append("; changed on day ").append(since).append(", ").append(newer).append(newer == 1 ? " run" : " runs").append(" since");
            else sb.append("; unchanged since day ").append(since);
        }
        return sb.toString();
    }

    /** ": no room at shed", " at "store all Wheat at shed": there was no room…", or "". */
    static String failure(JsonObject run, Words words) {
        JsonObject why = obj(run, "why"), atWhy = obj(run, "at_why");
        String at = str(run, "at_what");
        boolean whyHasAt = atWhy == null && why != null && "routine_at".equals(str(why, "key"));
        StringBuilder sb = new StringBuilder();
        if (at != null && !whyHasAt) sb.append(" at \"").append(at).append('"');
        String w = atWhy != null ? words.why().apply(atWhy) : why != null ? words.why().apply(why) : null;
        if (w != null && !w.isBlank()) sb.append(whyHasAt ? " " : ": ").append(w);
        return sb.toString();
    }

    static String errandLine(Subject s, Words words) {
        int done = 0, failed = 0, stopped = 0, cancelled = 0;
        JsonObject lastBad = null;
        for (JsonObject o : s.lines) {
            switch (String.valueOf(str(o, "outcome"))) {
                case "done" -> done++;
                case "failed" -> {
                    failed++;
                    lastBad = o;
                }
                case "stopped" -> {
                    stopped++;
                    lastBad = o;
                }
                default -> cancelled++;
            }
        }
        int n = s.lines.size();
        StringBuilder sb = new StringBuilder("errand ").append(s.name).append(": ").append(n);
        if (done == n) sb.append(n == 1 ? ", done" : ", all done");
        else sb.append(": ").append(counts(done, failed, stopped, cancelled));
        if (lastBad != null) {
            sb.append("; last ").append("stopped".equals(str(lastBad, "outcome")) ? "stop " : "failure ").append(when(lastBad));
            if (str(lastBad, "what") != null) sb.append(" (\"").append(str(lastBad, "what")).append("\")");
            JsonObject why = obj(lastBad, "why");
            String w = why == null ? null : words.why().apply(why);
            if (w != null && !w.isBlank()) sb.append(": ").append(w);
        }
        return sb.toString();
    }

    static String reachPart(Subject s) {
        int reached = 0, missed = 0;
        JsonObject last = null;
        for (JsonObject o : s.lines) {
            if (reach(o) > 0) reached++;
            else {
                missed++;
                last = o;
            }
        }
        StringBuilder sb = new StringBuilder(s.name).append(' ').append(reached).append(" of ").append(reached + missed);
        if (last != null) {
            JsonObject w = obj(last, "walk");
            int shortBy = w != null && w.has("short") ? w.get("short").getAsInt() : 0;
            sb.append(" (missed ").append(missed == 1 ? "" : missed + " times, last ").append("day ").append(num(last, "day"));
            if (shortBy > 0) sb.append(", stuck ").append(shortBy).append(" short");
            sb.append(')');
        }
        return sb.toString();
    }

    static String containerLine(Subject s) {
        int done = 0;
        Map<String, long[]> trouble = new LinkedHashMap<>(); // label → {count, last day}
        for (JsonObject o : s.lines) {
            String label = null;
            if ("done".equals(str(o, "outcome"))) {
                done++;
                if (o.has("fit") && !o.get("fit").getAsBoolean()) label = "not all fit";
            } else {
                JsonObject why = obj(o, "why");
                String key = why == null ? "" : String.valueOf(str(why, "key"));
                label = switch (key) {
                    case "no_room" -> "full";
                    case "nothing_found" -> "none there";
                    case "bag_full" -> "her bag was full";
                    case "no_containers" -> "no containers";
                    default -> "failed";
                };
            }
            if (label != null) {
                long[] t = trouble.computeIfAbsent(label, k -> new long[2]);
                t[0]++;
                t[1] = Math.max(t[1], num(o, "day"));
            }
        }
        StringBuilder sb = new StringBuilder(s.type.equals("store") ? "storing at " : "taking from ").append(s.name).append(": ")
                .append(done).append(" of ").append(s.lines.size());
        if (!trouble.isEmpty()) {
            List<String> parts = new ArrayList<>();
            trouble.forEach((label, t) -> parts.add(label + (t[0] == 1 ? " once, day " + t[1] : " " + t[0] + " times, last day " + t[1])));
            sb.append(" (").append(String.join("; ", parts)).append(')');
        }
        return sb.toString();
    }

    private static String counts(int done, int failed, int stopped, int cancelled) {
        List<String> p = new ArrayList<>();
        p.add(done + " done");
        if (failed > 0) p.add(failed + " failed");
        if (stopped > 0) p.add(stopped + " stopped");
        if (cancelled > 0) p.add(cancelled + " cancelled");
        return String.join(", ", p);
    }

    // --- the daily line -----------------------------------------------------------------------------------------------

    /** One routine's daily line: the words after "Day shift: ", and whether a run of it failed or stopped. */
    public record Daily(String routine, String text, boolean bad) {}

    /**
     * The routines she ran as her task, among the run lines ended after game time {@code since}: one daily line each, in
     * the order they first ended. {@code lines}: her recent lines (for "usually").
     */
    public static List<Daily> daily(List<JsonObject> lines, long since, double factor, Words words) {
        Map<String, List<JsonObject>> today = new LinkedHashMap<>();
        for (JsonObject o : lines) {
            if ("run".equals(str(o, "kind")) && "task".equals(str(o, "as")) && num(o, "t") > since && str(o, "routine") != null)
                today.computeIfAbsent(str(o, "routine"), k -> new ArrayList<>()).add(o);
        }
        List<Daily> out = new ArrayList<>();
        for (Map.Entry<String, List<JsonObject>> e : today.entrySet()) {
            List<JsonObject> runs = e.getValue();
            String hash = str(runs.getLast(), "hash");
            List<Long> usual = new ArrayList<>();
            for (JsonObject o : lines)
                if ("run".equals(str(o, "kind")) && e.getKey().equals(str(o, "routine")) && java.util.Objects.equals(hash, str(o, "hash"))
                        && "done".equals(str(o, "outcome"))) usual.add(active(o));
            long usualT = usual.isEmpty() ? -1 : median(usual);
            int done = 0, cancelled = 0;
            List<JsonObject> bad = new ArrayList<>();
            JsonObject slowest = null;
            Map<String, Integer> harvested = new LinkedHashMap<>(), stored = new LinkedHashMap<>();
            for (JsonObject o : runs) {
                String out1 = String.valueOf(str(o, "outcome"));
                if (out1.equals("done")) {
                    done++;
                    if (slowest == null || active(o) > active(slowest)) slowest = o;
                } else if (out1.equals("failed") || out1.equals("stopped")) bad.add(o);
                else cancelled++;
                JsonObject g = obj(o, "gain_sum");
                if (g != null) for (Map.Entry<String, JsonElement> x : g.entrySet()) harvested.merge(x.getKey(), x.getValue().getAsInt(), Integer::sum);
                JsonObject st = obj(o, "items") == null ? null : obj(obj(o, "items"), "stored");
                if (st != null) for (Map.Entry<String, JsonElement> x : st.entrySet()) stored.merge(x.getKey(), x.getValue().getAsInt(), Integer::sum);
            }
            if (done == 0 && bad.isEmpty()) continue; // only called off (her master changed or stopped it): nothing to tell
            StringBuilder sb = new StringBuilder("the routine \"").append(e.getKey()).append("\" as her task: ");
            List<String> parts = new ArrayList<>();
            String doneText = done == 0 ? "no run done" : done + (done == 1 ? " run done" : " runs done");
            if (done > 0 && usualT >= 0 && usual.size() >= 2) doneText += " (usually " + duration(usualT) + ")";
            else if (done == 1 && slowest != null) doneText += " (in " + duration(active(slowest)) + ")";
            parts.add(doneText);
            if (bad.size() <= 3) {
                for (JsonObject b : bad) parts.add("1 " + str(b, "outcome") + " at " + Journal.clock(num(b, "tod")) + failure(b, words));
            } else {
                JsonObject b = bad.getLast();
                parts.add(bad.size() + " failed or stopped, the last at " + Journal.clock(num(b, "tod")) + failure(b, words));
            }
            if (cancelled > 0) parts.add(cancelled + " cancelled");
            if (slowest != null && usual.size() >= 6 && active(slowest) > factor * usualT && active(slowest) - usualT >= 200) {
                List<Long> ws = new ArrayList<>();
                for (JsonObject o : lines)
                    if ("run".equals(str(o, "kind")) && e.getKey().equals(str(o, "routine")) && "done".equals(str(o, "outcome"))) ws.add(num(o, "walked_sum"));
                long usualW = median(ws);
                // 0.26.8 (Planner's find, Day 68: two slow runs, the line named one): every done run that took unusually long,
                // slowest first
                List<JsonObject> slow = new ArrayList<>();
                for (JsonObject o : runs)
                    if ("done".equals(str(o, "outcome")) && active(o) > factor * usualT && active(o) - usualT >= 200) slow.add(o);
                slow.sort((a, b) -> Long.compare(active(b), active(a)));
                if (slow.size() <= 1) {
                    long w = num(slowest, "walked_sum");
                    String way = w > factor * Math.max(usualW, 1) && w - usualW >= 10 ? ": her way was " + (w - usualW) + " blocks longer" : "";
                    parts.add("one took " + duration(active(slowest)) + way);
                } else {
                    List<String> each = new ArrayList<>();
                    for (JsonObject o : slow) {
                        long w = num(o, "walked_sum");
                        each.add(duration(active(o)) + (w > factor * Math.max(usualW, 1) && w - usualW >= 10 ? " (her way " + (w - usualW) + " blocks longer)" : ""));
                    }
                    parts.add(slow.size() + " took longer: " + local.maidbrain.world.Errands.and(each));
                }
            }
            sb.append(String.join(", ", parts));
            List<String> items = new ArrayList<>();
            if (!harvested.isEmpty()) items.add("gathered " + itemList(harvested, words));
            if (!stored.isEmpty()) items.add("stored " + itemList(stored, words));
            if (!items.isEmpty()) sb.append("; ").append(String.join("; ", items));
            out.add(new Daily(e.getKey(), sb.append('.').toString(), !bad.isEmpty()));
        }
        return out;
    }

    private static String itemList(Map<String, Integer> m, Words words) {
        List<Map.Entry<String, Integer>> l = new ArrayList<>(m.entrySet());
        l.removeIf(x -> x.getValue() <= 0);
        l.sort(Map.Entry.<String, Integer>comparingByValue().reversed());
        List<String> out = new ArrayList<>();
        for (int i = 0; i < l.size() && i < 3; i++) out.add(l.get(i).getValue() + " " + words.item().apply(l.get(i).getKey()));
        if (l.size() > 3) out.add("and " + (l.size() - 3) + " other kind" + (l.size() == 4 ? "" : "s"));
        return String.join(", ", out);
    }

    /**
     * Her work shift ended (from {@code ReportTriggers.scanShifts}, before its report): a daily line in her journal per
     * routine she ran as her task since the last one; their words for the shift-over report, or null.
     */
    @Nullable
    public static String shiftEnded(EntityMaid maid) {
        return dailyNow(maid, shiftName(maid.getSchedule()));
    }

    /** At dusk on the all-day schedule (from {@code Diary.scan}, before her diary): the same; the words for a report, or null. */
    @Nullable
    public static String dusk(EntityMaid maid) {
        return dailyNow(maid, "Her day to dusk");
    }

    @Nullable
    private static String dailyNow(EntityMaid maid, String shift) {
        MinecraftServer server = maid.getServer();
        if (server == null || !MaidBrainConfig.OUTCOMES.get() || !MaidBrainConfig.OUTCOME_DAILY.get()) return null;
        try {
            long now = maid.level().getGameTime();
            List<JsonObject> lines;
            long since;
            synchronized (TrackRecord.class) {
                lines = List.copyOf(cache(server, maid.getUUID()).lines);
                Long last = LAST_DAILY.put(maid.getUUID(), now);
                since = Math.max(last == null ? Long.MIN_VALUE : last, now - 24000L);
            }
            List<Daily> d = daily(lines, since, MaidBrainConfig.OUTCOME_UNUSUAL.get(), GAME);
            if (d.isEmpty()) return null;
            List<String> told = new ArrayList<>();
            for (Daily x : d) {
                if (MaidBrainConfig.JOURNAL.get() && MaidBrainConfig.JOURNAL_SENSORS.get())
                    Journal.add(maid, "happened", Journal.SENSOR, shift + ": " + x.text(), x.bad() ? 3 : 2, true);
                told.add(Character.toUpperCase(x.text().charAt(0)) + x.text().substring(1));
            }
            return String.join(" ", told);
        } catch (RuntimeException e) {
            MaidBrain.LOG.warn("Maid Brain: couldn't write {}'s daily line", maid.getName().getString(), e);
            return null;
        }
    }

    static String shiftName(MaidSchedule s) {
        return switch (s) {
            case DAY -> "Day shift";
            case NIGHT -> "Night shift";
            default -> "Her day";
        };
    }

    // --- small things ---------------------------------------------------------------------------------------------------

    /** Ticks it ran, without its pauses. */
    static long active(JsonObject o) {
        return Math.max(0, num(o, "ticks") - num(o, "paused"));
    }

    static long median(List<Long> l) {
        if (l.isEmpty()) return 0;
        List<Long> s = new ArrayList<>(l);
        s.sort(null);
        int n = s.size();
        return n % 2 == 1 ? s.get(n / 2) : (s.get(n / 2 - 1) + s.get(n / 2)) / 2;
    }

    /** "40 s", "2.1 min". */
    static String duration(long ticks) {
        long s = Math.round(ticks / 20.0);
        if (s < 90) return s + " s";
        return String.format(Locale.ROOT, "%.1f min", s / 60.0);
    }

    /** The first of a range without its unit when both share it ("1.9 to 3.1 min"). */
    private static String number(long a, long b) {
        String da = duration(a), db = duration(b);
        String ua = da.substring(da.indexOf(' ')), ub = db.substring(db.indexOf(' '));
        return ua.equals(ub) ? da.substring(0, da.indexOf(' ')) : da;
    }

    /** "day 33 14:10" from a line's day and time of day. */
    static String when(JsonObject o) {
        return "day " + num(o, "day") + " " + Journal.clock(num(o, "tod"));
    }

    public static String whyWords(JsonObject why) {
        String key = str(why, "key");
        if (key == null) return "";
        JsonArray a = why.has("args") && why.get("args").isJsonArray() ? why.getAsJsonArray("args") : new JsonArray();
        Object[] args = new Object[a.size()];
        for (int i = 0; i < a.size(); i++) {
            JsonElement x = a.get(i);
            args[i] = x.isJsonPrimitive() && x.getAsJsonPrimitive().isNumber() ? x.getAsNumber() : x.isJsonPrimitive() ? x.getAsString() : x.toString();
        }
        return new Errands.Why(key, args).told().getString();
    }

    static String itemName(String id) {
        try {
            var item = BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(id));
            if (item.isPresent()) return item.get().getDescription().getString();
        } catch (RuntimeException ignored) {
        }
        int c = id.indexOf(':');
        return (c >= 0 ? id.substring(c + 1) : id).replace('_', ' ');
    }

    @Nullable
    static String str(@Nullable JsonObject o, String k) {
        if (o == null || !o.has(k) || !o.get(k).isJsonPrimitive()) return null;
        return o.get(k).getAsString();
    }

    @Nullable
    static JsonObject obj(@Nullable JsonObject o, String k) {
        return o != null && o.has(k) && o.get(k).isJsonObject() ? o.getAsJsonObject(k) : null;
    }

    static long num(@Nullable JsonObject o, String k) {
        if (o == null || !o.has(k) || !o.get(k).isJsonPrimitive() || !o.get(k).getAsJsonPrimitive().isNumber()) return 0;
        return o.get(k).getAsLong();
    }

    static long num(@Nullable JsonObject o, String k, String k2) {
        return num(obj(o, k), k2);
    }
}
