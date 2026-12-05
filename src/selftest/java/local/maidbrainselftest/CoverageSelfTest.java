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
import java.util.Arrays;
import java.util.List;
import local.maidbrain.routines.WorkAs;
import local.maidbrain.senses.BlockSight;
import local.maidbrain.senses.Coverage;
import local.maidbrain.world.ContainerMemory;
import local.maidbrain.world.Containers;
import local.maidbrain.world.Errands;
import local.maidbrain.world.FarmNudge;
import local.maidbrain.world.Places;
import local.maidbrain.world.WorldTools;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.properties.ChestType;

/**
 * 0.26.7: looking around in the background (which ways she has looked, aimed passive glances, the fill-in before an until
 * her eyes feed decides), TLM's farm search brought forward when she knows of a ripe crop, a double chest as one container
 * by either half, the bounds of the crops on a Work as line, and where she believes her master is on the begin line.
 */
final class CoverageSelfTest {
    private CoverageSelfTest() {}

    static long workFrom, ripenedAt, doneAt, nudgesBefore;
    static int wheatBefore;
    static double[] term;
    static int towardPatch;
    static BlockPos ripe;

    static float yawTo(BlockPos from, BlockPos to) {
        return (float) (Mth.atan2(to.getZ() - from.getZ(), to.getX() - from.getX()) * Mth.RAD_TO_DEG) - 90f;
    }

    static float pitchTo(net.minecraft.world.entity.Entity e, BlockPos to) {
        double dx = to.getX() + 0.5 - e.getX(), dz = to.getZ() + 0.5 - e.getZ(), dy = to.getY() + 0.5 - e.getEyeY();
        return (float) (-Mth.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * Mth.RAD_TO_DEG);
    }

    static void pure() {
        check("coverage (0.26.7): eight directions, the game's yaw: 0 south, 2 west, 4 north, 6 east; 22 is still south, 23 south-west",
                Coverage.sector(0) == 0 && Coverage.sector(90) == 2 && Coverage.sector(180) == 4 && Coverage.sector(-90) == 6 && Coverage.sector(359) == 0
                        && Coverage.sector(22) == 0 && Coverage.sector(23) == 1 && Coverage.yawOf(6) == 270f,
                Coverage.sector(22) + " " + Coverage.sector(23) + " " + Coverage.sector(-90));
        double one = Coverage.ripeChance(1, 1), three = Coverage.ripeChance(3, 1);
        check("coverage (0.26.7): the chance a crop m stages short has ripened after x stages' time: P(N >= m), N ~ Poisson(x)",
                Coverage.ripeChance(0, 0) == 1 && Math.abs(one - (1 - Math.exp(-1))) < 1e-12 && Math.abs(three - (1 - Math.exp(-1) * 2.5)) < 1e-12
                        && Coverage.ripeChance(7, 0) == 0 && Coverage.ripeChance(7, 2000) > 0.999999 && Coverage.ripeChance(2, 1) > three,
                one + " " + three);
    }

    static int wheat() {
        var inv = RoutineSelfTest.aya.getMaidInv();
        int n = 0;
        for (int i = 0; i < inv.getSlots(); i++) if (inv.getStackInSlot(i).is(Items.WHEAT)) n += inv.getStackInSlot(i).getCount();
        return n;
    }

    static void steps(ErrandSelfTest.Script u) {
        u.then("coverage (0.26.7): the eight directions, and the chance a crop has ripened", 5, CoverageSelfTest::pure, () -> true, () -> {});

        u.then("coverage (0.26.7): which ways she has looked; the fewest glances that cover the ways not seen; her aimed glances", 5, () -> {}, () -> true, () -> {
            var a = RoutineSelfTest.aya;
            long now = level.getGameTime();
            Coverage.reset(a);
            Coverage.saw(a, 0, now);
            boolean marked = Coverage.age(a, 7, now) == 0 && Coverage.age(a, 0, now) == 0 && Coverage.age(a, 1, now) == 0 && Coverage.age(a, 2, now) > 1_000_000;
            int n = Coverage.fillIn(a, now, 60), again = Coverage.fillIn(a, now, 60);
            long oldest = 0;
            for (int s = 0; s < Coverage.SECTORS; s++) oldest = Math.max(oldest, Coverage.age(a, s, now));
            check("coverage (0.26.7): ... a glance takes in its direction and the two beside it; five unseen ways take two glances, then none is due",
                    marked && n == 2 && again == 0 && oldest == 0, marked + " " + n + " " + again + " " + oldest);
            Coverage.reset(a);
            a.setYHeadRot(0);
            Float a1 = Coverage.aim(a, now), a2 = Coverage.aim(a, now), a3 = Coverage.aim(a, now);
            check("coverage (0.26.7): ... one passive glance in aimEvery (3) is aimed, and not where her head points (all ways due)",
                    a1 == null && a2 == null && a3 != null && Coverage.sector(a3) != 0, a1 + " " + a2 + " " + a3);
            for (float y : new float[]{0, 135, 270}) Coverage.saw(a, y, now);
            Float b1 = Coverage.aim(a, now), b2 = Coverage.aim(a, now), b3 = Coverage.aim(a, now);
            check("coverage (0.26.7): ... and none is aimed while every way has been seen lately", b1 == null && b2 == null && b3 == null, b1 + " " + b2 + " " + b3);
            Coverage.reset(a);
        });

        // a double chest is one container to her, by either half (Planner's find, 2026-12-05)
        u.then("chests (0.26.7): a double chest, by either half", 5, () -> {}, () -> true, () -> {
            var a = RoutineSelfTest.aya;
            BlockPos w = RoutineSelfTest.spot(20, 12), e = w.east();
            for (BlockPos p : List.of(w, e, w.above(), e.above(), w.south(), e.south())) level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
            level.setBlock(w, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.NORTH).setValue(ChestBlock.TYPE, ChestType.LEFT), 3);
            level.setBlock(e, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.NORTH).setValue(ChestBlock.TYPE, ChestType.RIGHT), 3);
            ((net.minecraft.world.level.block.entity.ChestBlockEntity) level.getBlockEntity(w)).setItem(0, new ItemStack(Items.STICK, 3));
            ((net.minecraft.world.level.block.entity.ChestBlockEntity) level.getBlockEntity(e)).setItem(0, new ItemStack(Items.APPLE, 2));
            check("chests (0.26.7): ... (the test's chest is double: each half names the other)", e.equals(ContainerMemory.partner(level, w)) && w.equals(ContainerMemory.partner(level, e)),
                    ContainerMemory.partner(level, w));
            Places places = Places.get(server);
            places.mark(owner, new Places.Place("rt dbl", "minecraft:overworld", w, "", "test", 1));
            places.mark(owner, new Places.Place("rt dbl east", "minecraft:overworld", e.east(8), "", "test", 1));
            // her eyes on it first: two chest blocks, one container she hasn't looked into
            a.moveTo(w.getX() + 1.0, w.getY(), w.getZ() + 3.5, 180, 0);
            BlockSight.glance(a, 180, pitchTo(a, w), true, true, null);
            String unseen = WorldTools.contents(a, "rt dbl");
            ContainerMemory.record(a, "minecraft:overworld", w, Containers.handler(level, w));
            ContainerMemory.Seen s = ContainerMemory.all(a).stream().filter(x -> x.pos().equals(w)).findFirst().orElse(null);
            Places.Place east = places.find(owner, "rt dbl east");
            boolean atEast = east != null && ContainerMemory.at(a, east).stream().anyMatch(x -> x.pos().equals(w));
            check("chests (0.26.7): ... seen, not looked into: one container, not two", unseen.contains("You've also seen a container there you haven't looked into"), unseen);
            check("chests (0.26.7): ... looked into by its west half: remembered with its other half, both halves' items",
                    s != null && e.equals(s.other()) && s.slots() == 54 && ContainerMemory.held(a, "minecraft:overworld", e, "minecraft:apple")
                            && ContainerMemory.held(a, "minecraft:overworld", w, "minecraft:apple"), s);
            check("chests (0.26.7): ... a place whose reach takes only the east half has it", atEast, east);
            ContainerMemory.record(a, "minecraft:overworld", e, Containers.handler(level, e));
            long pair = ContainerMemory.all(a).stream().filter(x -> x.is("minecraft:overworld", w) || x.is("minecraft:overworld", e)).count();
            check("chests (0.26.7): ... looked into again by the other half: still one container in her memory", pair == 1, ContainerMemory.all(a));
            String seen = WorldTools.contents(a, "rt dbl");
            check("chests (0.26.7): ... and its contents tell of one container, with nothing left unopened", seen.contains("the 1 container at rt dbl") && !seen.contains("haven't looked into"), seen);
            places.remove(owner, "rt dbl");
            places.remove(owner, "rt dbl east");
            for (BlockPos p : List.of(w, e)) {
                if (level.getBlockEntity(p) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity be) be.clearContent(); // nothing dropped
                level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
            }
            a.moveTo(RoutineSelfTest.at.getX() + 0.5, RoutineSelfTest.at.getY(), RoutineSelfTest.at.getZ() + 0.5, 0, 0);
        });

        u.then("nudge (0.26.7): she knows a crop has ripened; TLM's farm search is brought forward", 2400, () -> {
            var a = RoutineSelfTest.aya;
            RoutineSelfTest.begin();
            RoutinePhase3SelfTest.since = level.getGameTime();
            BlockPos at = RoutineSelfTest.at;
            a.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
            for (BlockPos c : RoutineSelfTest.patch) {
                level.setBlock(c.below(), Blocks.FARMLAND.defaultBlockState(), 3);
                level.setBlock(c, ((CropBlock) Blocks.WHEAT).getStateForAge(0), 3);
            }
            BlockSight.glance(a, yawTo(at, RoutineSelfTest.cropIn), pitchTo(a, RoutineSelfTest.cropIn), true, true, null); // all nine unripe, to her
            workFrom = ripenedAt = doneAt = 0;
            term = null;
            ripe = RoutineSelfTest.patch.get(0);
            wheatBefore = wheat();
            nudgesBefore = FarmNudge.nudges;
            run("rt nudge", """
                    {"steps": [{"do": "work_as", "task": "Farm", "hours": 1, "until": {">=": [{"in_bag": "Wheat"}, %d]}}]}""".formatted(wheatBefore + 1));
        }, () -> {
            var a = RoutineSelfTest.aya;
            long now = level.getGameTime();
            if (workFrom == 0 && WorkAs.working(a)) workFrom = now;
            if (workFrom > 0 && ripenedAt == 0 && now - workFrom >= 60) {
                BlockPos at = RoutineSelfTest.at;
                a.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, a.getYRot(), 0);
                Coverage.reset(a); // every way unseen: the task term is the crops' alone, all but certain to have grown
                term = Coverage.taskTerm(a, now);
                towardPatch = Coverage.sector(yawTo(at, RoutineSelfTest.cropIn));
                level.setBlock(ripe, ((CropBlock) Blocks.WHEAT).getStateForAge(7), 3);
                BlockSight.glance(a, yawTo(at, ripe), pitchTo(a, ripe), true, true, null);
                ripenedAt = now;
            }
            if (doneAt == 0 && Errands.get(a) == null && ripenedAt > 0) doneAt = now;
            return Errands.get(a) == null;
        }, () -> {
            double max = term == null ? 0 : Arrays.stream(term).max().orElse(0);
            check("coverage (0.26.7): during a Work as, what matters to its work: her unripe crops there, by the way they lie (all nine toward the patch)",
                    term != null && term[towardPatch] >= 1 && term[towardPatch] >= max - 1e-9 && term[Math.floorMod(towardPatch + 4, 8)] == 0,
                    Arrays.toString(term) + " toward " + towardPatch);
            JsonObject w = step(outcomeLines(), "work_as");
            check("nudge (0.26.7): ... her Work as ended by its until (she cut the ripe one)", w != null && str(w, "ended").equals("until") && wheat() > wheatBefore
                    && (!level.getBlockState(ripe).is(Blocks.WHEAT) || ((CropBlock) Blocks.WHEAT).getAge(level.getBlockState(ripe)) < 7), w);
            check("nudge (0.26.7): ... with TLM's farm search brought forward (nudged, and the ticks of its wait cut short) " + (doneAt - ripenedAt) + " ticks after it ripened",
                    w != null && w.has("nudged") && w.get("nudged").getAsInt() >= 1 && w.get("nudge_saved").getAsLong() > 0 && FarmNudge.nudges > nudgesBefore
                            && doneAt - ripenedAt < 400, w);
            JsonObject crops = w == null ? null : w.getAsJsonObject("crops");
            JsonArray b = crops == null ? null : crops.getAsJsonArray("bounds");
            BlockPos c = RoutineSelfTest.cropIn;
            check("crops (0.26.7): ... its crops have their bounds (Planner's want): a box round the patch's nine",
                    b != null && b.size() == 6 && b.get(0).getAsInt() <= c.getX() - 1 && b.get(3).getAsInt() >= c.getX() + 1
                            && b.get(2).getAsInt() <= c.getZ() - 1 && b.get(5).getAsInt() >= c.getZ() + 1 && b.get(1).getAsInt() <= b.get(4).getAsInt(), crops);
        });

        u.then("begin (0.26.7): where she believes her master is, on the begin line", 600, () -> {
            var a = RoutineSelfTest.aya;
            RoutineSelfTest.begin();
            RoutinePhase3SelfTest.since = level.getGameTime();
            BlockPos at = RoutineSelfTest.at;
            local.maidbrain.senses.Tracks.heard(a, SelfTest.p, new net.minecraft.world.phys.Vec3(at.getX() + 3.5, at.getY(), at.getZ() + 0.5), true,
                    "MaidBrainTester", "over here", false, true, level.getGameTime());
            run("rt begin master", """
                    {"steps": [{"do": "note", "text": "rt begin master"}]}""");
        }, () -> Errands.get(RoutineSelfTest.aya) == null && !RoutineSelfTest.since("errand_done").isEmpty(), () -> {
            JsonObject b = BeginSelfTest.first(outcomeLines(), "begin");
            JsonObject m = b == null ? null : b.getAsJsonObject("master");
            BlockPos at = RoutineSelfTest.at;
            check("begin (0.26.7): ... from her own senses: where (here, where she heard him), how long ago, by ear", m != null && m.has("at")
                    && m.getAsJsonArray("at").get(0).getAsInt() == at.getX() + 3 && m.get("age").getAsLong() >= 0 && str(m, "by").equals("ear"), b);
        });
    }
}
