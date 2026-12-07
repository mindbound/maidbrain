package local.maidbrainselftest;

import static local.maidbrainselftest.ErrandSelfTest.level;
import static local.maidbrainselftest.RoutinePhase3SelfTest.outcomeLines;
import static local.maidbrainselftest.RoutinePhase3SelfTest.str;
import static local.maidbrainselftest.SelfTest.check;

import com.google.gson.JsonObject;
import java.util.List;
import java.util.function.Supplier;
import local.maidbrain.MaidBrainConfig;
import local.maidbrain.outcomes.TrackRecord;
import local.maidbrain.routines.RoutineTools;
import local.maidbrain.routines.Runner;
import local.maidbrain.server.Alerts;
import local.maidbrain.world.Errands;
import local.maidbrain.world.SetBack;
import local.maidbrain.world.WorldTools;
import net.minecraft.core.BlockPos;

/**
 * 0.26.8 (the user's decision, 2026-12-07, after Day 68: in follow mode Touhou Little Maid Personality's follow movement
 * set her back on her way again and again): her routine task waits while she follows her master; the watch for being set
 * back on a walk, its report and its count in the outcome log; and the shift line naming every slow run.
 */
final class FollowSelfTest {
    private FollowSelfTest() {}

    static Supplier<Boolean> jumpsWas;
    static long cycleFrom, holdUntil;
    static int cycles;
    static boolean arrived;
    static BlockPos start;

    /** A walk to {@code goal} fed to the watch, a position every tick: how many set-backs. */
    static int walk(double[][] points, int ticksPerLeg, double[] goal) {
        SetBack.Watch w = new SetBack.Watch();
        int backs = 0;
        long t = 0;
        for (int i = 0; i + 1 < points.length; i++) {
            double[] a = points[i], b = points[i + 1];
            for (int k = 0; k < ticksPerLeg; k++, t++) {
                double f = k / (double) ticksPerLeg;
                double px = a[0] + (b[0] - a[0]) * f, py = a[1] + (b[1] - a[1]) * f, pz = a[2] + (b[2] - a[2]) * f;
                double g = Math.sqrt((goal[0] - px) * (goal[0] - px) + (goal[1] - py) * (goal[1] - py) + (goal[2] - pz) * (goal[2] - pz));
                if (w.feed(px, py, pz, g, t)) backs++;
            }
        }
        return backs;
    }

    static void pure() {
        int straight = walk(new double[][]{{0, 64, 0}, {20, 64, 0}}, 100, new double[]{20, 64, 0});
        double[][] shuttle = new double[11][];
        for (int i = 0; i < shuttle.length; i++) shuttle[i] = i % 2 == 0 ? new double[]{45.5, 66, 8.5} : new double[]{47, 66, 12.9};
        int back = walk(shuttle, 20, new double[]{45.5, 66, 18.5}); // Day 68: towards the storage room, then jumped back
        int around = walk(new double[][]{{0, 64, 0}, {5, 64, 0}, {5, 64, 2}, {0, 64, 2}, {-5, 64, 2}}, 25, new double[]{-5, 64, 2}); // a U round a wall
        int stairs = walk(new double[][]{{0, 64, 0}, {3, 65, 0}, {3, 66, 3}, {0, 67, 3}, {0, 68, 0}, {3, 69, 0}}, 15, new double[]{3, 69, 0}); // a spiral
        double[][] jostle = new double[30][];
        for (int i = 0; i < jostle.length; i++) jostle[i] = new double[]{i % 2 == 0 ? 0 : 1.2, 64, 0};
        int still = walk(jostle, 10, new double[]{20, 64, 0});
        int deadEnd = walk(new double[][]{{0, 64, 0}, {6, 64, 0}, {0, 64, 0}, {0, 64, 8}}, 30, new double[]{8, 64, 8}); // a dead end, then the way round
        check("set-back (0.26.8): a straight walk, a U round a wall, a spiral stair and jostling on one spot aren't set-backs; Day 68's"
                        + " shuttle (towards the storage room, then back where she was) is one each time she's back (4 in 200 ticks), its far end isn't; a dead"
                        + " end walked back out of is one (progress lost)",
                straight == 0 && around == 0 && stairs == 0 && still == 0 && back == 4 && deadEnd == 1,
                straight + " " + around + " " + stairs + " " + still + " " + back + " " + deadEnd);
        // the shift line: every slow run named, slowest first (Day 68 had two, and the line named one)
        List<JsonObject> lines = new java.util.ArrayList<>();
        long[] actives = {1040, 1000, 1060, 980, 1020, 1958 * 1L, 1000, 1700, 1010};
        int t = 1000;
        for (long a : actives) {
            JsonObject o = new JsonObject();
            o.addProperty("kind", "run");
            o.addProperty("as", "task");
            o.addProperty("routine", "rt slow");
            o.addProperty("hash", "h");
            o.addProperty("outcome", "done");
            o.addProperty("t", t += 2000);
            o.addProperty("tod", 3000);
            o.addProperty("ticks", a);
            o.addProperty("paused", 0);
            o.addProperty("walked_sum", a > 1500 ? 400 : 150);
            lines.add(o);
        }
        List<TrackRecord.Daily> d = TrackRecord.daily(lines, 0, 1.5, null);
        String text = d.isEmpty() ? "" : d.getFirst().text();
        check("shift line (0.26.8): two slow runs are both named, slowest first, each with how much longer her way was",
                text.contains("2 took longer: 1.6 min (her way 250 blocks longer) and 85 s (her way 250 blocks longer)") && !text.contains("one took"), text);
    }

    static void steps(ErrandSelfTest.Script u) {
        u.then("follow (0.26.8): the set-back watch and the shift line", 5, FollowSelfTest::pure, () -> true, () -> {});

        u.then("head (0.26.8): with aimTurnsHead on, an aimed glance turns her head that way (the user's temporary switch)", 5, () -> {}, () -> true, () -> {
            var a = RoutineSelfTest.aya;
            local.maidbrain.senses.Coverage.reset(a);
            a.setYHeadRot(0);
            MaidBrainConfig.AIM_TURNS_HEAD.set(true);
            try {
                for (int i = 0; i < 3; i++) local.maidbrain.senses.BlockSight.passive(a);
            } finally {
                MaidBrainConfig.AIM_TURNS_HEAD.set(false);
            }
            var lc = a.getLookControl();
            double dx = lc.getWantedX() - a.getX(), dz = lc.getWantedZ() - a.getZ();
            int towards = local.maidbrain.senses.Coverage.sector((float) (Math.atan2(dz, dx) * 180 / Math.PI) - 90f);
            check("head (0.26.8): ... her look control is set 8 blocks out the way the third glance was aimed (not where her head pointed)",
                    lc.isLookingAtTarget() && Math.abs(Math.sqrt(dx * dx + dz * dz) - 8) < 0.01 && towards != 0, lc.getWantedX() + " " + lc.getWantedZ() + " " + towards);
            local.maidbrain.senses.Coverage.reset(a);
        });

        u.then("follow (0.26.8): set back on her way again and again: she counts it and tells you once", 1600, () -> {
            var a = RoutineSelfTest.aya;
            RoutineSelfTest.begin();
            RoutinePhase3SelfTest.since = level.getGameTime();
            jumpsWas = Alerts.followJumps;
            Alerts.followJumps = () -> true;
            start = RoutineSelfTest.at;
            a.moveTo(start.getX() + 0.5, start.getY(), start.getZ() + 0.5, 0, 0);
            cycles = 0;
            arrived = false;
            holdUntil = level.getGameTime() + 30; // she walks fast (12 blocks in under 30 ticks): held a moment first
            String said = WorldTools.goTo(a, "rt b", "return", 0);
            check("follow (0.26.8): ... (she sets off for rt b, following her master)", Errands.get(a) != null && !a.isHomeModeEnable(), said);
        }, () -> {
            var a = RoutineSelfTest.aya;
            long now = level.getGameTime();
            if (Errands.get(a) == null) return true;
            if (cycles == 4 && holdUntil <= now && a.blockPosition().distSqr(RoutineSelfTest.pb) <= 9) {
                arrived = true; // there: the walk back to her master isn't this test's
                return true;
            }
            if (holdUntil > now) { // as after Personality's jump: back where she was, a moment before she walks on
                a.moveTo(start.getX() + 0.5, start.getY(), start.getZ() + 0.5, a.getYRot(), 0);
                return false;
            }
            if (cycles < 4 && a.distanceToSqr(start.getX() + 0.5, a.getY(), start.getZ() + 0.5) >= 25) {
                cycles++;
                holdUntil = now + 30;
                a.moveTo(start.getX() + 0.5, start.getY(), start.getZ() + 0.5, a.getYRot(), 0);
            }
            return false;
        }, () -> {
            Alerts.followJumps = jumpsWas;
            if (Errands.get(RoutineSelfTest.aya) != null) Errands.endQuietly(RoutineSelfTest.aya, "the test's walk is done");
            List<String> told = RoutineSelfTest.since("walk_set_back");
            JsonObject step = RoutinePhase3SelfTest.step(outcomeLines(), "go_to");
            int counted = step == null || !step.getAsJsonObject("path").has("set_back") ? 0 : step.getAsJsonObject("path").get("set_back").getAsInt();
            check("follow (0.26.8): ... she was set back four times and got there", cycles == 4 && arrived, cycles + " " + RoutineSelfTest.aya.blockPosition());
            check("follow (0.26.8): ... told once, at the third, with Personality's follow movement named as she follows you",
                    told.size() == 1 && told.getFirst().contains("On her way to rt b, she keeps being set back (3 times")
                            && told.getFirst().contains("Personality's follow movement") && told.getFirst().contains("Stay home"), told);
            check("follow (0.26.8): ... and her walk's line counts them (path.set_back: one each)", counted == 4, step);
        });

        u.then("follow (0.26.8): her routine task waits while she follows you, and starts once she stays home", 900, () -> {
            var a = RoutineSelfTest.aya;
            RoutineSelfTest.begin();
            MaidBrainConfig.ROUTINE_FOLLOW_WAITS.set(true);
            RoutineSelfTest.save("rt follow wait", """
                    {"steps": [{"do": "stay", "hours": 0.05}, {"do": "note", "text": "follow wait ran"}]}""");
            String said = RoutineTools.run(a, "rt follow wait", "task");
            check("follow (0.26.8): ... her AI is told it waits while she follows", Runner.onTask(a) && said.contains("It waits while you follow your master"), said);
            cycleFrom = level.getGameTime();
        }, () -> level.getGameTime() - cycleFrom >= 120, () -> {
            var a = RoutineSelfTest.aya;
            List<String> told = RoutineSelfTest.since("routine_waits");
            check("follow (0.26.8): ... no run in 6 seconds of her work shift, and you're told once",
                    Errands.get(a) == null && told.size() == 1 && told.getFirst().contains("Her routine \"rt follow wait\" waits while she follows you"), told + " " + Errands.get(a));
            RoutinePhase3SelfTest.since = level.getGameTime(); // 0.26.9: the begin line of the run that starts
            a.setHomeModeEnable(true);
            cycleFrom = level.getGameTime();
        });

        u.then("follow (0.26.8): ... she stays home: it starts", 400, () -> {}, () -> Runner.isTask(Errands.get(RoutineSelfTest.aya)) && waitBegin() != null, () -> {
            var a = RoutineSelfTest.aya;
            check("follow (0.26.8): ... her run starts once she stays home, without another report", Runner.isTask(Errands.get(a))
                    && RoutineSelfTest.since("routine_waits").size() == 1, Errands.get(a));
            com.google.gson.JsonObject b = waitBegin();
            check("follow (0.26.9): ... and its begin line says she's home", b != null && RoutinePhase3SelfTest.str(b, "mode").equals("home"), b);
            Runner.stopForGood(a);
            a.setHomeModeEnable(false);
            MaidBrainConfig.ROUTINE_FOLLOW_WAITS.set(false);
        });
    }

    /** 0.26.9: the begin line of "rt follow wait" since the switch to home mode (written on the run's first tick), or null. */
    @org.jetbrains.annotations.Nullable
    private static com.google.gson.JsonObject waitBegin() {
        return RoutinePhase3SelfTest.outcomeLines().stream()
                .filter(o -> RoutinePhase3SelfTest.str(o, "kind").equals("begin") && RoutinePhase3SelfTest.str(o, "what").equals("rt follow wait"))
                .findFirst().orElse(null);
    }
}
