package local.maidbrainselftest;

import static local.maidbrainselftest.ErrandSelfTest.aiMaid;
import static local.maidbrainselftest.ErrandSelfTest.level;
import static local.maidbrainselftest.ErrandSelfTest.owner;
import static local.maidbrainselftest.ErrandSelfTest.server;
import static local.maidbrainselftest.SelfTest.check;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import local.maidbrain.world.Errands;
import local.maidbrain.world.Places;
import local.maidbrain.world.WorldTools;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Rivers (roadmap step 11 part 2, 2026-11-22), script G after the doors: a river {@link #WIDTH} blocks wide and two
 * deep, flush with its banks like a vanilla river, running south (+z). Murasa starts west of it and is sent to a place
 * east of it. Create: Atmospherics' current is copied in, because Atmospherics needs Sable and the Aeronautics bundle:
 * its {@code RiverCurrents.push} (create_atmospherics 2.0.0) pushes anything in river water downstream every tick by
 * {@code dv = 0.2 * target + 0.06 * (target - along)}, at most 0.05 a tick, {@code target = speed / 20} (speed in
 * blocks a second), even while TLM has her swimming (TLM turns off only vanilla's fluid push then). Runs: still water,
 * 1.0 and 2.5 blocks a second, and a long route (90 blocks, beyond the 64-block path range) over a 1.0 river. It
 * measures and doesn't judge yet: whether she gets across, how long, how long in the water, how often she climbs out on
 * the near bank, how far downstream she drifts.
 */
final class RiverSelfTest {
    static final int WIDTH = 9;
    static final int LIMIT = 2400; // ticks per crossing before it counts as not across
    static EntityMaid murasa;
    static BlockPos start;
    static int west, east, z0, z1, gy, mid;
    static double speed;
    static Run run;

    /** One crossing's numbers. */
    static final class Run {
        final String name;
        int ticks, inWater, nearExits, farExits;
        double maxDrift, startZ;
        boolean wasInWater, arrived, crossed;

        Run(String name) {
            this.name = name;
        }

        void tick() {
            ticks++;
            boolean water = murasa.isInWater();
            if (water) inWater++;
            if (wasInWater && !water) {
                if (murasa.getX() < west) nearExits++;
                else if (murasa.getX() >= east + 1) farExits++;
            }
            if (murasa.getX() >= east + 2 && !water) crossed = true;
            wasInWater = water;
            maxDrift = Math.max(maxDrift, murasa.getZ() - startZ);
        }

        String line() {
            return "%s: %s%s in %d ticks (%.1f s), %.1f s in the water, %d climbs out on the near bank, %d on the far bank, %.1f blocks downstream at most, ended at %s"
                    .formatted(name, arrived ? "arrived" : "did NOT arrive", crossed ? " (crossed)" : " (never crossed)", ticks, ticks / 20.0, inWater / 20.0,
                            nearExits, farExits, maxDrift, murasa.blockPosition().toShortString());
        }
    }

    private RiverSelfTest() {}

    static void forceChunks(int bx, int bz) {
        for (int cx = (bx - 40) >> 4; cx <= (bx + 80) >> 4; cx++) {
            for (int cz = (bz + 30) >> 4; cz <= (bz + 130) >> 4; cz++) level.setChunkForced(cx, cz, true);
        }
    }

    static boolean inRiver(double x, double z) {
        return x >= west && x < east + 1 && z >= z0 && z < z1;
    }

    /** Every server tick: Atmospherics' push, for a living entity, the river flowing due south. */
    static void current() {
        if (murasa == null || speed <= 0 || !murasa.isAlive() || murasa.isPassenger() || !murasa.isInWater() || !inRiver(murasa.getX(), murasa.getZ())) return;
        double target = speed / 20.0;
        Vec3 v = murasa.getDeltaMovement();
        double dv = Math.max(-0.05, Math.min(0.05, 0.2 * target + 0.06 * (target - v.z)));
        murasa.setDeltaMovement(v.x, v.y, v.z + dv);
    }

    static void crossing(ErrandSelfTest.Script s, String name, String place, BlockPos to, double blocksPerSecond) {
        s.then("river: " + name, LIMIT + 100, () -> {
            speed = blocksPerSecond;
            Errands.cancel(murasa, true);
            murasa.getNavigation().stop();
            murasa.moveTo(start.getX() + 0.5, start.getY(), start.getZ() + 0.5, 0, 0);
            murasa.setDeltaMovement(Vec3.ZERO);
            murasa.setHealth(murasa.getMaxHealth());
            murasa.setAirSupply(murasa.getMaxAirSupply());
            run = new Run(name);
            run.startZ = murasa.getZ();
            String r = WorldTools.goTo(murasa, place, "", 1);
            check("river: " + name + ": the errand starts", r.startsWith("You're on your way"), r);
        }, () -> {
            run.tick();
            if (run.ticks % 100 == 0) SelfTest.LOG.info("[SELFTEST] (river {} t={}: at {} {} {})", name, run.ticks, murasa.blockPosition().toShortString(),
                    murasa.isInWater() ? "in water" : "on land", Errands.describe(murasa));
            run.arrived = Math.abs(murasa.getX() - (to.getX() + 0.5)) < 3 && Math.abs(murasa.getZ() - (to.getZ() + 0.5)) < 3;
            return run.arrived || Errands.get(murasa) == null || run.ticks >= LIMIT;
        }, () -> {
            SelfTest.LOG.info("[SELFTEST] RIVER {}", run.line());
            check("river: " + name + " (measured, see the RIVER line)", true, run.line());
            speed = 0;
        });
    }

    /** Script G. */
    static ErrandSelfTest.Script scriptG(int bx, int bz) {
        ErrandSelfTest.Script s = new ErrandSelfTest.Script();
        mid = bz + 70;
        s.then("river: the river", 20, () -> build(bx, bz), () -> true, () -> {});
        s.then("river: (a moment for her to settle)", 60, () -> {}, () -> murasa.onGround(), () -> {});
        BlockPos far = new BlockPos(bx + 24, 0, mid), farther = new BlockPos(bx + 66, 0, mid);
        crossing(s, "still water", "river far", far, 0);
        crossing(s, "current 1.0 blocks a second", "river far", far, 1.0);
        crossing(s, "current 2.5 blocks a second", "river far", far, 2.5);
        crossing(s, "long route (90 blocks), current 1.0", "river farther", farther, 1.0);
        s.then("river: done", 20, () -> {}, () -> true, () -> {
            Errands.cancel(murasa, true);
            WorldTools.forget(murasa, "river far");
            WorldTools.forget(murasa, "river farther");
            murasa.discard();
        });
        return s;
    }

    static void build(int bx, int bz) {
        gy = ErrandSelfTest.y(bx - 30, mid); // feet on the flat world's grass; the grass itself is at gy - 1
        west = bx - WIDTH / 2;
        east = west + WIDTH - 1;
        z0 = bz + 35;
        z1 = bz + 125;
        int flags = Block.UPDATE_CLIENTS;
        for (int x = west; x <= east; x++) {
            for (int z = z0; z < z1; z++) {
                level.setBlock(new BlockPos(x, gy - 1, z), Blocks.WATER.defaultBlockState(), flags);
                level.setBlock(new BlockPos(x, gy - 2, z), Blocks.WATER.defaultBlockState(), flags);
                level.setBlock(new BlockPos(x, gy - 3, z), Blocks.GRAVEL.defaultBlockState(), flags);
            }
        }
        start = new BlockPos(bx - 24, gy, mid);
        Places.get(server).mark(owner, new Places.Place("river far", "minecraft:overworld", new BlockPos(bx + 24, gy, mid), "", "test", 1));
        Places.get(server).mark(owner, new Places.Place("river farther", "minecraft:overworld", new BlockPos(bx + 66, gy, mid), "", "test", 1));
        murasa = aiMaid(start, "Murasa");
        check("river: built (two deep, flush with its banks)", level.getBlockState(new BlockPos(bx, gy - 1, mid)).is(Blocks.WATER)
                && level.getBlockState(new BlockPos(west - 1, gy - 1, mid)).isSolid() && level.getBlockState(new BlockPos(west - 1, gy, mid)).isAir(), "-");
    }
}
