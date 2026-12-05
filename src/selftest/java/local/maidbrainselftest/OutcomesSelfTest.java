package local.maidbrainselftest;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import local.maidbrain.outcomes.OutcomeFiles;
import net.minecraft.server.MinecraftServer;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Stream;

import static local.maidbrainselftest.SelfTest.check;

/**
 * 0.24.0, the outcome log: its file kept short by game time (a unit check), then the lines the errand and routine
 * scripts left, read back after them: well formed, pointing to each other, and with the fields
 * planner/outcome-log-fields.md asks for on the steps those scripts ran.
 */
final class OutcomesSelfTest {
    private OutcomesSelfTest() {}

    /** Game time when the errand scripts began: only lines from then on are this run's. */
    static long since;

    static final Set<String> OPS = Set.of("go_to", "come_to_master", "stay", "work_as", "take", "store", "look_in", "look_around",
            "hand_over", "wait_until", "return", "accompany", "lead", "follow", "recover", "flee", "sit");
    static final Set<String> OUTCOMES = Set.of("done", "failed", "cancelled", "stopped");

    static void run(MinecraftServer server) {
        pruning();
        TrackSelfTest.run(); // 0.25.0: what she makes of it, on made-up lines
        if (!ErrandSelfTest.ONLY.isEmpty()) return; // only some scripts ran: their lines can't be expected
        lines(server);
    }

    /** Old lines go; Work as steps and def lines stay; the hashes of the def lines are collected. */
    static void pruning() {
        try {
            Path dir = Files.createTempDirectory("maidbrain-outcomes");
            Path f = dir.resolve("test.jsonl");
            long now = 2_000_000;
            String old = "{\"v\":1,\"id\":\"s-1\",\"t\":100,\"kind\":\"step\",\"op\":\"take\",\"outcome\":\"done\"}";
            String oldWork = "{\"v\":1,\"id\":\"s-2\",\"t\":150,\"kind\":\"step\",\"op\":\"work_as\",\"outcome\":\"done\"}";
            String def = "{\"v\":1,\"kind\":\"def\",\"t\":90,\"routine\":\"R\",\"hash\":\"abcd1234\",\"json\":\"{}\"}";
            String version = "{\"v\":1,\"kind\":\"version\",\"mod\":\"0.24.7\",\"t\":80,\"day\":1}"; // 0.24.8
            String recent = "{\"v\":1,\"id\":\"s-3\",\"t\":" + (now - 1000) + ",\"kind\":\"step\",\"op\":\"go_to\",\"outcome\":\"done\"}";
            Files.writeString(f, version + "\n" + old + "\n" + oldWork + "\n" + def + "\n" + recent + "\n", StandardCharsets.UTF_8);
            Set<String> defs = new HashSet<>();
            String[] lastMod = {""};
            int dropped = OutcomeFiles.prune(f, now, 60, defs, lastMod);
            List<String> left = Files.readAllLines(f, StandardCharsets.UTF_8);
            check("outcome log: an old line goes (60 game days), a Work as step, a def line and (0.24.8) a version line stay, the def's hash and the version are known",
                    dropped == 1 && left.size() == 4 && !left.contains(old) && left.contains(oldWork) && left.contains(def) && left.contains(recent)
                            && left.contains(version) && defs.contains("abcd1234") && "0.24.7".equals(lastMod[0]), dropped + " dropped; " + left + "; " + lastMod[0]);
            int again = OutcomeFiles.prune(f, now, 60, new HashSet<>());
            check("outcome log: nothing more to drop, the file left as it is", again == 0 && Files.readAllLines(f, StandardCharsets.UTF_8).equals(left), again);

            // 0.25.2: her master's mark goes exactly when the line it marks goes, whatever its own age.
            String oldRun = "{\"v\":1,\"id\":\"r-1\",\"t\":100,\"kind\":\"run\",\"outcome\":\"done\"}";
            String markLate = "{\"v\":1,\"id\":\"f-1\",\"t\":" + (now - 1000) + ",\"kind\":\"feedback\",\"on\":\"r-1\",\"verdict\":\"good\",\"by\":\"master\"}";
            String markWork = "{\"v\":1,\"id\":\"f-2\",\"t\":160,\"kind\":\"feedback\",\"on\":\"s-2\",\"verdict\":\"bad\",\"by\":\"master\"}";
            String markRecent = "{\"v\":1,\"id\":\"f-3\",\"t\":" + (now - 900) + ",\"kind\":\"feedback\",\"on\":\"s-3\",\"verdict\":\"good\",\"by\":\"master\"}";
            String markGone = "{\"v\":1,\"id\":\"f-4\",\"t\":" + (now - 800) + ",\"kind\":\"feedback\",\"on\":\"s-1\",\"verdict\":\"stop\",\"by\":\"master\"}";
            Files.writeString(f, version + "\n" + oldRun + "\n" + oldWork + "\n" + markWork + "\n" + recent + "\n" + markLate + "\n" + markRecent
                    + "\n" + markGone + "\n", StandardCharsets.UTF_8);
            int marks = OutcomeFiles.prune(f, now, 60, new HashSet<>());
            List<String> after = Files.readAllLines(f, StandardCharsets.UTF_8);
            check("outcome log (0.25.2): a recent mark on an old run goes with the run, an old mark on a Work as step stays with it, a mark on a recent step stays, a mark on a line already gone goes; the order is kept",
                    marks == 3 && after.equals(List.of(version, oldWork, markWork, recent, markRecent)), marks + " dropped; " + after);
            Files.deleteIfExists(f);
            Files.deleteIfExists(dir);
        } catch (Exception e) {
            check("outcome log: pruning", false, e);
        }
    }

    /** The lines of every maid's file from this run. */
    static void lines(MinecraftServer server) {
        OutcomeFiles.flush();
        Path dir = OutcomeFiles.dir(server);
        Map<String, List<JsonObject>> byFile = new HashMap<>();
        try (Stream<Path> files = Files.isDirectory(dir) ? Files.list(dir) : Stream.empty()) {
            for (Path p : files.toList()) {
                if (!p.getFileName().toString().endsWith(".jsonl")) continue;
                List<JsonObject> mine = new ArrayList<>();
                for (String line : Files.readAllLines(p, StandardCharsets.UTF_8)) {
                    if (line.isBlank()) continue;
                    JsonObject o;
                    try {
                        o = JsonParser.parseString(line).getAsJsonObject();
                    } catch (RuntimeException e) {
                        check("outcome log: every line is JSON", false, p.getFileName() + ": " + line);
                        continue;
                    }
                    if (num(o, "t") >= since) mine.add(o);
                }
                if (!mine.isEmpty()) byFile.put(p.getFileName().toString(), mine);
            }
        } catch (Exception e) {
            check("outcome log: the files can be read", false, e);
            return;
        }
        List<JsonObject> all = byFile.values().stream().flatMap(List::stream).toList();
        List<JsonObject> steps = all.stream().filter(o -> str(o, "kind").equals("step")).toList();
        List<JsonObject> errands = all.stream().filter(o -> str(o, "kind").equals("errand")).toList();
        List<JsonObject> runs = all.stream().filter(o -> str(o, "kind").equals("run")).toList();
        check("outcome log: the scripts left errand, run and step lines", steps.size() >= 20 && !errands.isEmpty() && !runs.isEmpty(),
                byFile.size() + " files; " + errands.size() + " errands, " + runs.size() + " runs, " + steps.size() + " steps");

        // Well formed, every one.
        List<String> bad = new ArrayList<>();
        for (Map.Entry<String, List<JsonObject>> f : byFile.entrySet()) {
            Set<String> ids = new HashSet<>(), defs = new HashSet<>();
            for (JsonObject o : f.getValue()) {
                String kind = str(o, "kind");
                if (num(o, "v") != 1) bad.add("v: " + o);
                if (kind.equals("def")) {
                    defs.add(str(o, "hash"));
                    continue;
                }
                if (kind.equals("version")) continue; // 0.24.8: checked below
                if (kind.equals("feedback")) { // 0.25.1: her master's word on an outcome, from the Mind tab
                    if (!ids.add(str(o, "id"))) bad.add("id twice: " + str(o, "id"));
                    if (!Set.of("good", "bad", "stop").contains(str(o, "verdict")) || !str(o, "by").equals("master") || str(o, "on").isEmpty()
                            || !o.has("day") || !o.has("tod") || !o.has("what")) bad.add("feedback: " + o);
                    if (f.getValue().stream().noneMatch(x -> str(x, "id").equals(str(o, "on")))) bad.add("feedback on no line: " + o);
                    continue;
                }
                if (kind.equals("begin")) { // 0.26.6 (Planner's section 11): what she believes as a run or errand begins
                    if (!ids.add(str(o, "id"))) bad.add("id twice: " + str(o, "id"));
                    if (str(o, "in").isEmpty() || !o.has("day") || !o.has("tod") || !o.has("what") || !o.has("places") || !o.has("bag")
                            || !o.has("names") || !o.has("free") || !o.has("hp") || !o.has("at")) bad.add("begin: " + o);
                    continue;
                }
                if (!Set.of("errand", "run", "step").contains(kind)) bad.add("kind: " + o);
                if (!ids.add(str(o, "id"))) bad.add("id twice: " + str(o, "id"));
                if (!OUTCOMES.contains(str(o, "outcome"))) bad.add("outcome: " + o);
                long ticks = num(o, "ticks"), paused = num(o, "paused");
                if (ticks < 0 || paused < 0 || paused > ticks + 1) bad.add("ticks/paused: " + o);
                if (!o.has("day") || !o.has("tod") || !o.has("what")) bad.add("day/tod/what: " + o);
                if (kind.equals("run") && !defs.contains(str(o, "hash"))) bad.add("run before its def: " + o);
                if (kind.equals("step")) {
                    if (!OPS.contains(str(o, "op"))) bad.add("op: " + o);
                    if (!o.has("in") || !o.has("dim") || !o.has("at") || !o.has("path")) bad.add("in/dim/at/path: " + o);
                    if (str(o, "in").startsWith("r-") && !defs.contains(routineHash(f.getValue(), str(o, "in")))
                            && f.getValue().stream().anyMatch(x -> str(x, "id").equals(str(o, "in")))) bad.add("step's run without a def: " + o);
                    if (o.has("walk") && (num(o.getAsJsonObject("walk"), "actual") > ticks + 1)) bad.add("walk longer than its step: " + o);
                    if (o.has("master") && (num(o.getAsJsonObject("master"), "seen") > ticks || num(o.getAsJsonObject("master"), "seen") < 1))
                        bad.add("master in sight longer than the step (0.25.2: capped): " + o);
                }
                if (o.has("why") && !o.getAsJsonObject("why").has("key")) bad.add("why without a key: " + o);
                if (str(o, "outcome").equals("done") && o.has("why")) bad.add("done with a why: " + o);
            }
        }
        check("outcome log: every line well formed (v 1, kind, unique id, outcome, ticks and paused, def before a run's line)",
                bad.isEmpty(), bad.size() + (bad.isEmpty() ? "" : ": " + bad.subList(0, Math.min(5, bad.size()))));

        // 0.26.6 (Planner's section 11): every run and errand has its begin line, written before its first step
        Map<String, Integer> beginAt = new HashMap<>();
        for (List<JsonObject> f : byFile.values()) for (int i = 0; i < f.size(); i++) if (str(f.get(i), "kind").equals("begin")) beginAt.put(str(f.get(i), "in"), i);
        Set<String> cantBegin = Set.of("routine_gone", "bad_call", "limit", "routine_unreadable");
        Set<String> stepped = new HashSet<>();
        for (JsonObject o : steps) stepped.add(str(o, "in"));
        List<String> unbegun = new ArrayList<>();
        int ended = 0, never = 0;
        for (JsonObject o : all) {
            String kind = str(o, "kind");
            if (!kind.equals("run") && !kind.equals("errand")) continue;
            if (o.has("why") && cantBegin.contains(o.getAsJsonObject("why").get("key").getAsString())) continue;
            if (num(o, "ticks") == 0 && !stepped.contains(str(o, "id")) && !beginAt.containsKey(str(o, "id"))) { // queued, then called off: never began
                never++;
                continue;
            }
            ended++;
            if (!beginAt.containsKey(str(o, "id"))) unbegun.add(kind + " " + str(o, "what"));
        }
        check("outcome log (0.26.6): every run and errand that began has its begin line (those called off before they began have none)",
                ended > 0 && unbegun.isEmpty(), unbegun.size() + " of " + ended + " without (" + never + " never began): " + unbegun.subList(0, Math.min(5, unbegun.size())));
        List<String> late = new ArrayList<>();
        for (List<JsonObject> f : byFile.values()) for (int i = 0; i < f.size(); i++) {
            JsonObject o = f.get(i);
            if (str(o, "kind").equals("step") && beginAt.containsKey(str(o, "in")) && beginAt.get(str(o, "in")) > i) late.add(str(o, "what"));
        }
        check("outcome log (0.26.6): a begin line comes before every step of its run or errand", late.isEmpty(), late.stream().limit(3).toList());

        // 0.24.8 (Planner): which version wrote the lines. Every file of this run's (a new world's) begins with one version
        // line naming the running version, and has no other.
        String mod = local.maidbrain.outcomes.OutcomeFiles.modVersion();
        List<String> noVersion = new ArrayList<>();
        for (Map.Entry<String, List<JsonObject>> f : byFile.entrySet()) {
            List<JsonObject> vs = f.getValue().stream().filter(o -> str(o, "kind").equals("version")).toList();
            JsonObject head = f.getValue().getFirst();
            if (vs.size() != 1 || head != vs.getFirst() || !str(head, "mod").equals(mod) || !head.has("t") || !head.has("day")) noVersion.add(f.getKey() + ": " + vs);
        }
        check("outcome log (0.24.8): every file begins with a version line naming " + mod + " (with t and day), and only one", noVersion.isEmpty() && !byFile.isEmpty(),
                byFile.size() + " files; " + noVersion.stream().limit(3).toList());

        // The steps point to their errand or run.
        int pointing = 0, found = 0;
        List<String> lost = new ArrayList<>();
        for (List<JsonObject> f : byFile.values()) {
            Set<String> ends = new HashSet<>();
            for (JsonObject o : f) if (!str(o, "kind").equals("step") && !str(o, "kind").equals("def")) ends.add(str(o, "id"));
            for (JsonObject o : f) {
                if (!str(o, "kind").equals("step") || !str(o, "in").startsWith("e-")) continue;
                pointing++;
                if (ends.contains(str(o, "in"))) found++;
                else lost.add(str(o, "what"));
            }
        }
        check("outcome log: a plain errand's steps point to its errand line", pointing > 0 && found >= pointing * 0.95,
                found + " of " + pointing + (lost.isEmpty() ? "" : "; not found: " + lost.subList(0, Math.min(3, lost.size()))));

        // The fields the planner asked for, on steps the scripts ran.
        JsonObject take = first(steps, o -> str(o, "op").equals("take") && str(o, "outcome").equals("done") && o.has("walk") && o.has("kinds"));
        check("outcome log: a Take: its walk (dist, actual, short 0) and what was asked, found and moved, the containers opened and known",
                take != null && num(take.getAsJsonObject("walk"), "dist") >= 0 && num(take.getAsJsonObject("walk"), "actual") > 0
                        && num(take.getAsJsonObject("walk"), "short") == 0 && kindsOk(take, "found") && num(take, "opened") >= 1 && num(take, "known") >= 1
                        && take.has("boxes") && take.has("items"), take);
        JsonObject store = first(steps, o -> str(o, "op").equals("store") && o.has("fit"));
        check("outcome log: a Store: free slots found, whether all of it fit, what was moved", store != null && store.has("free") && kindsOk(store, null), store);
        JsonObject look = first(steps, o -> str(o, "op").equals("look_in") && o.has("boxes") && o.getAsJsonArray("boxes").size() > 0);
        check("outcome log: a look in: one box for each container opened", look != null && num(look, "opened") == look.getAsJsonArray("boxes").size(), look);
        JsonObject seenBefore = first(steps, o -> o.has("boxes") && o.getAsJsonArray("boxes").asList().stream()
                .anyMatch(b -> b.getAsJsonObject().has("age") && b.getAsJsonObject().has("kinds") && b.getAsJsonObject().has("same")));
        check("outcome log: a container seen before: its age, the kinds believed in it, how many were found as believed", seenBefore != null, seenBefore);
        JsonObject give = first(steps, o -> str(o, "op").equals("hand_over") && o.has("kinds"));
        check("outcome log: a hand-over: what was asked and handed over", give != null && kindsOk(give, null), give);
        JsonObject work = first(steps, o -> str(o, "op").equals("work_as") && o.has("task"));
        check("outcome log: a Work as: the task, the ticks asked and worked, what she gained", work != null && num(work, "asked") > 0
                && num(work, "worked") > 0 && work.has("gain") && work.has("bag_left"), work);
        // 0.24.6 (Planner): when in a Work as her bag grew, first and last, in worked ticks
        List<JsonObject> grew = steps.stream().filter(o -> str(o, "op").equals("work_as") && o.has("gain")
                && o.getAsJsonObject("gain").entrySet().stream().anyMatch(e -> e.getValue().getAsInt() > 0)).toList();
        List<JsonObject> grewNoWhen = grew.stream().filter(o -> !(o.has("gain_at") && num(o.getAsJsonObject("gain_at"), "first") >= 1
                && num(o.getAsJsonObject("gain_at"), "first") <= num(o.getAsJsonObject("gain_at"), "last")
                && num(o.getAsJsonObject("gain_at"), "last") <= num(o, "worked"))).toList();
        check("outcome log (0.24.6): every Work as that gained says when (gain_at: first <= last <= worked)", !grew.isEmpty() && grewNoWhen.isEmpty(),
                grew.size() + " gained; without a when: " + grewNoWhen.stream().limit(2).toList() + "; e.g. "
                        + grew.stream().limit(1).map(o -> String.valueOf(o.get("gain_at")) + " of " + num(o, "worked")).toList());
        // 0.26.6 (Planner's ask): her cuts on every Work as line; her Wheat gained is her Wheat cuts
        if (local.maidbrain.outcomes.Outcomes.cutsCounted()) {
            List<JsonObject> works = steps.stream().filter(o -> str(o, "op").equals("work_as") && !str(o, "passed").equals("true")).toList();
            List<JsonObject> noCuts = works.stream().filter(o -> !o.has("cuts")).toList();
            check("outcome log (0.26.6): every Work as line has her cuts, and some cut", !works.isEmpty() && noCuts.isEmpty()
                    && works.stream().anyMatch(o -> num(o, "cuts") > 0), noCuts.stream().limit(2).toList());
            List<JsonObject> wheat = works.stream().filter(o -> o.has("cuts_by") && o.getAsJsonObject("cuts_by").has("minecraft:wheat")
                    && !str(o, "bag_left").equals("true") && o.has("gain")).toList();
            List<JsonObject> off = wheat.stream().filter(o -> !o.getAsJsonObject("gain").has("minecraft:wheat")
                    || o.getAsJsonObject("gain").get("minecraft:wheat").getAsInt() != o.getAsJsonObject("cuts_by").get("minecraft:wheat").getAsInt()).toList();
            check("outcome log (0.26.6): a Work as's Wheat gained is her Wheat cuts", !wheat.isEmpty() && off.size() * 10 <= wheat.size(),
                    off.size() + " of " + wheat.size() + " off: " + off.stream().limit(2).map(o -> o.get("gain") + " " + o.get("cuts_by")).toList());
        } else check("outcome log (0.26.6): her cuts are counted (the hook into TLM's farm behaviour)", false, "not applied");
        JsonObject failed = first(steps, o -> str(o, "outcome").equals("failed") && o.has("why"));
        check("outcome log: a failed step with its why key", failed != null, failed);
        JsonObject called = first(all, o -> (str(o, "outcome").equals("stopped") || str(o, "outcome").equals("cancelled")) && o.has("by"));
        check("outcome log: something stopped or cancelled, saying by whom", called != null, called);
        JsonObject run = first(runs, o -> o.has("routine") && o.has("hash") && o.has("as") && num(o, "actions") >= 1);
        check("outcome log: a run: its routine, hash, how it ran, its actions", run != null, run);
        List<JsonObject> routineSteps = steps.stream().filter(o -> str(o, "in").startsWith("r-")).toList();
        check("outcome log: a routine's steps carry their line", !routineSteps.isEmpty() && routineSteps.stream().allMatch(o -> num(o, "line") >= 1),
                routineSteps.size() + " routine steps");
        JsonObject expected = first(steps, o -> o.has("walk") && o.getAsJsonObject("walk").has("expected"));
        check("outcome log: a walk with the pathfinder's expected ticks", expected != null, expected);
        // 0.24.1 (Planner): when in the walk that plan was searched
        List<JsonObject> unstamped = steps.stream().filter(o -> o.has("walk") && o.getAsJsonObject("walk").has("expected")
                && !(o.getAsJsonObject("walk").has("planned_at") && num(o.getAsJsonObject("walk"), "planned_at") <= num(o.getAsJsonObject("walk"), "expected"))).toList();
        check("outcome log (0.24.1): every walk's expected says when its plan was made (planned_at, no later than expected)", unstamped.isEmpty(), unstamped.stream().limit(2).toList());
        // 0.24.0: the walk back skipped as she goes straight on had a line, done in no time over 44 blocks
        List<JsonObject> instant = steps.stream().filter(o -> str(o, "outcome").equals("done") && o.has("walk")
                && num(o.getAsJsonObject("walk"), "actual") == 0 && num(o.getAsJsonObject("walk"), "dist") > 6).toList();
        check("outcome log: no walk done in no time from far off (a walk she left out has no line)", instant.isEmpty(), instant.stream().limit(2).toList());
        // and a test's teleport is not walked: no more blocks walked than a walker could in the ticks the step took
        List<JsonObject> leaps = steps.stream().filter(o -> o.has("path") && num(o.getAsJsonObject("path"), "walked") > 1 + 4 * num(o, "ticks")).toList();
        check("outcome log: blocks walked within what the ticks allow (a teleport is not walked)", leaps.isEmpty(), leaps.stream().limit(2).toList());
        // 0.24.2 (Planner): a visit started over (a pause, a reload) recorded its start again, each kind twice
        List<JsonObject> twice = steps.stream().filter(o -> !str(o, "op").equals("hand_over") && o.has("kinds") && kindTwice(o)).toList();
        check("outcome log (0.24.2): no container step with the same kind twice (hand-overs aside)", twice.isEmpty(), twice.stream().limit(2).toList());
        List<JsonObject> noFit = steps.stream().filter(o -> str(o, "op").equals("store") && str(o, "outcome").equals("done")
                && num(o, "opened") > 0 && !o.has("fit")).toList();
        check("outcome log (0.24.2): every Store done with containers opened says whether all of it fit", noFit.isEmpty(), noFit.stream().limit(2).toList());
        // 0.24.3: a walk TLM's pathfinder planned says so (the takeover test's walk with her own pathfinder switched off)
        JsonObject tlm = first(steps, o -> o.has("path") && num(o.getAsJsonObject("path"), "tlm") > 0 && num(o.getAsJsonObject("path"), "plans") == 0
                && o.has("walk") && !o.getAsJsonObject("walk").has("expected"));
        check("outcome log (0.24.3): a walk planned by TLM's pathfinder counts it (path.tlm), and has no expected ticks of hers", tlm != null, tlm);
        // 0.24.4: a walk of hers with no plan counted (in play: the walk home after a put-away, twice; here: a check_seen walk)
        List<JsonObject> unplanned = steps.stream().filter(o -> o.has("walk") && o.has("path") && num(o.getAsJsonObject("path"), "walked") > 4
                && num(o.getAsJsonObject("path"), "plans") == 0 && num(o.getAsJsonObject("path"), "tlm") == 0).toList();
        check("outcome log (0.24.4): every walk of more than 4 blocks has a plan counted, hers or TLM's", unplanned.isEmpty(), unplanned.stream().limit(2).toList());
        JsonObject stayAt = first(steps, o -> str(o, "op").equals("stay") && o.has("line") && o.has("place"));
        check("outcome log (0.24.4): a routine's stay names the household place she stayed at", stayAt != null, stayAt);
        JsonObject errand = first(errands, o -> o.has("errand") && o.has("hp") && o.has("bag"));
        check("outcome log: an errand: its kind, her health and bag when it began", errand != null, errand);
        List<JsonObject> waits = steps.stream().filter(o -> str(o, "op").equals("wait_until")).toList();
        check("outcome log: a Wait until: the ticks it was to wait; failed only with why timeout (or it couldn't start)",
                waits.stream().allMatch(OutcomesSelfTest::waitOk), waits.size() + " Wait until: " + waits.stream().filter(o -> !waitOk(o)).limit(2).toList());
    }

    static boolean kindTwice(JsonObject o) {
        Set<String> seen = new HashSet<>();
        for (var k : o.getAsJsonArray("kinds")) {
            String item = str(k.getAsJsonObject(), "item");
            if (!item.isEmpty() && !seen.add(item)) return true;
        }
        return false;
    }

    static boolean waitOk(JsonObject o) {
        String out = str(o, "outcome"), key = o.has("why") ? str(o.getAsJsonObject("why"), "key") : "";
        if (key.equals("start")) return true;
        if (!o.has("asked")) return false;
        return !out.equals("failed") || key.equals("timeout") || key.equals("step");
    }

    static String routineHash(List<JsonObject> f, String runId) {
        for (JsonObject o : f) if (str(o, "id").equals(runId)) return str(o, "hash");
        return "";
    }

    static boolean kindsOk(JsonObject o, String need) {
        if (!o.has("kinds")) return false;
        for (JsonElement k : o.getAsJsonArray("kinds")) {
            JsonObject kj = k.getAsJsonObject();
            if (!kj.has("item") || !kj.has("asked") || !kj.has("moved")) return false;
            if (need != null && !kj.has(need) && !str(kj, "item").isEmpty()) return false; // a loose name nothing matched has no count
        }
        return o.getAsJsonArray("kinds").size() > 0;
    }

    static JsonObject first(List<JsonObject> list, Predicate<JsonObject> p) {
        for (JsonObject o : list) if (p.test(o)) return o;
        return null;
    }

    static String str(JsonObject o, String k) {
        if (o == null) return "";
        JsonElement e = o.get(k);
        return e == null || !e.isJsonPrimitive() ? "" : e.getAsString();
    }

    static long num(JsonObject o, String k) {
        if (o == null) return -1;
        JsonElement e = o.get(k);
        try {
            return e == null || !e.isJsonPrimitive() ? -1 : e.getAsLong();
        } catch (RuntimeException ex) {
            return -1;
        }
    }
}
