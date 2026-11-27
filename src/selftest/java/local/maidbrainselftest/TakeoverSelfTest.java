package local.maidbrainselftest;

import static local.maidbrainselftest.ErrandSelfTest.level;
import static local.maidbrainselftest.ErrandSelfTest.owner;
import static local.maidbrainselftest.ErrandSelfTest.server;
import static local.maidbrainselftest.PlanSelfTest.ax0;
import static local.maidbrainselftest.PlanSelfTest.fx0;
import static local.maidbrainselftest.PlanSelfTest.fz0;
import static local.maidbrainselftest.PlanSelfTest.gy;
import static local.maidbrainselftest.PlanSelfTest.lane;
import static local.maidbrainselftest.SelfTest.check;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import local.maidbrain.MaidBrainConfig;
import local.maidbrain.path.BrainPath;
import local.maidbrain.path.MaidBrainNavigation;
import local.maidbrain.world.Errands;
import local.maidbrain.world.Places;
import local.maidbrain.world.WorldTools;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.pathfinder.Path;

/**
 * Her own pathfinder, part 5 (2026-11-22): the takeover. Every maid gets Maid Brain's navigation; an errand plans with
 * it; with the {@code ownWalks} setting off her errand goes back to TLM's pathfinder; a wall built on her way makes her
 * plan again; a walk past the instant search's steps is finished by the worker thread's search; and one of TLM's own
 * tasks (picking up an item) works under it, also across a ditch of water. Uses {@link PlanSelfTest}'s lanes and field.
 */
final class TakeoverSelfTest {
    static EntityMaid hina, kogasa;
    static ItemEntity apple;
    static long replansBefore, workerBefore;
    static boolean sawOurs, sawTlm;
    static int ticks;
    static BlockPos targetAfterCheck;
    static Path checkPath;

    private TakeoverSelfTest() {}

    static long counter(String name) {
        try {
            var f = Class.forName("local.maidbrain.path.PathTrace").getDeclaredField(name);
            f.setAccessible(true);
            return ((java.util.concurrent.atomic.AtomicLong) f.get(null)).get();
        } catch (Throwable e) {
            return -1;
        }
    }

    static void mark(String name, BlockPos at) {
        Places.get(server).mark(owner, new Places.Place(name, "minecraft:overworld", at, "", "test", 1));
    }

    static boolean near(EntityMaid m, BlockPos p, double d) {
        double dx = m.getX() - (p.getX() + 0.5), dz = m.getZ() - (p.getZ() + 0.5);
        return Math.sqrt(dx * dx + dz * dz) < d && Math.abs(m.getY() - p.getY()) < 1.5;
    }

    static void watch(EntityMaid m) {
        Path p = m.getNavigation().getPath();
        if (p instanceof BrainPath) sawOurs = true;
        else if (p != null) sawTlm = true;
        if (++ticks % 40 == 0) SelfTest.LOG.info("[SELFTEST] (takeover t={}: {} at {} {} {}, path {}, {})", ticks, m.getName().getString(), String.format("%.1f", m.getX()),
                String.format("%.1f", m.getY()), String.format("%.1f", m.getZ()), p == null ? "none" : (p instanceof BrainPath ? "Maid Brain's" : "TLM's") + " " + p.getNextNodeIndex() + "/" + p.getNodeCount(),
                Errands.describe(m));
    }

    static void errand(EntityMaid m, BlockPos from, String place) {
        Errands.cancel(m, true);
        m.getNavigation().stop();
        m.moveTo(from.getX() + 0.5, from.getY(), from.getZ() + 0.5, 0, 0);
        sawOurs = sawTlm = false;
        ticks = 0;
        String r = WorldTools.goTo(m, place, "", 1);
        check("takeover: the errand to " + place + " starts", r.startsWith("You're on your way"), r);
    }

    static ErrandSelfTest.Script scriptT() {
        ErrandSelfTest.Script s = new ErrandSelfTest.Script();
        s.then("takeover: every maid has Maid Brain's navigation", 40, () -> {
            hina = ErrandSelfTest.aiMaid(new BlockPos(ax0, gy, lane(0)), "Hina");
        }, () -> hina.onGround(), () -> {
            check("takeover: a new maid has Maid Brain's navigation", hina.getNavigation() instanceof MaidBrainNavigation, hina.getNavigation().getClass().getName());
            EntityMaid flandre = ErrandSelfTest.flandre;
            if (flandre != null) check("takeover: so does a maid in home mode", flandre.getNavigation() instanceof MaidBrainNavigation, flandre.getNavigation().getClass().getName());
            mark("takeover lane end", new BlockPos(ax0 + 30, gy, lane(0)));
            mark("takeover field end", new BlockPos(fx0 + 150, gy, fz0 + 10));
        });
        s.then("takeover: an errand plans with her own pathfinder", 400, () -> errand(hina, new BlockPos(ax0, gy, lane(0)), "takeover lane end"), () -> {
            watch(hina);
            return near(hina, new BlockPos(ax0 + 30, gy, lane(0)), 2.6) || Errands.get(hina) == null; // an errand arrives within 2.5
        }, () -> {
            check("takeover: ... she arrives, on Maid Brain's path", near(hina, new BlockPos(ax0 + 30, gy, lane(0)), 2.6) && sawOurs && !sawTlm,
                    "ours " + sawOurs + ", TLM's " + sawTlm + ", at " + hina.blockPosition().toShortString());
            String want = "planned her way to a spot at " + (ax0 + 30) + " " + gy + " " + lane(0) + " (her errand): a whole path";
            var lines = local.maidbrain.mind.MindTrace.since(hina.getUUID(), 0).stream().map(local.maidbrain.net.Payloads.MindEvent::text).filter(t -> t.startsWith("planned her way")).toList();
            check("takeover (0.17.6): her trace names the search's target and that her errand asked", lines.stream().anyMatch(t -> t.startsWith(want)), lines);
        });
        s.then("takeover (0.17.6): a reachability check while she walks leaves her walk alone", 400, () -> {
            targetAfterCheck = null;
            checkPath = null;
            errand(hina, new BlockPos(ax0, gy, lane(0)), "takeover lane end");
        }, () -> {
            watch(hina);
            if (ticks == 10) {
                checkPath = hina.getNavigation().createPath(new BlockPos(ax0 + 6, gy, lane(0) + 3), 0); // as a task's canReach check does: no moveTo
                targetAfterCheck = hina.getNavigation().getTargetPos();
            }
            return ticks > 10 && (near(hina, new BlockPos(ax0 + 30, gy, lane(0)), 2.6) || Errands.get(hina) == null);
        }, () -> {
            check("takeover (0.17.6): ... the check got its path, her target stayed the lane's end, and she arrived there", checkPath instanceof BrainPath
                    && new BlockPos(ax0 + 30, gy, lane(0)).equals(targetAfterCheck) && near(hina, new BlockPos(ax0 + 30, gy, lane(0)), 2.6),
                    "check " + checkPath + ", target after it " + targetAfterCheck + ", at " + hina.blockPosition().toShortString());
            var lines = local.maidbrain.mind.MindTrace.since(hina.getUUID(), 0).stream().map(local.maidbrain.net.Payloads.MindEvent::text).toList();
            check("takeover (0.17.6): ... and her trace calls it only a check", lines.stream().anyMatch(t -> t.startsWith("planned her way to a spot at " + (ax0 + 6) + " " + gy + " " + (lane(0) + 3) + " (only a check)")), lines);
        });
        s.then("takeover: with ownWalks off, TLM's pathfinder", 400, () -> {
            MaidBrainConfig.PATH_OWN.set(false);
            errand(hina, new BlockPos(ax0, gy, lane(0)), "takeover lane end");
        }, () -> {
            watch(hina);
            return near(hina, new BlockPos(ax0 + 30, gy, lane(0)), 2.6) || Errands.get(hina) == null; // an errand arrives within 2.5
        }, () -> {
            MaidBrainConfig.PATH_OWN.set(true);
            check("takeover: ... she arrives, on TLM's path", near(hina, new BlockPos(ax0 + 30, gy, lane(0)), 2.6) && sawTlm && !sawOurs,
                    "ours " + sawOurs + ", TLM's " + sawTlm);
        });
        s.then("takeover: a wall built on her way: she plans again", 600, () -> {
            replansBefore = counter("REPLANS");
            errand(hina, new BlockPos(ax0, gy, lane(0)), "takeover lane end");
        }, () -> {
            watch(hina);
            if (ticks == 15) {
                // across the lane, 3 high, with a gap at the far side
                for (int z = lane(0) - 5; z <= lane(0) + 5; z++) {
                    if (z == lane(0) + 4) continue;
                    for (int y = gy; y <= gy + 2; y++) level.setBlock(new BlockPos(ax0 + 18, y, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
                }
            }
            return near(hina, new BlockPos(ax0 + 30, gy, lane(0)), 2.6) || Errands.get(hina) == null; // an errand arrives within 2.5
        }, () -> {
            check("takeover: ... she arrives through the gap, having planned again", near(hina, new BlockPos(ax0 + 30, gy, lane(0)), 2.6) && counter("REPLANS") > replansBefore,
                    "replans " + (counter("REPLANS") - replansBefore) + ", at " + hina.blockPosition().toShortString());
            for (int z = lane(0) - 5; z <= lane(0) + 5; z++) {
                for (int y = gy; y <= gy + 2; y++) level.setBlock(new BlockPos(ax0 + 18, y, z), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
        });
        s.then("takeover: 150 blocks through the pillars: the worker's path", 1200, () -> {
            workerBefore = counter("WORKER");
            MaidBrainConfig.PATH_INSTANT.set(500); // so the instant search runs out and the worker finishes the plan
            errand(hina, new BlockPos(fx0, gy, fz0 + 10), "takeover field end");
        }, () -> {
            watch(hina);
            return near(hina, new BlockPos(fx0 + 150, gy, fz0 + 10), 2.6) || Errands.get(hina) == null;
        }, () -> {
            MaidBrainConfig.PATH_INSTANT.set(2000);
            check("takeover: ... she arrives, the worker thread having planned the whole way", near(hina, new BlockPos(fx0 + 150, gy, fz0 + 10), 2.6) && counter("WORKER") > workerBefore,
                    "worker searches " + (counter("WORKER") - workerBefore) + ", in " + ticks + " ticks, at " + hina.blockPosition().toShortString());
        });
        // one of TLM's own tasks: picking up an item in her home area
        for (int k = 0; k < 2; k++) {
            final boolean ditch = k == 1;
            s.then("takeover: TLM's task picks up an item" + (ditch ? " across a ditch of water" : ""), 600, () -> {
                int z = lane(9);
                if (kogasa == null) {
                    kogasa = ErrandSelfTest.aiMaid(new BlockPos(ax0 + 4, gy, z), "Kogasa");
                    kogasa.getSchedulePos().load(SelfTest.schedulePos(new BlockPos(ax0 + 8, gy, z), "minecraft:overworld", true), kogasa);
                    kogasa.setHomeModeEnable(true);
                    kogasa.getSchedulePos().restrictTo(kogasa);
                }
                kogasa.moveTo(ax0 + 4.5, gy, z + 0.5, 0, 0);
                if (ditch) for (int dz = -5; dz <= 5; dz++) level.setBlock(new BlockPos(ax0 + 8, gy - 1, z + dz), Blocks.WATER.defaultBlockState(), Block.UPDATE_CLIENTS);
                apple = new ItemEntity(level, ax0 + 11.5, gy + 0.2, z + 0.5, new ItemStack(Items.APPLE));
                apple.setPickUpDelay(0);
                level.addFreshEntity(apple);
                sawOurs = sawTlm = false;
                ticks = 0;
            }, () -> {
                watch(kogasa);
                return apple.isRemoved();
            }, () -> {
                check("takeover: TLM's task picks up an item" + (ditch ? " across a ditch of water" : "") + ", on Maid Brain's path", apple.isRemoved() && sawOurs,
                        "in " + ticks + " ticks; ours " + sawOurs + ", TLM's " + sawTlm);
            });
        }
        s.then("takeover: done", 20, () -> {}, () -> true, () -> {
            Errands.cancel(hina, true);
            hina.discard();
            if (kogasa != null) kogasa.discard();
            WorldTools.forget(hina, "takeover lane end");
            WorldTools.forget(hina, "takeover field end");
            SelfTest.LOG.info("[SELFTEST] (takeover: {})", local.maidbrain.path.PathTrace.stats());
        });
        return s;
    }
}
