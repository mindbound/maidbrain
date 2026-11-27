package local.maidbrain.world;

import com.github.tartaricacid.touhoulittlemaid.api.bauble.IChestType;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.inventory.chest.ChestManager;
import local.maidbrain.MaidBrain;
import local.maidbrain.MaidBrainConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

/**
 * The containers at a place: storage blocks (what TLM counts as a chest: vanilla chests and barrels, its snack cabinet,
 * Iron Chests; plus the {@code maidbrain:storage} block tag, e.g. Create's item vault) within a box around the place's
 * spot, each with an item handler. A double chest counts once, so does a multiblock whose parts share one handler.
 * Opening and closing one shows (the lid, the barrel's open face, an arm swing), sounds and is a game event (heard).
 */
public final class Containers {
    /** Extra storage blocks (data pack: {@code data/maidbrain/tags/block/storage.json}). */
    public static final TagKey<Block> STORAGE = TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(MaidBrain.MODID, "storage"));

    private Containers() {}

    /** Whether this block entity is a storage container (not a machine, not an ender chest). */
    public static boolean isStorage(BlockEntity be) {
        if (be == null || be instanceof EnderChestBlockEntity) return false;
        if (be.getBlockState().is(STORAGE)) return true;
        try {
            for (IChestType t : ChestManager.getAllChestTypes()) if (t.isChest(be)) return true;
        } catch (RuntimeException ignored) { // not set up yet
        }
        return be instanceof ShulkerBoxBlockEntity;
    }

    @Nullable
    public static IItemHandler handler(ServerLevel level, BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        if (!isStorage(be)) return null;
        return level.getCapability(Capabilities.ItemHandler.BLOCK, pos, be.getBlockState(), be, null);
    }

    /** The containers within the box around {@code center} (nearest first; at most the setting's number). */
    public static List<BlockPos> at(ServerLevel level, BlockPos center) {
        int r = MaidBrainConfig.CONTAINER_RADIUS.get(), h = MaidBrainConfig.CONTAINER_HEIGHT.get(), max = MaidBrainConfig.CONTAINER_MAX.get();
        List<BlockPos> found = new ArrayList<>();
        for (int cx = (center.getX() - r) >> 4; cx <= (center.getX() + r) >> 4; cx++) {
            for (int cz = (center.getZ() - r) >> 4; cz <= (center.getZ() + r) >> 4; cz++) {
                if (!level.hasChunk(cx, cz)) continue;
                LevelChunk chunk = level.getChunk(cx, cz);
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    BlockPos p = be.getBlockPos();
                    if (Math.abs(p.getX() - center.getX()) > r || Math.abs(p.getZ() - center.getZ()) > r || Math.abs(p.getY() - center.getY()) > h) continue;
                    if (isStorage(be)) found.add(p.immutable());
                }
            }
        }
        found.sort(Comparator.comparingDouble(p -> p.distSqr(center)));
        Set<BlockPos> seen = new HashSet<>();
        Set<IItemHandler> handlers = Collections.newSetFromMap(new IdentityHashMap<>());
        List<BlockPos> out = new ArrayList<>();
        for (BlockPos p : found) {
            if (out.size() >= max) break;
            BlockState st = level.getBlockState(p);
            if (st.getBlock() instanceof ChestBlock && st.hasProperty(ChestBlock.TYPE) && st.getValue(ChestBlock.TYPE) != ChestType.SINGLE
                    && seen.contains(p.relative(ChestBlock.getConnectedDirection(st)))) continue; // the other half of a double chest
            IItemHandler hd = handler(level, p);
            if (hd == null || !handlers.add(hd)) continue; // no handler, or one already listed (a multiblock's parts)
            seen.add(p);
            out.add(p);
        }
        return out;
    }

    /** Whether someone (a player) has it open now, by TLM's chest types (vanilla chests count their viewers). */
    public static boolean inUse(ServerLevel level, BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        if (be == null) return false;
        try {
            for (IChestType t : ChestManager.getAllChestTypes()) {
                if (t.isChest(be)) return t.getOpenCount(level, pos, be) > 0 && t.getOpenCount(level, pos, be) != IChestType.DENY_COUNT;
            }
        } catch (RuntimeException ignored) {
        }
        return false;
    }

    /**
     * Whether she can reach into it from where she stands: near enough, and nothing in between (a ray from her eyes
     * meets the container first), so she doesn't reach through a wall.
     */
    public static boolean canReach(ServerLevel level, EntityMaid maid, BlockPos pos) {
        Vec3 eye = maid.getEyePosition(), to = Vec3.atCenterOf(pos);
        if (eye.distanceToSqr(to) > 4.5 * 4.5) return false;
        var hit = level.clip(new net.minecraft.world.level.ClipContext(eye, to, net.minecraft.world.level.ClipContext.Block.OUTLINE,
                net.minecraft.world.level.ClipContext.Fluid.NONE, maid));
        return hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS || hit.getBlockPos().equals(pos);
    }

    /**
     * She opens it: looks at it, reaches out; the lid or front opens, the sound plays, the game hears it. True when she
     * opened a barrel's front herself (it was shut), so she shuts it again; one someone else has open stays open.
     */
    public static boolean open(ServerLevel level, EntityMaid maid, BlockPos pos) {
        boolean front = false;
        maid.getLookControl().setLookAt(Vec3.atCenterOf(pos));
        maid.swing(InteractionHand.MAIN_HAND);
        BlockState st = level.getBlockState(pos);
        BlockEntity be = level.getBlockEntity(pos);
        SoundEvent sound = SoundEvents.CHEST_OPEN;
        if (be instanceof ChestBlockEntity) {
            level.blockEvent(pos, st.getBlock(), 1, ChestBlockEntity.getOpenCount(level, pos) + 1);
        } else if (st.hasProperty(BarrelBlock.OPEN)) {
            if (!st.getValue(BarrelBlock.OPEN)) {
                level.setBlock(pos, st.setValue(BarrelBlock.OPEN, true), 3);
                front = true;
            }
            sound = SoundEvents.BARREL_OPEN;
        } else if (be instanceof ShulkerBoxBlockEntity) {
            level.blockEvent(pos, st.getBlock(), 1, 1);
            sound = SoundEvents.SHULKER_BOX_OPEN;
        }
        level.playSound(null, pos, sound, SoundSource.BLOCKS, 0.5F, level.random.nextFloat() * 0.1F + 0.9F);
        level.gameEvent(maid, GameEvent.CONTAINER_OPEN, pos);
        return front;
    }

    /** And closes it again (a lid stays up while a player still has it open; a barrel's front only if she opened it). */
    public static void close(ServerLevel level, EntityMaid maid, BlockPos pos, boolean front) {
        BlockState st = level.getBlockState(pos);
        BlockEntity be = level.getBlockEntity(pos);
        SoundEvent sound = SoundEvents.CHEST_CLOSE;
        if (be instanceof ChestBlockEntity) {
            level.blockEvent(pos, st.getBlock(), 1, ChestBlockEntity.getOpenCount(level, pos));
        } else if (st.hasProperty(BarrelBlock.OPEN)) {
            if (front && st.getValue(BarrelBlock.OPEN)) level.setBlock(pos, st.setValue(BarrelBlock.OPEN, false), 3);
            sound = SoundEvents.BARREL_CLOSE;
        } else if (be instanceof ShulkerBoxBlockEntity) {
            level.blockEvent(pos, st.getBlock(), 1, 0);
            sound = SoundEvents.SHULKER_BOX_CLOSE;
        }
        level.playSound(null, pos, sound, SoundSource.BLOCKS, 0.5F, level.random.nextFloat() * 0.1F + 0.9F);
        level.gameEvent(maid, GameEvent.CONTAINER_CLOSE, pos);
    }

    /** Free slots in a handler. */
    public static int free(IItemHandler h) {
        int n = 0;
        for (int i = 0; i < h.getSlots(); i++) if (h.getStackInSlot(i).isEmpty()) n++;
        return n;
    }

    /** Whether it holds any of this item (by id). */
    public static boolean holds(IItemHandler h, String id) {
        for (int i = 0; i < h.getSlots(); i++) {
            var s = h.getStackInSlot(i);
            if (!s.isEmpty() && MaidItems.id(s).equals(id)) return true;
        }
        return false;
    }
}
