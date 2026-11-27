package local.maidbrainselftest;

import static local.maidbrainselftest.ErrandSelfTest.aiMaid;
import static local.maidbrainselftest.ErrandSelfTest.level;
import static local.maidbrainselftest.ErrandSelfTest.owner;
import static local.maidbrainselftest.ErrandSelfTest.server;
import static local.maidbrainselftest.SelfTest.check;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import local.maidbrain.doors.Doors;
import local.maidbrain.world.Errands;
import local.maidbrain.world.Places;
import local.maidbrain.world.WorldTools;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.pathfinder.PathType;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * Doors (0.15.0), script F after the errand scripts: Nitori in a walled room whose one doorway gets a vanilla copper
 * door (in no wooden-door tag), then Create: Stats &amp; Power's powered door, then Create: Lights &amp; Controls'
 * keycard door; each time an errand takes her out through it. Needs both mods in {@code run-selftest/mods} for the last
 * two (skipped without them).
 */
final class DoorSelfTest {
    static EntityMaid nitori;
    static BlockPos room, doorway, out;
    static boolean everOpen;
    static Block placed;
    static int waited;

    private DoorSelfTest() {}

    /** The chunk the room is in (forced with the others). */
    static void forceChunk(int bx, int bz) {
        level.setChunkForced((bx >> 4) + 1, (bz >> 4) - 1, true);
    }

    static Block block(String id) {
        return BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse(id)).orElse(null);
    }

    /** A two-high door in the doorway, facing east (so it closes the way out). */
    static void placeDoor(Block b) {
        placed = b;
        BlockState s = b.defaultBlockState();
        if (s.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) s = s.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST);
        if (s.hasProperty(BlockStateProperties.OPEN)) s = s.setValue(BlockStateProperties.OPEN, false);
        // without shape updates: half of the old door, or the new lower half on its own, would otherwise break the rest
        int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
        level.setBlock(doorway.above(), Blocks.AIR.defaultBlockState(), flags);
        level.setBlock(doorway, Blocks.AIR.defaultBlockState(), flags);
        level.setBlock(doorway, s.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.LOWER), flags);
        level.setBlock(doorway.above(), s.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER), flags);
    }

    static boolean open() {
        return Doors.isOpen(level.getBlockState(doorway));
    }

    static boolean outside() {
        return nitori.getX() >= out.getX() - 2.5;
    }

    static void backInside() {
        Errands.cancel(nitori, true);
        Doors.reset(nitori);
        nitori.getNavigation().stop();
        nitori.moveTo(room.getX() + 2.5, room.getY(), room.getZ() + 3.5, 0, 0);
        everOpen = false;
    }

    static ErrandSelfTest.Script scriptF(int bx, int bz) {
        ErrandSelfTest.Script s = new ErrandSelfTest.Script();
        s.then("doors: the room, what's a door for her (no walking)", 20, () -> {
            int x0 = bx + 10, z0 = bz - 22;
            int gy = ErrandSelfTest.y(x0 + 3, z0 + 3);
            room = new BlockPos(x0, gy, z0);
            for (int i = 0; i <= 6; i++) {
                for (int h = 0; h < 3; h++) {
                    level.setBlock(new BlockPos(x0 + i, gy + h, z0), Blocks.STONE_BRICKS.defaultBlockState(), 3);
                    level.setBlock(new BlockPos(x0 + i, gy + h, z0 + 6), Blocks.STONE_BRICKS.defaultBlockState(), 3);
                    level.setBlock(new BlockPos(x0, gy + h, z0 + i), Blocks.STONE_BRICKS.defaultBlockState(), 3);
                    level.setBlock(new BlockPos(x0 + 6, gy + h, z0 + i), Blocks.STONE_BRICKS.defaultBlockState(), 3);
                }
            }
            doorway = new BlockPos(x0 + 6, gy, z0 + 3);
            out = new BlockPos(x0 + 12, gy, z0 + 3);
            Places.get(server).mark(owner, new Places.Place("door test out", "minecraft:overworld", out, "", "test", 1));
            nitori = aiMaid(new BlockPos(x0 + 2, gy, z0 + 3), "Nitori");

            check("doors: a copper door (opens by hand, in no wooden-door tag) is Maid Brain's", Doors.kind(Blocks.COPPER_DOOR.defaultBlockState()) == Doors.Kind.HAND,
                    Doors.kind(Blocks.COPPER_DOOR.defaultBlockState()));
            check("doors: wooden doors and fence gates stay TLM's; iron doors and trapdoors aren't hers",
                    Doors.kind(Blocks.OAK_DOOR.defaultBlockState()) == Doors.Kind.NONE && Doors.kind(Blocks.OAK_FENCE_GATE.defaultBlockState()) == Doors.Kind.NONE
                            && Doors.kind(Blocks.IRON_DOOR.defaultBlockState()) == Doors.Kind.NONE && Doors.kind(Blocks.OAK_TRAPDOOR.defaultBlockState()) == Doors.Kind.NONE, "-");
            check("doors: a block with an open state that isn't a door (a barrel) isn't one", Doors.kind(Blocks.BARREL.defaultBlockState()) == Doors.Kind.NONE,
                    Doors.kind(Blocks.BARREL.defaultBlockState()));
            Block powered = block("create_stats:oak_powered_door"), keycard = block("create_lac:keycard_door");
            if (powered != null) check("doors: Stats & Power's powered door", Doors.kind(powered.defaultBlockState()) == Doors.Kind.POWERED, Doors.kind(powered.defaultBlockState()));
            if (keycard != null) check("doors: Lights & Controls' keycard door", Doors.kind(keycard.defaultBlockState()) == Doors.Kind.KEYCARD, Doors.kind(keycard.defaultBlockState()));
            check("doors: the pathfinder hook is in place", local.maidbrain.doors.DoorSupport.whyNot() == null, local.maidbrain.doors.DoorSupport.whyNot());
        }, () -> true, () -> {});

        s.then("doors: copper door, TLM alone (Maid Brain's doors off): she never gets through", 320, () -> {
            placeDoor(Blocks.COPPER_DOOR);
            local.maidbrain.MaidBrainConfig.DOORS.set(false);
            everOpen = false;
            waited = 0;
            WorldTools.goTo(nitori, "door test out", "", 1);
        }, () -> {
            everOpen |= open();
            return outside() || ++waited >= 300;
        }, () -> {
            local.maidbrain.MaidBrainConfig.DOORS.set(true);
            check("doors: copper door, TLM alone: not opened, she's still inside (TLM's tag check; the upstream report)", !everOpen && !outside()
                    && nitori.getX() < doorway.getX() + 0.5, nitori.blockPosition().toShortString() + " open " + everOpen);
            backInside();
        });
        s.then("doors: copper door: she opens it, goes out through it, and closes it behind her", 900, () -> {
            placeDoor(Blocks.COPPER_DOOR);
            everOpen = false;
            String r = WorldTools.goTo(nitori, "door test out", "", 1);
            check("doors: copper door: the errand starts", r.startsWith("You're on your way"), r);
        }, () -> {
            everOpen |= open();
            return outside();
        }, () -> {
            check("doors: copper door: opened on her way", everOpen, "-");
            check("doors: copper door: closed behind her", !open(), level.getBlockState(doorway));
            backInside();
        });

        Block powered = block("create_stats:oak_powered_door");
        if (powered != null) {
            s.then("doors: powered door (no roster, no power): opened with her master's hand, closed behind her", 900, () -> {
                placeDoor(powered);
                everOpen = false;
                check("doors: powered door: in the doorway", level.getBlockState(doorway).is(powered) && level.getBlockState(doorway.above()).is(powered),
                        level.getBlockState(doorway) + " / " + level.getBlockState(doorway.above()));
                PathType t = Doors.pathType(nitori, level, doorway, PathType.BLOCKED);
                Object be = level.getBlockEntity(doorway);
                String info = String.valueOf(be);
                if (be instanceof com.createstats.blockentity.PoweredDoorBE p) {
                    var actor = Doors.actor(level, nitori);
                    info = "mayOperate " + p.mayOperate(actor) + " hasPower " + p.hasPower() + " mayReleaseByHand " + p.mayReleaseByHand(actor)
                            + " governed " + p.governed() + " failSecure " + p.failSecure() + " lockedDown " + p.lockedDown() + " released " + p.released();
                }
                check("doors: powered door: a door she may open for her path", t == PathType.DOOR_WOOD_CLOSED, t + " " + info + " " + level.getBlockState(doorway));
                WorldTools.goTo(nitori, "door test out", "", 1);
            }, () -> {
                everOpen |= open();
                return outside();
            }, () -> {
                check("doors: powered door: opened on her way", everOpen, "-");
                waited = 0;
            });
            s.then("doors: powered door: closed behind her", 100, () -> {}, () -> !open() || ++waited > 80, () -> {
                check("doors: powered door: closed behind her", !open(), level.getBlockState(doorway));
                backInside();
            });
        }

        Block keycard = block("create_lac:keycard_door");
        if (keycard != null) {
            s.then("doors: keycard door: no card, a wrong card: a wall; the right one: a door", 20, () -> {
                placeDoor(keycard);
                check("doors: keycard door: in the doorway", level.getBlockState(doorway).is(keycard) && level.getBlockState(doorway.above()).is(keycard),
                        level.getBlockState(doorway) + " / " + level.getBlockState(doorway.above()));
                com.mouba.create_lac.block.KeycardDoorBlockEntity be = (com.mouba.create_lac.block.KeycardDoorBlockEntity) level.getBlockEntity(doorway);
                be.configure(1234, 0xFF0000, SelfTest.p);
                PathType none = Doors.pathType(nitori, level, doorway, PathType.BLOCKED);
                ItemStack blank = new ItemStack(com.mouba.create_lac.register.ModItems.CARD.get());
                ItemHandlerHelper.insertItem(nitori.getMaidInv(), com.mouba.create_lac.item.CardHelper.encode(blank, 99, 0x00FF00), false);
                PathType wrong = Doors.pathType(nitori, level, doorway, PathType.BLOCKED);
                ItemHandlerHelper.insertItem(nitori.getMaidInv(), com.mouba.create_lac.item.CardHelper.encode(blank, 1234, 0x0000FF), false);
                PathType right = Doors.pathType(nitori, level, doorway, PathType.BLOCKED);
                check("doors: keycard door: without a card it's a wall to her path", none == null, none);
                check("doors: keycard door: with a wrong card too", wrong == null, wrong);
                check("doors: keycard door: with the right card in her bag, a door", right == PathType.DOOR_WOOD_CLOSED, right);
                nitori.getConfigManager().setOpenDoor(false);
                PathType off = Doors.pathType(nitori, level, doorway, PathType.BLOCKED);
                nitori.getConfigManager().setOpenDoor(true);
                check("doors: with TLM's \"open doors\" off for her, a wall again", off == null, off);
            }, () -> true, () -> {});
            s.then("doors: keycard door: she swipes her card, it opens, she goes through", 900, () -> {
                everOpen = false;
                WorldTools.goTo(nitori, "door test out", "", 1);
            }, () -> {
                everOpen |= open();
                return outside();
            }, () -> {
                check("doors: keycard door: it opened for her card", everOpen, "-");
                check("doors: keycard door: not hers to close (it closes itself)", !Doors.openedBy(nitori).containsKey(doorway), Doors.openedBy(nitori));
                waited = 0;
            });
            s.then("doors: keycard door: it closes itself", 200, () -> {}, () -> !open(), () -> {
                check("doors: keycard door: closed again by itself", !open(), level.getBlockState(doorway));
                backInside();
            });
        }

        s.then("doors: done", 20, () -> {}, () -> true, () -> {
            Errands.cancel(nitori, true);
            WorldTools.forget(nitori, "door test out");
        });
        return s;
    }
}
