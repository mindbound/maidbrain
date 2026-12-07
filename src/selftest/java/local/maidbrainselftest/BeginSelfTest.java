package local.maidbrainselftest;

import static local.maidbrainselftest.ErrandSelfTest.level;
import static local.maidbrainselftest.ErrandSelfTest.owner;
import static local.maidbrainselftest.ErrandSelfTest.server;
import static local.maidbrainselftest.RoutinePhase3SelfTest.outcomeLines;
import static local.maidbrainselftest.RoutinePhase3SelfTest.run;
import static local.maidbrainselftest.RoutinePhase3SelfTest.step;
import static local.maidbrainselftest.RoutinePhase3SelfTest.str;
import static local.maidbrainselftest.SelfTest.check;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.List;
import javax.annotation.Nullable;
import local.maidbrain.outcomes.Outcomes;
import local.maidbrain.routine.Mentions;
import local.maidbrain.routine.Program;
import local.maidbrain.routine.ProgramJson;
import local.maidbrain.routine.Spec;
import local.maidbrain.world.Errands;
import local.maidbrain.world.Places;
import local.maidbrain.world.WorldTools;

/**
 * 0.26.6: the begin line (what she believes as a run or a plain errand begins, for Planner's simulator), a Work as until
 * that reads her eyes looked over once before it ends her work (the lead's decision), her cuts on a Work as line, and the
 * walk of a step leading her master.
 */
final class BeginSelfTest {
    private BeginSelfTest() {}

    static long leadFrom;
    static double untilHour;

    static void pure() {
        Program p = ProgramJson.read("""
                {"steps": [{"do": "if", "when": {"and": [{">=": [{"ripe_at": "rt patch"}, 0]}, {">=": [{"in_containers": ["#c:seeds", "rt shed"]}, 0]}]},
                            "then": [{"do": "go_to", "place": "rt a"}]},
                  {"do": "take", "items": {"item": "Stick", "count": {"+": [{"in_bag": "Bread"}, 1]}}, "place": "rt shed"},
                  {"do": "work_as", "task": "Farm", "hours": 0.5, "until": {"=": [{"health": []}, 0]}}]}""").program();
        Mentions.Named n = Mentions.of(p);
        check("begin (0.26.6): what a routine names: its places, items and classes, tasks, as written, from steps and sensors alike",
                n.places().equals(new java.util.LinkedHashSet<>(List.of("rt patch", "rt shed", "rt a")))
                        && n.items().containsAll(List.of("#c:seeds", "Stick", "Bread")) && n.items().size() == 3 && n.tasks().equals(java.util.Set.of("Farm")), n);
        Program.Value eyes = ProgramJson.read("""
                {"steps": [{"do": "work_as", "task": "Farm", "hours": 1, "until": {"or": [{"<": [{"health": []}, 3]}, {"=": [{"ripe_at": "rt patch"}, 0]}]}}]}""")
                .program().steps.getFirst().params.get("until");
        Program.Value bag = ProgramJson.read("""
                {"steps": [{"do": "work_as", "task": "Farm", "hours": 1, "until": {">=": [{"in_bag": "Wheat"}, 64]}}]}""").program().steps.getFirst().params.get("until");
        check("begin (0.26.6): an until reads her eyes when a sensor her eyes feed is anywhere in it; one on her bag doesn't",
                Spec.readsEyes(eyes) && !Spec.readsEyes(bag) && Spec.EYE_SENSORS.contains("hostiles_in_sight"), eyes + " " + bag);
    }

    @Nullable
    static JsonObject first(List<JsonObject> ls, String kind) {
        for (JsonObject o : ls) if (kind.equals(str(o, "kind"))) return o;
        return null;
    }

    static void steps(ErrandSelfTest.Script u) {
        u.then("begin (0.26.6): what a routine names, and which untils read her eyes", 5, BeginSelfTest::pure, () -> true, () -> {});

        u.then("begin (0.26.6): a run's begin line: what she believes as it begins", 600, () -> {
            RoutineSelfTest.begin();
            RoutinePhase3SelfTest.since = level.getGameTime();
            run("rt begin", """
                    {"steps": [{"do": "if", "when": {"and": [{">=": [{"ripe_at": "rt patch"}, 0]}, {">=": [{"in_containers": ["#c:seeds", "rt shed"]}, 0]}]},
                                "then": [{"do": "look_around"}]},
                      {"do": "if", "when": {">": [{"room_at": ["Stick", "rt shed"]}, 100000]}, "then": [{"do": "work_as", "task": "Farm", "hours": 0.1}]},
                      {"do": "if", "when": {"place_exists": "rt nether"}, "then": [{"do": "note", "text": "rt begin noted"}]}]}""");
        }, () -> Errands.get(RoutineSelfTest.aya) == null && !RoutineSelfTest.since("errand_done").isEmpty(), () -> {
            List<JsonObject> ls = outcomeLines();
            JsonObject b = first(ls, "begin");
            JsonObject runLine = ls.stream().filter(o -> str(o, "kind").equals("run") && str(o, "routine").equals("rt begin")).findFirst().orElse(null);
            JsonObject look = step(ls, "look_around");
            check("begin (0.26.6): ... one begin line, in the run, written before its first step", b != null && runLine != null && look != null
                    && str(b, "in").equals(str(runLine, "id")) && str(b, "what").equals("rt begin") && ls.indexOf(b) < ls.indexOf(look)
                    && ls.stream().filter(o -> str(o, "kind").equals("begin") && str(o, "in").equals(str(runLine, "id"))).count() == 1, b);
            if (b == null) return;
            String mode = RoutineSelfTest.aya.isHomeModeEnable() ? "home" : "follow";
            check("begin (0.26.9): ... her mode on the begin line and the run line (Planner's ask), as her master set it",
                    str(b, "mode").equals(mode) && runLine != null && str(runLine, "mode").equals(mode) && Outcomes.mode(RoutineSelfTest.aya).equals(mode),
                    mode + " | " + str(b, "mode") + " | " + (runLine == null ? null : str(runLine, "mode")));
            check("begin (0.26.6): ... herself and the moment: where, her bag and free slots, health, food, favorability, master, hostiles, rain, weather",
                    b.has("at") && b.has("dim") && b.has("bag") && b.get("free").getAsInt() >= 0 && b.get("hp").getAsDouble() > 0 && b.has("food")
                            && b.has("favorability") && b.get("master_near").isJsonPrimitive() && b.get("hostiles").getAsInt() >= 0 && b.has("raining") && b.has("weather"), b);
            JsonObject places = b.getAsJsonObject("places");
            JsonObject shed = places == null ? null : places.getAsJsonObject("rt shed");
            check("begin (0.26.6): ... each place it names, and only those", places != null && places.keySet().equals(java.util.Set.of("rt patch", "rt shed", "rt nether")), places);
            JsonArray boxes = shed == null || !shed.has("boxes") ? null : shed.getAsJsonArray("boxes");
            JsonObject box = boxes == null || boxes.isEmpty() ? null : boxes.get(0).getAsJsonObject();
            check("begin (0.26.6): ... the shed she has looked into: there, where, the containers she remembers (known), how long since, in and room by id, each box",
                    shed != null && shed.get("exists").getAsBoolean() && shed.has("at") && shed.get("known").getAsInt() >= 1 && shed.get("looked_age").getAsLong() >= 0
                            && shed.getAsJsonObject("room").has("minecraft:stick") && shed.has("in") && box != null && box.has("at") && box.has("age")
                            && box.has("free") && box.has("items") && boxes.size() == shed.get("known").getAsInt(), shed);
            JsonObject nether = places == null ? null : places.getAsJsonObject("rt nether");
            check("begin (0.26.6): ... a place in another dimension: there, its dimension, no container she knows, no look", nether != null
                    && nether.get("exists").getAsBoolean() && str(nether, "dim").equals("minecraft:the_nether") && nether.get("known").getAsInt() == 0
                    && !nether.has("looked_age") && !nether.has("crops"), nether);
            JsonObject patch = places == null ? null : places.getAsJsonObject("rt patch");
            Places.Place pp = Places.get(server).find(owner, "rt patch");
            JsonObject c = pp == null ? null : Outcomes.crops(RoutineSelfTest.aya, pp.pos(), level.getGameTime());
            boolean knows = c != null && c.get("total").getAsInt() > 0;
            check("begin (0.26.6): ... the patch: its crops, as a Work as line has them, when she remembers some", patch != null && patch.has("crops") == knows
                    && (!knows || patch.getAsJsonObject("crops").has("ripe") && patch.getAsJsonObject("crops").has("stages")), knows + " " + patch);
            JsonObject names = b.getAsJsonObject("names"), tasks = b.getAsJsonObject("tasks");
            check("begin (0.26.6): ... names: Stick is minecraft:stick, the class #c:seeds its kinds; tasks: Farm by its id", names != null
                    && names.getAsJsonArray("Stick").size() == 1 && names.getAsJsonArray("Stick").get(0).getAsString().equals("minecraft:stick")
                    && names.getAsJsonArray("#c:seeds").asList().stream().anyMatch(e -> e.getAsString().equals("minecraft:wheat_seeds"))
                    && tasks != null && str(tasks, "Farm").equals("touhou_little_maid:farm"), names + " " + tasks);
        });

        u.then("begin (0.26.6): a plain errand's begin line", 900, () -> {
            RoutineSelfTest.begin();
            RoutinePhase3SelfTest.since = level.getGameTime();
            WorldTools.goTo(RoutineSelfTest.aya, "rt a", "return", 0);
        }, () -> Errands.get(RoutineSelfTest.aya) == null && (!RoutineSelfTest.since("errand_done").isEmpty() || !RoutineSelfTest.since("errand_failed").isEmpty()), () -> {
            List<JsonObject> ls = outcomeLines();
            JsonObject e = first(ls, "errand"), b = first(ls, "begin");
            check("begin (0.26.6): ... in the errand, before its steps, with the place it goes to", e != null && b != null && str(b, "in").equals(str(e, "id"))
                    && b.getAsJsonObject("places").has("rt a") && b.getAsJsonObject("places").getAsJsonObject("rt a").get("exists").getAsBoolean()
                    && ls.indexOf(b) < ls.indexOf(first(ls, "step")), b + " | " + e);
            String mode = RoutineSelfTest.aya.isHomeModeEnable() ? "home" : "follow";
            check("begin (0.26.9): ... the errand's begin and end lines say her mode", e != null && b != null && str(b, "mode").equals(mode) && str(e, "mode").equals(mode),
                    mode + " | " + (b == null ? null : str(b, "mode")) + " | " + (e == null ? null : str(e, "mode")));
        });

        u.then("until (0.26.7): an until her eyes feed: when it holds, a glance at once toward each way not seen lately, then it decides", 1800, () -> {
            RoutineSelfTest.begin();
            RoutinePhase3SelfTest.since = level.getGameTime();
            double h = Math.floorMod(level.getDayTime() + 6000, 24000) / 1000.0;
            untilHour = h + 0.15;
            if (untilHour >= 23.9) untilHour = -1;
            run("rt until eyes", """
                    {"steps": [{"do": "work_as", "task": "Farm", "hours": 0.5, "until": {"and": [{">=": [{"time": []}, %s]}, {">=": [{"crops_at": "rt patch"}, 0]}]}}]}"""
                    .formatted(untilHour < 0 ? "0" : String.valueOf(untilHour)));
        }, () -> Errands.get(RoutineSelfTest.aya) == null && !RoutineSelfTest.since("errand_done").isEmpty(), () -> {
            JsonObject w = step(outcomeLines(), "work_as");
            if (untilHour < 0) {
                check("until (0.26.7): ... (near midnight: passed at once)", w != null && str(w, "ended").equals("until"), w);
                return;
            }
            // 0.26.6 looked round for 60 ticks first (worked 160 to 400); 0.26.7 checks in the tick the until holds
            check("until (0.26.7): ... ended until, checked once (until_looks 1, until_glanced 0 to 3 glances, no ticks of its own)", w != null
                    && str(w, "ended").equals("until") && w.has("until_looks") && w.get("until_looks").getAsInt() == 1 && w.has("until_glanced")
                    && w.get("until_glanced").getAsInt() >= 0 && w.get("until_glanced").getAsInt() <= 3
                    && w.get("worked").getAsInt() >= 100 && w.get("worked").getAsInt() <= 330, w);
            check("until (0.26.6): ... and her cuts are on the line (counted at TLM's harvest)", w != null && Outcomes.cutsCounted() && w.has("cuts")
                    && w.get("cuts").getAsInt() >= 0 && (w.get("cuts").getAsInt() == 0) != w.has("cuts_by"), w);
        });

        u.then("lead (0.26.6): leading her master: the step's walk, with the ticks she waited for him", 2400, () -> {
            RoutineSelfTest.begin();
            RoutinePhase3SelfTest.since = level.getGameTime();
            var a = RoutineSelfTest.aya;
            net.minecraft.core.BlockPos at = RoutineSelfTest.at;
            a.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
            SelfTest.p.moveTo(at.getX() - 1 + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
            leadFrom = level.getGameTime();
            String said = WorldTools.leadTo(a, "rt b", "", 0);
            check("lead (0.26.6): ... she sets off", Errands.get(a) != null, said);
        }, () -> {
            var a = RoutineSelfTest.aya;
            if (Errands.get(a) != null && level.getGameTime() - leadFrom > 120) SelfTest.p.moveTo(a.getX() - 1, a.getY(), a.getZ(), 0, 0); // then he follows
            return Errands.get(a) == null;
        }, () -> {
            JsonObject l = step(outcomeLines(), "lead");
            JsonObject w = l == null ? null : l.getAsJsonObject("walk");
            net.minecraft.core.BlockPos pb = RoutineSelfTest.pb;
            check("lead (0.26.6): ... its line has a walk to the place, and how long she waited for him (he stayed behind at first)", w != null
                    && w.has("to_at") && w.getAsJsonArray("to_at").get(0).getAsInt() == pb.getX() && w.getAsJsonArray("to_at").get(2).getAsInt() == pb.getZ()
                    && w.has("waited") && w.get("waited").getAsLong() > 0 && w.get("waited").getAsLong() <= w.get("actual").getAsLong(), l);
            var base = ErrandSelfTest.base;
            SelfTest.p.moveTo(base.getX() - 3 + 0.5, base.getY(), base.getZ() - 3 + 0.5, 0, 0);
        });
    }
}
