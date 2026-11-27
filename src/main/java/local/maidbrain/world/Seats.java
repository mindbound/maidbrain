package local.maidbrain.world;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import local.maidbrain.MaidBrain;
import local.maidbrain.MaidBrainConfig;
import local.maidbrain.create.SeatSupport;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.event.entity.EntityMountEvent;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * 0.17.5: Create's seats and a maid. Create seats any living thing but a player that steps onto a free seat (and one
 * walking into a seat on a moving contraption); a maid on her way somewhere was caught by one and stayed there, her
 * routine waiting (seen in play, 2026-11-24). Now a seat takes her only when it's chosen, and how she got on is kept
 * with her (her persistent data, so a reload doesn't change it):
 * <ul>
 *   <li>{@link #OWN}: she takes it herself (a later take_seat tool or routine step marks it with {@link #choosing});</li>
 *   <li>{@link #MASTER}: her master leads her onto it (Create seats a led mob when its holder right-clicks a seat);</li>
 *   <li>{@link #FOLLOW}: her master is aboard a contraption near her (she followed him onto a train); she gets up once he's
 *   no longer aboard it and it has stopped.</li>
 * </ul>
 * Anything else ({@link #STEPPED}, or no mark: seated before 0.17.5) she gets up from at once, unless it moves.
 */
public final class Seats {
    public static final String KEY = "maidbrain_seat";
    public static final String OWN = "own", MASTER = "master", FOLLOW = "follow", STEPPED = "stepped";
    /** Her master aboard a contraption within this many blocks of her: a seat on it may take her. */
    static final double FOLLOW_RANGE = 16;

    private static final Set<EntityMaid> CHOOSING = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));

    private Seats() {}

    static boolean on() {
        return SeatSupport.active() && MaidBrainConfig.SEATS_CHOSEN.get();
    }

    /** Whether a Create seat may take her now (the seat mixin asks). */
    public static boolean mayBeSeated(EntityMaid maid) {
        return !on() || why(maid) != null;
    }

    /** Why a seat may take her now; null when it may not. */
    @Nullable
    static String why(EntityMaid maid) {
        if (CHOOSING.contains(maid)) return OWN;
        Entity holder = maid.isLeashed() ? maid.getLeashHolder() : null;
        if (holder != null && maid.getOwnerUUID() != null && holder.getUUID().equals(maid.getOwnerUUID())) return MASTER;
        LivingEntity owner = maid.getOwner();
        if (owner != null && C.onContraption(owner) && maid.distanceToSqr(owner) <= FOLLOW_RANGE * FOLLOW_RANGE) return FOLLOW;
        return null;
    }

    /** Runs {@code sit} (Create's own way of seating her) as her own choice. For a later take_seat; the self-test uses it. */
    public static void choosing(EntityMaid maid, Runnable sit) {
        CHOOSING.add(maid);
        try {
            sit.run();
        } finally {
            CHOOSING.remove(maid);
        }
    }

    /** How she got on, as marked; "" for none. */
    public static String how(EntityMaid maid) {
        return maid.getPersistentData().getString(KEY);
    }

    /** NeoForge's mount event: marks how she got onto a Create seat, and forgets it when she gets off. */
    public static void onMount(EntityMountEvent e) {
        if (!SeatSupport.active() || !(e.getEntityMounting() instanceof EntityMaid maid) || maid.level().isClientSide()) return;
        if (e.isMounting()) {
            if (!C.isSeat(e.getEntityBeingMounted())) return;
            // a reload puts her back on with her mark still there (and her master perhaps not loaded yet): keep it
            if (!maid.getPersistentData().contains(KEY)) {
                String why = why(maid);
                maid.getPersistentData().putString(KEY, why == null ? STEPPED : why);
            }
        } else if (e.isDismounting() && C.isSeat(e.getEntityBeingMounted())) {
            maid.getPersistentData().remove(KEY);
        }
    }

    /**
     * Every tick, from her errand engine (before it looks at her sitting: Create's seat puts her in the sitting pose, which
     * would end her errand as her master's order): off a seat she didn't choose, or the one she took to follow her master
     * once he's left it. Not while it moves. Returns whether she got up.
     */
    public static boolean keep(EntityMaid maid) {
        if (!maid.isPassenger() || !on()) return false;
        Entity v = maid.getVehicle();
        if (!C.isSeat(v)) return false;
        String how = how(maid);
        if (how.equals(OWN) || how.equals(MASTER)) return false;
        if (how.equals(FOLLOW)) {
            LivingEntity owner = maid.getOwner();
            if (owner != null && owner.getRootVehicle() == maid.getRootVehicle()) return false;
        }
        if (C.onContraption(maid) && Riding.moving(maid.getRootVehicle())) return false; // a seat block's seat never moves
        String seat = v.getName().getString();
        maid.stopRiding();
        maid.getPersistentData().remove(KEY);
        String why = how.equals(FOLLOW) ? "her master left it" : how.isEmpty() ? "she was on it from before 0.17.5" : "she didn't choose it";
        MaidBrain.LOG.info("Maid Brain: {} got up from a Create seat ({}): {}", maid.getName().getString(), seat, why);
        local.maidbrain.mind.MindTrace.seat(maid, "got up from a Create seat: " + why);
        return true;
    }

    /** Create's classes, loaded only when Create is there. */
    static final class C {
        static boolean isSeat(@Nullable Entity v) {
            return v instanceof com.simibubi.create.content.contraptions.actors.seat.SeatEntity
                    || v instanceof com.simibubi.create.content.contraptions.AbstractContraptionEntity;
        }

        static boolean onContraption(LivingEntity e) {
            return e.getRootVehicle() instanceof com.simibubi.create.content.contraptions.AbstractContraptionEntity;
        }
    }
}
