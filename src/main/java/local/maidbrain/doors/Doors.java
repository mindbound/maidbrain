package local.maidbrain.doors;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.mojang.authlib.GameProfile;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import local.maidbrain.MaidBrain;
import local.maidbrain.MaidBrainConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import org.jetbrains.annotations.Nullable;

/**
 * Doors TLM's maids don't open on their own (0.15.0, roadmap step 11). TLM opens only vanilla-type doors in
 * {@code #minecraft:wooden_doors} (and fence gates), though its pathfinder plans through any closed vanilla-type door
 * that opens by hand; doors of other mods' own kinds are walls to it. Maid Brain handles the rest, beside TLM's own
 * door behaviour (which keeps the wooden doors):
 * <ul>
 * <li>{@link Kind#HAND}: a vanilla-type door that opens by hand but isn't in the tag (vanilla copper doors, Create Deco's
 * metal doors, ...): opened and closed with the door's own {@code setOpen}, as TLM does for wooden doors.</li>
 * <li>{@link Kind#USE}: another mod's door block with an {@code open} property, in {@code #maidbrain:maid_doors} or
 * (setting {@code doors.guessCustom}) any such block whose id ends in "door": opened as a player's right-click would,
 * by a stand-in player with her master's name and id (so a door that checks who may pass checks her master).</li>
 * <li>{@link Kind#KEYCARD}: Create: Lights &amp; Controls' keycard doors: she swipes a card from her inventory whose
 * code matches the door; the door does the rest (beep, open, closing itself).</li>
 * <li>{@link Kind#POWERED}: Create: Stats &amp; Power's powered doors: opened like {@link Kind#USE}, with her
 * master's clearance; her path goes through one only if her master may pass it.</li>
 * </ul>
 * Her pathfinder counts a closed door of the last three kinds as one she can open when she can
 * ({@code MaidNodeEvaluatorDoorMixin}). TLM's per-maid "open doors" setting covers them all. A door that refused her
 * is a wall for her for a while. {@code #maidbrain:not_maid_doors} keeps any block out.
 */
public final class Doors {
    public static final TagKey<Block> MAID_DOORS = TagKey.create(Registries.BLOCK, MaidBrain.id("maid_doors"));
    public static final TagKey<Block> NOT_MAID_DOORS = TagKey.create(Registries.BLOCK, MaidBrain.id("not_maid_doors"));

    public enum Kind { NONE, HAND, USE, KEYCARD, POWERED }

    /** A door she opened is forgotten (left as it is) beyond this many blocks, as TLM does. */
    static final double FORGET = 8;
    /** A door that didn't open for her stays a wall for her this many ticks. */
    static final int REFUSED_TICKS = 200;

    /** Per maid: the doors she opened (lower half) and their kind, to close behind her. */
    private static final Map<EntityMaid, Map<BlockPos, Kind>> OPENED = Collections.synchronizedMap(new WeakHashMap<>());
    /** Per maid: doors that refused her, and until when. */
    private static final Map<EntityMaid, Map<BlockPos, Long>> REFUSED = Collections.synchronizedMap(new WeakHashMap<>());
    /**
     * 0.24.4: per maid, the doors she acted on lately (lower half, as a long) and when (game time): what they do then is her
     * own doing to her ears. A door she opens by hand sends the game's event as hers; one she opens as her master (a
     * right-click as him) or with a keycard (it beeps, opens half a second later and closes itself after five) doesn't:
     * Skadi heard the bunker's keycard door she had opened as "a door opening right by her (2 times)" (the user's test).
     */
    private static final Map<EntityMaid, Map<Long, Long>> TOUCHED = Collections.synchronizedMap(new WeakHashMap<>());
    /** What a door she acted on does this many ticks after counts as hers (a keycard door shuts itself after 100). */
    public static final long OWN_TICKS = 200;

    /** Per block: its {@code open} property, if it has one. */
    private static final Map<Block, Optional<BooleanProperty>> OPEN_PROPERTY = new ConcurrentHashMap<>();

    private Doors() {}

    public static boolean on() {
        if (!MaidBrainConfig.DOORS.get()) return false;
        DoorSupport.whyNot(); // logs once whether her pathfinder takes other mods' doors
        return true;
    }

    // --- what kind of door -----------------------------------------------------------------------------------------

    /** What Maid Brain makes of the block: NONE for anything not a door and for what TLM handles itself. */
    public static Kind kind(BlockState state) {
        Block b = state.getBlock();
        if (b instanceof FenceGateBlock || b instanceof TrapDoorBlock || state.is(NOT_MAID_DOORS)) return Kind.NONE;
        if (b instanceof DoorBlock d) return d.type().canOpenByHand() && !state.is(BlockTags.WOODEN_DOORS) ? Kind.HAND : Kind.NONE;
        if (Keycards.is(b)) return Kind.KEYCARD;
        if (PoweredDoors.is(b)) return Kind.POWERED;
        if (openProperty(state) == null) return Kind.NONE;
        if (state.is(MAID_DOORS)) return Kind.USE;
        return MaidBrainConfig.DOORS_GUESS.get() && looksLikeDoor(b) ? Kind.USE : Kind.NONE;
    }

    /** Its id ends in "door" ("sliding_barn_door"; not "trapdoor", "doorbell" or "door_mat"). */
    static boolean looksLikeDoor(Block b) {
        String path = BuiltInRegistries.BLOCK.getKey(b).getPath();
        return (path.endsWith("_door") || path.equals("door")) && !path.endsWith("trapdoor");
    }

    @Nullable
    static BooleanProperty openProperty(BlockState state) {
        return OPEN_PROPERTY.computeIfAbsent(state.getBlock(), b -> {
            if (state.hasProperty(BlockStateProperties.OPEN)) return Optional.of(BlockStateProperties.OPEN);
            for (Property<?> p : state.getProperties()) {
                if (p instanceof BooleanProperty bp && p.getName().equals("open")) return Optional.of(bp);
            }
            return Optional.empty();
        }).orElse(null);
    }

    public static boolean isOpen(BlockState state) {
        BooleanProperty p = openProperty(state);
        return p != null && state.getValue(p);
    }

    /** The lower half of a two-high door (the one the door's own data sits in); the position itself otherwise. */
    public static BlockPos base(BlockState state, BlockPos pos) {
        if (state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) && state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER) {
            return pos.below();
        }
        return pos;
    }

    // --- her pathfinder ------------------------------------------------------------------------------------------------

    /**
     * For her pathfinder (TLM's {@code MaidNodeEvaluator}): the path type of a door of another mod's kind for her, or
     * null to keep TLM's. Closed and one she may open: a closed wooden door is to TLM (she opens it on the way).
     * Open: passable when what's left of it in the block is a thin panel or nothing (as for an open vanilla door).
     */
    @Nullable
    public static PathType pathType(EntityMaid maid, BlockGetter getter, BlockPos pos, PathType tlm) {
        if (!on()) return null;
        BlockState state = getter.getBlockState(pos);
        Kind k = kind(state);
        if (k == Kind.NONE || k == Kind.HAND) return null; // vanilla-type doors: TLM's pathfinder has them right
        if (isOpen(state)) return thinOrEmpty(state.getCollisionShape(getter, pos)) ? PathType.DOOR_OPEN : null;
        if (!maid.getConfigManager().isOpenDoor() || !(maid.level() instanceof ServerLevel level)) return null;
        BlockPos base = base(state, pos);
        if (refused(maid, base, level.getGameTime())) return null;
        boolean can = switch (k) {
            case USE -> true;
            case KEYCARD -> Keycards.cardFor(maid, level, base) != null;
            case POWERED -> PoweredDoors.mayPass(level, base, actor(level, maid));
            default -> false;
        };
        return can ? PathType.DOOR_WOOD_CLOSED : null;
    }

    /** 0.25.3: off only in the self-test, to show the old way beside the new. */
    public static volatile boolean openKeycardPlannedShut = true;

    /**
     * 0.25.3: for her own pathfinder ({@link local.maidbrain.path.Terrain#levelDoor}): as {@link #pathType}, but an open
     * keycard door she could open is planned shut, with a door's cost. It shuts itself 100 ticks after it opened, so a
     * walk planned through it while it's open often meets it shut: in play her walk out of the bunker was planned
     * while the door she had come in by was still open, 83 ticks after she got to the chests, and it shut as she got
     * to it (162 ticks against 146, four times out of four; reproduced on the dev server's copy of the bunker).
     */
    @Nullable
    public static PathType planType(EntityMaid maid, BlockGetter getter, BlockPos pos) {
        BlockState state = getter.getBlockState(pos);
        if (on() && openKeycardPlannedShut && kind(state) == Kind.KEYCARD && isOpen(state) && maid.getConfigManager().isOpenDoor() && maid.level() instanceof ServerLevel level) {
            BlockPos base = base(state, pos);
            if (!refused(maid, base, level.getGameTime()) && Keycards.cardFor(maid, level, base) != null) return PathType.DOOR_WOOD_CLOSED;
        }
        return pathType(maid, getter, pos, null);
    }

    static boolean thinOrEmpty(VoxelShape shape) {
        if (shape.isEmpty()) return true;
        AABB b = shape.bounds();
        return b.getXsize() <= 0.25 || b.getZsize() <= 0.25 || b.maxY <= 0.5;
    }

    // --- every few ticks, in her core activity ----------------------------------------------------------------------

    /** Opens the doors on the next and last step of her path that she can open; closes the ones she's through. */
    static void tick(ServerLevel level, EntityMaid maid) {
        if (!on()) return;
        long now = level.getGameTime();
        Path path = maid.getBrain().getMemory(MemoryModuleType.PATH).orElse(null);
        BlockPos prev = null, next = null;
        if (path != null && !path.notStarted() && !path.isDone()) {
            Node p = path.getPreviousNode(), n = path.getNextNode();
            prev = p == null ? null : p.asBlockPos();
            next = n.asBlockPos();
            if (maid.getConfigManager().isOpenDoor()) {
                if (prev != null) openAt(level, maid, prev, now);
                openAt(level, maid, next, now);
            }
        }
        closeBehind(level, maid, prev, next);
    }

    static void openAt(ServerLevel level, EntityMaid maid, BlockPos node, long now) {
        BlockState state = level.getBlockState(node);
        Kind k = kind(state);
        if (k == Kind.NONE || isOpen(state)) return;
        BlockPos base = base(state, node);
        if (refused(maid, base, now)) return;
        touched(maid, base, now);
        switch (k) {
            case HAND -> {
                ((DoorBlock) state.getBlock()).setOpen(maid, level, state, node, true);
                opened(maid).put(base, k);
            }
            case USE, POWERED -> {
                rightClick(level, maid, base, level.getBlockState(base));
                if (isOpen(level.getBlockState(base))) {
                    opened(maid).put(base, k);
                } else {
                    refuse(level, maid, base, now, k == Kind.POWERED ? "her master's clearance isn't enough, or it has no power" : "it didn't open");
                }
            }
            case KEYCARD -> {
                ItemStack card = Keycards.cardFor(maid, level, base);
                if (card == null) {
                    refuse(level, maid, base, now, "she has no card for it");
                    return;
                }
                Boolean granted = Keycards.swipe(maid, level, base, level.getBlockState(base), card);
                if (granted == null) return; // the door is busy (opening or open): she waits
                maid.swing(InteractionHand.MAIN_HAND);
                if (!granted) refuse(level, maid, base, now, "her card was refused");
                // it closes itself, so it isn't hers to close
            }
            default -> {}
        }
    }

    /** Closes the doors she opened once she's through and no other maid is coming through; forgets far ones. */
    static void closeBehind(ServerLevel level, EntityMaid maid, @Nullable BlockPos prev, @Nullable BlockPos next) {
        Map<BlockPos, Kind> mine = OPENED.get(maid);
        if (mine == null || mine.isEmpty()) return;
        for (Iterator<Map.Entry<BlockPos, Kind>> it = mine.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<BlockPos, Kind> e = it.next();
            BlockPos pos = e.getKey();
            if (!pos.closerToCenterThan(maid.position(), FORGET)) {
                it.remove();
                continue;
            }
            if (onIt(pos, prev) || onIt(pos, next) || maid.blockPosition().equals(pos) || maid.blockPosition().equals(pos.above())) continue;
            if (pos.closerToCenterThan(maid.position(), 1.5)) continue; // still in the doorway
            BlockState state = level.getBlockState(pos);
            if (kind(state) != e.getValue() || !isOpen(state)) {
                it.remove();
                continue;
            }
            if (othersComing(level, maid, pos)) continue;
            touched(maid, pos, level.getGameTime());
            switch (e.getValue()) {
                case HAND -> ((DoorBlock) state.getBlock()).setOpen(maid, level, state, pos, false);
                case USE, POWERED -> rightClick(level, maid, pos, state);
                default -> {}
            }
            it.remove();
        }
    }

    static boolean onIt(BlockPos door, @Nullable BlockPos node) {
        return node != null && (node.equals(door) || node.equals(door.above()));
    }

    /** Another maid within two blocks whose next or last step is this door (TLM's rule for holding a door open). */
    static boolean othersComing(ServerLevel level, EntityMaid maid, BlockPos pos) {
        List<EntityMaid> near = level.getEntitiesOfClass(EntityMaid.class, new AABB(pos).inflate(2), m -> m != maid);
        for (EntityMaid m : near) {
            Path p = m.getBrain().getMemory(MemoryModuleType.PATH).orElse(null);
            if (p == null || p.isDone()) continue;
            Node prev = p.getPreviousNode(), next = p.getNextNode();
            if ((prev != null && onIt(pos, prev.asBlockPos())) || onIt(pos, next.asBlockPos())) return true;
        }
        return false;
    }

    static Map<BlockPos, Kind> opened(EntityMaid maid) {
        return OPENED.computeIfAbsent(maid, m -> new HashMap<>());
    }

    /** Doors whose passability needs the world itself (her inventory, the door's block entity, a stand-in player). */
    public static boolean needsLevel(BlockState state) {
        Kind k = kind(state);
        return k == Kind.KEYCARD || k == Kind.POWERED;
    }

    /** The doors (lower halves) that refused her and are still walls for her (for her own pathfinder's searches). */
    public static java.util.List<BlockPos> refusedNow(EntityMaid maid, long now) {
        Map<BlockPos, Long> r = REFUSED.get(maid);
        if (r == null) return java.util.List.of();
        synchronized (REFUSED) {
            java.util.List<BlockPos> out = new java.util.ArrayList<>();
            for (Map.Entry<BlockPos, Long> e : r.entrySet()) if (now < e.getValue()) out.add(e.getKey());
            return out;
        }
    }

    static boolean refused(EntityMaid maid, BlockPos base, long now) {
        Map<BlockPos, Long> r = REFUSED.get(maid);
        if (r == null) return false;
        Long until = r.get(base);
        if (until == null) return false;
        if (now < until) return true;
        r.remove(base);
        return false;
    }

    /** That door is a wall for her for a while; her path is dropped so she finds another way. */
    static void refuse(ServerLevel level, EntityMaid maid, BlockPos base, long now, String why) {
        REFUSED.computeIfAbsent(maid, m -> new HashMap<>()).put(base.immutable(), now + REFUSED_TICKS);
        maid.getBrain().eraseMemory(MemoryModuleType.PATH);
        maid.getNavigation().stop();
        MaidBrain.LOG.info("Maid Brain: {} can't open the {} at {} ({})", maid.getName().getString(),
                BuiltInRegistries.BLOCK.getKey(level.getBlockState(base).getBlock()), base.toShortString(), why);
    }

    // --- acting as her master ----------------------------------------------------------------------------------------

    /**
     * A stand-in player with her master's id and name, where she stands, empty-handed: a door that checks who may pass
     * checks her master (the user: "she should interact with anything that needs clearance with mine"). Not in the
     * world; setting {@code doors.masterClearance} off makes it a nameless stand-in of its own.
     */
    public static FakePlayer actor(ServerLevel level, EntityMaid maid) {
        UUID owner = maid.getOwnerUUID();
        GameProfile profile;
        if (owner != null && MaidBrainConfig.DOORS_MASTER.get()) {
            Player online = level.getServer().getPlayerList().getPlayer(owner);
            String name = online != null ? online.getGameProfile().getName()
                    : level.getServer().getProfileCache() != null ? level.getServer().getProfileCache().get(owner).map(GameProfile::getName).orElse("Maid") : "Maid";
            profile = new GameProfile(owner, name);
        } else {
            profile = new GameProfile(UUID.nameUUIDFromBytes("maidbrain:door".getBytes(java.nio.charset.StandardCharsets.UTF_8)), "[Maid Brain]");
        }
        FakePlayer p = FakePlayerFactory.get(level, profile);
        p.moveTo(maid.getX(), maid.getY(), maid.getZ(), maid.getYRot(), maid.getXRot());
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        p.setShiftKeyDown(false);
        return p;
    }

    /** Her master's right-click on the door, from where she stands (the face towards her). */
    static InteractionResult rightClick(ServerLevel level, EntityMaid maid, BlockPos pos, BlockState state) {
        FakePlayer p = actor(level, maid);
        Vec3 centre = Vec3.atCenterOf(pos);
        Direction face = Direction.getNearest(maid.getX() - centre.x, 0, maid.getZ() - centre.z);
        Vec3 at = centre.add(face.getStepX() * 0.5, 0, face.getStepZ() * 0.5);
        InteractionResult r = state.useWithoutItem(level, p, new BlockHitResult(at, face, pos, false));
        maid.swing(InteractionHand.MAIN_HAND);
        return r;
    }

    /** For the self-test: forgets what she opened and what refused her. */
    public static void reset(EntityMaid maid) {
        OPENED.remove(maid);
        REFUSED.remove(maid);
    }

    /** For the self-test: the doors she opened and will close behind her. */
    /** 0.24.4: she acts on the door (opens it, swipes her card, closes it): what it does next is her own doing. */
    public static void touched(EntityMaid maid, BlockPos base, long now) {
        Map<Long, Long> m = TOUCHED.computeIfAbsent(maid, k -> new java.util.HashMap<>());
        synchronized (m) {
            m.values().removeIf(t -> now - t > OWN_TICKS);
            m.put(base.asLong(), now);
        }
    }

    /**
     * 0.24.4: whether a sound with no creature behind it, at {@code at}, comes from a door she acted on in the last
     * {@link #OWN_TICKS} ticks (the door's two blocks, or a block beside it where a reader or a double door's other half is).
     */
    public static boolean ownSound(EntityMaid maid, Vec3 at, long now) {
        Map<Long, Long> m = TOUCHED.get(maid);
        if (m == null) return false;
        BlockPos p = BlockPos.containing(at);
        synchronized (m) {
            for (Map.Entry<Long, Long> e : m.entrySet()) {
                if (now - e.getValue() > OWN_TICKS || now < e.getValue()) continue;
                BlockPos d = BlockPos.of(e.getKey());
                if (Math.abs(p.getX() - d.getX()) <= 1 && Math.abs(p.getZ() - d.getZ()) <= 1 && p.getY() >= d.getY() - 1 && p.getY() <= d.getY() + 2) return true;
            }
        }
        return false;
    }

    public static Map<BlockPos, Kind> openedBy(EntityMaid maid) {
        Map<BlockPos, Kind> m = OPENED.get(maid);
        return m == null ? Map.of() : Map.copyOf(m);
    }
}
