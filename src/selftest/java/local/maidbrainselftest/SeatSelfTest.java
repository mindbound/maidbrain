package local.maidbrainselftest;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import local.maidbrain.world.Seats;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

import static local.maidbrainselftest.SelfTest.check;

/**
 * 0.17.5: Create's seats take a maid only when it's chosen. Create's classes stay in {@link Body}, so this class loads
 * without Create.
 */
final class SeatSelfTest {
    private SeatSelfTest() {}

    static void run(MinecraftServer server) {
        String why = local.maidbrain.create.SeatSupport.check(local.maidbrain.create.CrankSupport.createJar());
        if (net.neoforged.fml.ModList.get().getModFileById("create") == null) {
            SelfTest.LOG.info("[SELFTEST] (seats: Create isn't here, skipped)");
            return;
        }
        check("seats (0.17.5): Create's SeatBlock.canBePickedUp is as known, so the seat mixin applies", why == null, why);
        if (why == null) Body.run(server);
    }

    static final class Body {
        static void run(MinecraftServer server) {
            ServerLevel ow = server.overworld();
            BlockPos sp = ow.getSharedSpawnPos();
            int sx = sp.getX() - 40, sz = sp.getZ() + 40;
            ow.setChunkForced(sx >> 4, sz >> 4, true);
            final BlockPos seat = new BlockPos(sx, ow.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, sx, sz), sz);
            var block = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("create:red_seat"));
            ow.setBlock(seat, block.defaultBlockState(), 3);
            // her own pathfinder: a seat is a block that says keep off (as the game's pathfinder reads it); she goes round it
            var judge = new local.maidbrain.path.Judge(new local.maidbrain.path.LiveTerrain(ow, null), local.maidbrain.path.Traits.defaults());
            BlockPos rail = seat.south(3);
            ow.setBlock(rail, net.minecraft.world.level.block.Blocks.RAIL.defaultBlockState(), 3);
            check("seats: her pathfinder reads a Create seat as keep off, a real rail not", judge.keepOff(seat.getX(), seat.getY(), seat.getZ())
                    && !judge.keepOff(rail.getX(), rail.getY(), rail.getZ()), "");
            var plan = new local.maidbrain.path.Planner(judge).search(new local.maidbrain.path.Planner.Request(seat.west(3), java.util.List.of(seat.east(3)), 0,
                    local.maidbrain.path.Speeds.errand(), 20_000, 1.0, 2_000_000_000L));
            check("seats: ... and goes round it rather than over it", plan.reached() && plan.steps().stream().noneMatch(st -> st.pos().equals(seat)),
                    plan.steps().stream().map(st -> st.pos().toShortString()).toList());
            ow.setBlock(rail, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
            EntityMaid maid = SelfTest.maid(ow, seat.above(), "Sei", SelfTest.p.getUUID());
            maid.moveTo(seat.getX() + 0.5, seat.getY() + 0.5, seat.getZ() + 0.5);
            try {
                check("seats: one she walks onto doesn't take her", !com.simibubi.create.content.contraptions.actors.seat.SeatBlock.canBePickedUp(maid), "");
                maid.setDeltaMovement(0, -0.2, 0);
                block.updateEntityAfterFallOn(ow, maid);
                check("seats: ... stepping onto it, she isn't seated", !maid.isPassenger() && !maid.isInSittingPose(), maid.getVehicle());

                maid.setLeashedTo(SelfTest.p, false);
                check("seats: her master's lead: Create may seat her", com.simibubi.create.content.contraptions.actors.seat.SeatBlock.canBePickedUp(maid), "");
                com.simibubi.create.content.contraptions.actors.seat.SeatBlock.sitDown(ow, seat, maid);
                maid.dropLeash(false, false);
                check("seats: ... seated, marked as her master's doing, and she stays", maid.isPassenger() && Seats.how(maid).equals(Seats.MASTER)
                        && !Seats.keep(maid) && maid.isPassenger(), Seats.how(maid) + " " + maid.getVehicle());
                maid.stopRiding();
                check("seats: ... off it: the mark goes, and the seat's sitting pose with it", !maid.isPassenger() && Seats.how(maid).isEmpty()
                        && !maid.isInSittingPose(), Seats.how(maid));

                Seats.choosing(maid, () -> com.simibubi.create.content.contraptions.actors.seat.SeatBlock.sitDown(ow, seat, maid));
                check("seats: one she takes herself: marked as hers, and she stays", maid.isPassenger() && Seats.how(maid).equals(Seats.OWN)
                        && !Seats.keep(maid), Seats.how(maid));
                maid.stopRiding();

                // seated with no mark (before 0.17.5, as in play), or by anything that isn't a choice: she gets up
                Seats.choosing(maid, () -> com.simibubi.create.content.contraptions.actors.seat.SeatBlock.sitDown(ow, seat, maid));
                maid.getPersistentData().remove(Seats.KEY);
                boolean up = Seats.keep(maid);
                check("seats: one she didn't choose (no mark: from before 0.17.5): she gets up, standing (not sitting) after",
                        up && !maid.isPassenger() && !maid.isInSittingPose() && Seats.how(maid).isEmpty(), maid.getVehicle());
            } finally {
                maid.discard();
                ow.setBlock(seat, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
                ow.setChunkForced(seat.getX() >> 4, seat.getZ() >> 4, false);
            }
        }
    }
}
