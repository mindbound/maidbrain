package local.maidbrain.create;

import com.github.tartaricacid.touhoulittlemaid.entity.ai.brain.task.MaidCheckRateTask;
import com.github.tartaricacid.touhoulittlemaid.entity.chatbubble.implement.TextChatBubbleData;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.init.InitEntities;
import com.google.common.collect.ImmutableMap;
import com.simibubi.create.content.kinetics.crank.HandCrankBlock;
import com.simibubi.create.content.kinetics.crank.HandCrankBlockEntity;
import java.util.Comparator;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Stream;
import local.maidbrain.MaidBrainConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.behavior.BehaviorUtils;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiRecord;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The maid's crank work, ported from Maid Use Hand Crank 1.6.2's UseHandCrank (by sch246, MIT; behaviour unchanged
 * except where noted). She looks for a free crank around her work centre (home, or her master when following) and
 * around herself, claims it, walks to the block in front of it, and while her work shift lasts turns every free crank
 * within reach each operation interval: each turn gives the crank her stress capacity for the operation duration.
 */
final class UseCrank extends MaidCheckRateTask {
    private static final int MAX_DELAY_TIME = 60;
    /** Create's hand crank turns at 32 rpm; capacity is per rpm. */
    private static final float CRANK_RPM = 32;
    /** TLM's favorability at its highest level (3). */
    static final int MAX_FAVORABILITY = 384, HALF_FAVORABILITY = 192;

    private final float speed;
    private final RandomSource random = RandomSource.create();
    private int operationTimer, bubbleTimer;
    @Nullable
    private BlockPos crankPos;
    private boolean offHand;
    private float lastCapacity = -1;

    UseCrank(float speed) {
        super(ImmutableMap.of(MemoryModuleType.WALK_TARGET, MemoryStatus.VALUE_ABSENT, InitEntities.TARGET_POS.get(), MemoryStatus.VALUE_ABSENT));
        this.speed = speed;
        this.setMaxCheckRate(MAX_DELAY_TIME);
        this.bubbleTimer = nextBubbleTimer();
    }

    /** The stress capacity per rpm a maid gives at this favorability (SU = this x 32 rpm). */
    static float capacity(int favorability) {
        return (MaidBrainConfig.CRANK_BASE_STRESS.get() + favorability * (float) MaidBrainConfig.CRANK_STRESS_PER_POINT.get()) / CRANK_RPM;
    }

    /** How long one turn keeps a crank going at this favorability (doubled from half favorability, "endurance"). */
    static int duration(int favorability) {
        int ticks = MaidBrainConfig.CRANK_DURATION.get();
        return MaidBrainConfig.CRANK_ENDURANCE.get() && favorability >= HALF_FAVORABILITY ? ticks * 2 : ticks;
    }

    private static int reach() {
        return MaidBrainConfig.CRANK_REACH.get();
    }

    private boolean outOfReach(ServerLevel level, EntityMaid maid, BlockPos pos) {
        return SableCranks.distanceSqr(level, pos, maid.position()) > reach() * reach();
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, EntityMaid maid) {
        if (!super.checkExtraStartConditions(level, maid)) return false;
        BlockPos pos = findCrank(maid, level);
        if (pos == null) {
            if (crankPos != null) {
                CrankLocks.unlock(level, crankPos, this);
                crankPos = null;
            }
            return false;
        }
        if (!pos.equals(crankPos)) {
            if (crankPos != null) CrankLocks.unlock(level, crankPos, this);
            crankPos = pos;
            if (MaidBrainConfig.CRANK_CLAIM_AHEAD.get() && !CrankLocks.tryLock(level, crankPos, this)) {
                crankPos = null;
                return false;
            }
        }
        if (outOfReach(level, maid, crankPos)) {
            BehaviorUtils.setWalkAndLookTargetMemories(maid, SableCranks.global(level, frontOf(level, crankPos)), speed, 0);
            this.setNextCheckTickCount(5);
            return false;
        }
        return true;
    }

    @Override
    protected void start(ServerLevel level, EntityMaid maid, long gameTime) {
        if (crankPos != null) maid.getLookControl().setLookAt(crankPos.getCenter());
    }

    /** The block in front of a hand crank (where she stands), or the position itself for anything else. */
    private static BlockPos frontOf(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getBlock() instanceof HandCrankBlock ? pos.relative(state.getValue(HandCrankBlock.FACING)) : pos;
    }

    @Override
    protected boolean canStillUse(ServerLevel level, EntityMaid maid, long gameTime) {
        if (maid.getScheduleDetail() != Activity.WORK) return false; // off duty
        if (crankPos == null || !(level.getBlockEntity(crankPos) instanceof HandCrankBlockEntity)) return false;
        return !outOfReach(level, maid, crankPos);
    }

    @Override
    protected boolean timedOut(long gameTime) {
        return false;
    }

    @Override
    protected void tick(ServerLevel level, EntityMaid maid, long gameTime) {
        if (crankPos == null) return;
        CrankLocks.refresh(level, crankPos, this);
        int interval = MaidBrainConfig.CRANK_INTERVAL.get();
        maid.getLookControl().setLookAt(crankPos.getCenter());
        if (operationTimer == 0) {
            claimNearest(level, maid);
            turnFreeCrank(level, maid);
        } else if (MaidBrainConfig.CRANK_TWO_HANDED.get() && operationTimer == interval / 2 && maid.getFavorability() >= MAX_FAVORABILITY) {
            offHand = !offHand; // highest favorability: the other hand turns another crank half an interval later
            turnFreeCrank(level, maid);
            offHand = !offHand;
        }
        operationTimer = (operationTimer + 1) % interval;
        chatBubbles(maid);
    }

    private void claimNearest(ServerLevel level, EntityMaid maid) {
        BlockPos pos = nearestInReach(maid, level, p -> level.getBlockEntity(p) instanceof HandCrankBlockEntity && CrankLocks.canLock(level, p, this));
        if (pos != null && !pos.equals(crankPos) && CrankLocks.tryLock(level, pos, this)) {
            if (crankPos != null) CrankLocks.unlock(level, crankPos, this);
            crankPos = pos;
        }
    }

    private void turnFreeCrank(ServerLevel level, EntityMaid maid) {
        int half = MaidBrainConfig.CRANK_DURATION.get() / 2;
        BlockPos pos = nearestInReach(maid, level, p -> level.getBlockEntity(p) instanceof HandCrankBlockEntity crank && crank.inUse <= half);
        if (pos != null) turn(level, maid, pos);
    }

    private void chatBubbles(EntityMaid maid) {
        if (MaidBrainConfig.CRANK_RANDOM_WALK.get() && maid.canBrainMoving()) return; // only at a fixed station
        if (--bubbleTimer > 0) return;
        bubbleTimer = nextBubbleTimer();
        maid.getChatBubbleManager().addChatBubble(TextChatBubbleData.type2(CrankLines.random(maid, random)));
    }

    private int nextBubbleTimer() {
        int r = MaidBrainConfig.CRANK_BUBBLE_INTERVAL.get();
        return r <= 0 ? Integer.MAX_VALUE : r / 2 + random.nextInt(r);
    }

    @Override
    protected void stop(ServerLevel level, EntityMaid maid, long gameTime) {
        operationTimer = 0;
        if (crankPos != null) {
            CrankLocks.unlock(level, crankPos, this);
            crankPos = null;
        }
        maid.getBrain().eraseMemory(InitEntities.TARGET_POS.get());
        maid.getBrain().eraseMemory(MemoryModuleType.LOOK_TARGET);
        maid.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
    }

    @Nullable
    private BlockPos findCrank(EntityMaid maid, ServerLevel level) {
        int centerRadius = MaidBrainConfig.CRANK_CENTER_RADIUS.get();
        if (centerRadius == 0) {
            // TLM's maids stay a little inside their configured radius, so search a little inside it too
            centerRadius = maid.isHomeModeEnable() ? (int) maid.getRestrictRadius() - 1 : (int) maid.getRestrictRadius() - 2;
        }
        Vec3 center = maid.hasRestriction() ? maid.getRestrictCenter().getCenter()
                : Optional.ofNullable(maid.getOwner()).map(e -> e.position()).orElse(maid.position());
        int maidRadius = MaidBrainConfig.CRANK_MAID_RADIUS.get();
        if (maidRadius == 0) maidRadius = reach();
        Vec3 maidPos = maid.position();
        return cranksAround(level, center, centerRadius, maidPos, maidRadius)
                .map(PoiRecord::getPos)
                .filter(p -> level.getBlockEntity(p) instanceof HandCrankBlockEntity crank && crank.inUse == 0 && CrankLocks.canLock(level, p, this))
                .min(Comparator.comparingDouble(p -> SableCranks.distanceSqr(level, p, maidPos)))
                .orElse(null);
    }

    /** Cranks whose front is within the centre's radius, or that are within the maid's radius of her. */
    private static Stream<PoiRecord> cranksAround(ServerLevel level, Vec3 center, int centerRadius, Vec3 maidPos, int maidRadius) {
        int minX = Math.min((int) center.x() - centerRadius, (int) maidPos.x() - maidRadius);
        int maxX = Math.max((int) center.x() + centerRadius, (int) maidPos.x() + maidRadius);
        int minZ = Math.min((int) center.z() - centerRadius, (int) maidPos.z() - maidRadius);
        int maxZ = Math.max((int) center.z() + centerRadius, (int) maidPos.z() + maidRadius);
        int centerSqr = centerRadius * centerRadius, maidSqr = maidRadius * maidRadius;
        PoiManager poi = level.getPoiManager();
        Stream<PoiRecord> stream = ChunkPos.rangeClosed(new ChunkPos(Math.floorDiv(minX, 16), Math.floorDiv(minZ, 16)),
                        new ChunkPos(Math.floorDiv(maxX, 16), Math.floorDiv(maxZ, 16)))
                .flatMap(chunk -> poi.getInChunk(t -> t.value() == CrankPoi.HAND_CRANK.get(), chunk, PoiManager.Occupancy.ANY));
        stream = Stream.concat(stream, SableCranks.cranks(level, BlockPos.containing(maidPos), Math.max(centerSqr, maidSqr)));
        return stream.filter(r -> SableCranks.distanceSqr(level, frontOf(level, r.getPos()), center) <= centerSqr
                || SableCranks.distanceSqr(level, r.getPos(), maidPos) <= maidSqr);
    }

    @Nullable
    private static BlockPos nearestInReach(EntityMaid maid, ServerLevel level, Predicate<BlockPos> test) {
        int reachSqr = reach() * reach();
        Stream<PoiRecord> stream = level.getPoiManager().getInRange(t -> t.value() == CrankPoi.HAND_CRANK.get(), maid.blockPosition(), reach(), PoiManager.Occupancy.ANY);
        stream = Stream.concat(stream, SableCranks.cranks(level, maid.blockPosition(), reachSqr));
        return stream.map(PoiRecord::getPos)
                .filter(p -> SableCranks.distanceSqr(level, p, maid.position()) <= reachSqr)
                .filter(test)
                .min(Comparator.comparingDouble(p -> SableCranks.distanceSqr(level, p, maid.position())))
                .orElse(null);
    }

    private void turn(ServerLevel level, EntityMaid maid, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof HandCrankBlockEntity crank)) return;
        // Direction: an item frame on the crank turns it backwards; a crank already turning keeps its direction.
        boolean back = MaidBrainConfig.CRANK_ITEM_FRAMES.get() && !level.getEntitiesOfClass(ItemFrame.class, new AABB(pos)).isEmpty();
        if (crank.getSpeed() != 0) {
            back = crank.getBlockState().getValue(HandCrankBlock.FACING).getAxisDirection() == Direction.AxisDirection.POSITIVE
                    ? crank.getSpeed() < 0 : crank.getSpeed() > 0;
        }
        int favorability = maid.getFavorability();
        float capacity = capacity(favorability);
        int ticks = duration(favorability);
        if (crank instanceof MaidCrankState state) state.maidbrain$setPower(capacity, ticks);
        boolean update = crank.getGeneratedSpeed() == 0 || back != crank.backwards || lastCapacity != capacity;
        lastCapacity = capacity;
        crank.inUse = ticks;
        crank.backwards = back;
        if (update) crank.updateGeneratedRotation();
        maid.swing(offHand ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
    }
}
