package local.maidbrainselftest;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import local.maidbrain.outcomes.TrackRecord;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static local.maidbrainselftest.SelfTest.check;

/**
 * 0.25.0: what she makes of her outcome log (roadmap step 12 phase 1's second half), on made-up lines: the track record
 * block, the daily line, the detail on a failed step and on an unusually long run. The same in play: ErrandSelfTest's
 * walled-in spot (her path replaced again and again) and RoutineSelfTest's routine as her task at a forced shift end.
 */
final class TrackSelfTest {
    private TrackSelfTest() {}

    static final TrackRecord.Words WORDS = new TrackRecord.Words(o -> {
        String key = o.get("key").getAsString();
        return switch (key) {
            case "no_room" -> "there was no room for it at " + o.getAsJsonArray("args").get(0).getAsString();
            case "no_way" -> "she found no way to " + o.getAsJsonArray("args").get(0).getAsString();
            default -> key;
        };
    }, id -> id.equals("minecraft:wheat") ? "Wheat" : id.equals("minecraft:wheat_seeds") ? "Wheat Seeds" : id);

    static void run() {
        try {
            block();
            daily();
            detail();
        } catch (Throwable t) {
            check("track record (0.25.0): no exception", false, t);
            SelfTest.LOG.error("[SELFTEST] track record", t);
        }
    }

    static JsonObject run(String id, long t, long day, long tod, String routine, String out, long ticks, String hash, String as) {
        JsonObject o = new JsonObject();
        o.addProperty("v", 1);
        o.addProperty("id", id);
        o.addProperty("t", t);
        o.addProperty("day", day);
        o.addProperty("tod", tod);
        o.addProperty("kind", "run");
        o.addProperty("what", routine + " (" + hash + ")");
        o.addProperty("routine", routine);
        o.addProperty("hash", hash);
        o.addProperty("as", as);
        o.addProperty("outcome", out);
        o.addProperty("ticks", ticks);
        o.addProperty("paused", 0);
        return o;
    }

    static JsonObject step(String id, String in, long t, long day, String out, String what, String op, String place, int walked, int shortBy,
                           String whyKey, String... args) {
        JsonObject o = new JsonObject();
        o.addProperty("v", 1);
        o.addProperty("id", id);
        o.addProperty("in", in);
        o.addProperty("t", t);
        o.addProperty("day", day);
        o.addProperty("tod", 5000);
        o.addProperty("kind", "step");
        o.addProperty("what", what);
        o.addProperty("op", op);
        o.addProperty("place", place);
        o.addProperty("outcome", out);
        JsonObject p = new JsonObject();
        p.addProperty("walked", walked);
        o.add("path", p);
        JsonObject w = new JsonObject();
        w.addProperty("actual", shortBy > 0 ? 0 : 100);
        w.addProperty("short", shortBy);
        o.add("walk", w);
        if (whyKey != null) {
            JsonObject y = new JsonObject();
            y.addProperty("key", whyKey);
            JsonArray a = new JsonArray();
            for (String x : args) a.add(x);
            y.add("args", a);
            o.add("why", y);
        }
        return o;
    }

    /**
     * Days 31 to 35, five runs a day of "Harvest the Field" as her task (a go to Field, a store at shed); its JSON changed
     * on day 33; the third run on day 33 failed with no room at the shed; the last one on day 35 was slow, its way long.
     */
    static List<JsonObject> harvest(Map<String, Long> firstDay) {
        List<JsonObject> raw = new ArrayList<>();
        long t = 1_000_000;
        int k = 0;
        for (int day = 31; day <= 35; day++) {
            for (int i = 0; i < 5; i++) {
                t += 3000;
                k++;
                String id = "r-" + k;
                boolean fail = day == 33 && i == 2, slow = day == 35 && i == 4;
                raw.add(step("s-" + k + "a", id, t - 10, day, "done", "go to Field", "go_to", "Field", slow ? 200 : 100, 0, null));
                raw.add(fail ? step("s-" + k + "b", id, t - 5, day, "failed", "store all Wheat at shed", "store", "shed", 20, 0, "no_room", "shed")
                        : step("s-" + k + "b", id, t - 5, day, "done", "store all Wheat at shed", "store", "shed", 20, 0, null));
                JsonObject r = run(id, t, day, 6000 + i * 1000L, "Harvest the Field", fail ? "failed" : "done", slow ? 4000 : 2400 + i * 20L,
                        day >= 33 ? "bbbb" : "aaaa", "task");
                if (!fail) {
                    JsonObject items = new JsonObject(), stored = new JsonObject();
                    stored.addProperty("minecraft:wheat", 30);
                    items.add("stored", stored);
                    r.add("items", items);
                }
                raw.add(r);
            }
        }
        return TrackRecord.recent(raw, firstDay);
    }

    static void block() {
        Map<String, Long> firstDay = new HashMap<>();
        List<JsonObject> lines = harvest(firstDay);
        Map<String, String> hashes = Map.of("Harvest the Field", "bbbb");
        String b = TrackRecord.block(lines, firstDay, 35, 7, null, Set.of(), hashes, WORDS, 1200);
        String routine = "routine \"Harvest the Field\": 25 runs (as her task): 24 done, 1 failed; 12 done in a row since day 33 15:00;"
                + " last failure day 33 14:00 at \"store all Wheat at shed\": there was no room for it at shed; a run takes 2.0 min (2.0 to 3.3 min);"
                + " changed on day 33, 15 runs since";
        check("track record (0.25.0): the block's heading, then a routine's line: counts, the run of done since the last failure, that failure"
                + " (step and why), the usual time, the change", b.startsWith("counted by Maid Brain, last 7 days; today is day 35:\n  - ") && b.contains("\n  - " + routine), b);
        check("track record (0.25.0): ... a container place: \"storing at shed: 24 of 25 (full once, day 33)\"; the places reached on one line",
                b.contains("\n  - storing at shed: 24 of 25 (full once, day 33)") && b.contains("\n  - reaching: Field 25 of 25, shed 25 of 25"), b);
        String first = b.split("\n {2}- ")[1];
        check("track record (0.25.0): ... failures first (the routine and the shed failed on day 33)", first.startsWith("routine") || first.startsWith("storing"), first);

        // a second routine, all done, more runs: named in the message, it comes first; what she's on now comes before that
        List<JsonObject> more = new ArrayList<>(lines);
        for (int i = 0; i < 30; i++) more.add(run("r-l" + i, 2_000_000 + i, 34, 3000, "Lookout", "done", 1700, "cccc", "once"));
        Map<String, String> h2 = Map.of("Harvest the Field", "bbbb", "Lookout", "cccc");
        firstDay.put("Lookout\0cccc", 34L);
        String asked = TrackRecord.block(more, firstDay, 35, 7, "How did the lookout go?", Set.of(), h2, WORDS, 1200);
        check("track record (0.25.0): what the message names comes first (\"the lookout\": the routine Lookout)",
                asked.split("\n {2}- ")[1].startsWith("routine \"Lookout\": 30 runs (run once), all done; a run takes 85 s; unchanged since day 34"), asked);
        String on = TrackRecord.block(more, firstDay, 35, 7, "How did the lookout go?", Set.of("place:Field"), h2, WORDS, 1200);
        check("track record (0.25.0): what she's on now comes before that (her errand's place Field)", on.split("\n {2}- ")[1].startsWith("reaching: Field"), on);

        String tight = TrackRecord.block(more, firstDay, 35, 7, null, Set.of(), h2, WORDS, 300);
        check("track record (0.25.0): within its room: what fits, and the heading says so", tight.length() <= 300 && tight.contains("that fit:"), tight.length() + ": " + tight);
        String later = TrackRecord.block(lines, firstDay, 45, 7, null, Set.of(), hashes, WORDS, 1200);
        check("track record (0.25.0): nothing from before the window", later.equals("nothing counted in the last 7 days (counted by Maid Brain; today is day 45)"), later);
        String gone = TrackRecord.block(lines, firstDay, 35, 7, null, Set.of(), Map.of(), WORDS, 1200);
        check("track record (0.25.0): a routine no longer saved: no word on its version", gone.contains("(2.0 to 3.3 min)") && !gone.contains("changed") && !gone.contains("unchanged"), gone);
    }

    static void daily() {
        Map<String, Long> firstDay = new HashMap<>();
        List<JsonObject> lines = new ArrayList<>(harvest(firstDay));
        // day 33's runs: 4 done, 1 failed; Work as gains on two of them
        long since = 1_000_000 + 10 * 3000;
        List<TrackRecord.Daily> d = TrackRecord.daily(lines, since, 1.5, WORDS);
        String want = "the routine \"Harvest the Field\" as her task: 14 runs done (usually 2.0 min), 1 failed at 14:00 at \"store all Wheat at shed\":"
                + " there was no room for it at shed, one took 3.3 min: her way was 100 blocks longer; stored 420 Wheat.";
        check("track record (0.25.0): the daily line: runs done and the usual time, each failure with its time, step and why, an unusually long one,"
                + " what was stored", d.size() == 1 && d.getFirst().text().equals(want) && d.getFirst().bad(), d);
        List<TrackRecord.Daily> none = TrackRecord.daily(lines, 2_000_000, 1.5, WORDS);
        check("track record (0.25.0): ... none when no routine ran as her task since", none.isEmpty(), none);
        List<JsonObject> once = new ArrayList<>();
        for (JsonObject o : lines) {
            JsonObject x = o.deepCopy();
            if (x.has("as")) x.addProperty("as", "once");
            once.add(x);
        }
        check("track record (0.25.0): ... routines run once aren't in it (each run once has its own report)", TrackRecord.daily(once, since, 1.5, WORDS).isEmpty(), "");
        List<JsonObject> off = new ArrayList<>();
        off.add(run("r-c1", 4_000_000, 41, 7000, "Called off", "cancelled", 300, "eeee", "task"));
        off.add(run("r-c2", 4_000_100, 41, 7100, "Called off", "cancelled", 300, "eeee", "task"));
        check("track record (0.25.0): ... a routine whose runs were only called off isn't in it", TrackRecord.daily(off, 0, 1.5, WORDS).isEmpty(),
                TrackRecord.daily(off, 0, 1.5, WORDS));
        // gathered while working
        List<JsonObject> raw = new ArrayList<>();
        JsonObject work = step("s-w", "r-w", 3_000_000 - 5, 40, "done", "work as farmer", "work_as", "Field", 30, 0, null);
        JsonObject gain = new JsonObject();
        gain.addProperty("minecraft:wheat", 12);
        gain.addProperty("minecraft:wheat_seeds", 20);
        gain.addProperty("minecraft:dirt", -1);
        work.add("gain", gain);
        raw.add(work);
        raw.add(run("r-w", 3_000_000, 40, 7000, "Farm", "done", 1200, "dddd", "task"));
        List<TrackRecord.Daily> g = TrackRecord.daily(TrackRecord.recent(raw, new HashMap<>()), 0, 1.5, WORDS);
        check("track record (0.25.0): ... what she gathered while working (her Work as steps' gain, the most first)",
                g.size() == 1 && g.getFirst().text().equals("the routine \"Farm\" as her task: 1 run done (in 60 s); gathered 20 Wheat Seeds, 12 Wheat.") && !g.getFirst().bad(), g);
    }

    static void detail() {
        check("track record (0.25.0): a failed step's detail: how short, the time on it, the new plans and the longest (as Calm's day 32 showed)",
                "(still 11 blocks short; 70 s on this step, 58 new plans, none longer than 6 blocks)".equals(TrackRecord.stepDetail(true, "work_cant", 11, 70, 58, 6, 0)),
                TrackRecord.stepDetail(true, "work_cant", 11, 70, 58, 6, 0));
        check("track record (0.25.0): ... \"no way\" says how short itself; circling", "(70 s on this step, 58 new plans, none longer than 6 blocks, circling seen twice)"
                .replace("twice", "2 times").equals(TrackRecord.stepDetail(true, "no_way", 11, 70, 58, 6, 2)), TrackRecord.stepDetail(true, "no_way", 11, 70, 58, 6, 2));
        check("track record (0.25.0): ... a failure on the way with few plans: the time, how far short",
                "(still 40 blocks short; 605 s on this step)".equals(TrackRecord.stepDetail(true, "too_long", 40, 605, 1, 30, 0))
                        && "(stuck 3 blocks short; 30 s on this step)".equals(TrackRecord.stepDetail(true, "no_way_master", 3, 30, 1, 30, 0)),
                TrackRecord.stepDetail(true, "too_long", 40, 605, 1, 30, 0) + " " + TrackRecord.stepDetail(true, "no_way_master", 3, 30, 1, 30, 0));
        check("track record (0.25.0): ... none when her way wasn't the trouble (no room, made to sit)", TrackRecord.stepDetail(true, "no_room", 0, 70, 1, 6, 0) == null
                && TrackRecord.stepDetail(false, "sit", 12, 70, 2, 6, 0) == null, "");
        check("track record (0.25.0): ... stopped while making plan after plan: how far she was", "(12 blocks short; 40 s on this step, 9 new plans, none longer than 3 blocks)"
                .equals(TrackRecord.stepDetail(false, "sit", 12, 40, 9, 3, 0)), TrackRecord.stepDetail(false, "sit", 12, 40, 9, 3, 0));

        Map<String, Long> firstDay = new HashMap<>();
        List<JsonObject> lines = harvest(firstDay);
        JsonObject slow = run("r-new", 9_000_000, 35, 20000, "Harvest the Field", "done", 4100, "bbbb", "once");
        String u = TrackRecord.unusual(lines, slow, 250, 1.5);
        check("track record (0.25.0): a done run that took unusually long, against its version's earlier done runs: its time, the usual, its way",
                "(took 3.4 min, usually 2.0 min: her way was 130 blocks longer)".equals(u), u);
        check("track record (0.25.0): ... a usual one: nothing", TrackRecord.unusual(lines, run("r-x", 9_000_000, 35, 20000, "Harvest the Field", "done", 2500, "bbbb", "once"), 121, 1.5) == null, "");
        check("track record (0.25.0): ... fewer than 5 earlier ones of the same version: nothing",
                TrackRecord.unusual(lines, run("r-y", 9_000_000, 35, 20000, "Harvest the Field", "done", 9000, "zzzz", "once"), 500, 1.5) == null, "");

        UUID m = UUID.randomUUID();
        TrackRecord.stash(m, 100, "(a)");
        TrackRecord.stash(m, 100, "(b)");
        String got = TrackRecord.detailFor(m, "errand_failed", 100);
        check("track record (0.25.0): the detail goes to a report of the same tick, the first one stashed, once",
                "(a)".equals(got) && TrackRecord.detailFor(m, "errand_failed", 100) == null, got);
        TrackRecord.stash(m, 100, "(c)");
        check("track record (0.25.0): ... not to a later tick, nor to another kind of report", TrackRecord.detailFor(m, "errand_failed", 101) == null, "");
        TrackRecord.stash(m, 102, "(d)");
        check("track record (0.25.0): ... not to a kind that takes none", TrackRecord.detailFor(m, "shift_over", 102) == null, "");
        TrackRecord.detailFor(m, "errand_done", 102);
    }
}
