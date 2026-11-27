package local.maidbrain.world;

import com.github.tartaricacid.touhoulittlemaid.entity.item.EntitySit;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Getting off what she rides when her master says so (0.10.2): a boat, a minecart, a horse, a seat. Not while it moves,
 * not where she'd drop more than {@link #MAX_DROP} blocks or into lava. Off a vehicle her master drives, she stays off
 * it (TLM would otherwise put a following maid straight back on) until her master stops driving it.
 */
public final class Riding {
    public static final int MAX_DROP = 3;
    /** Moving: more than this many blocks a tick (about one block a second). */
    static final double MOVING = 0.05;
    /** The longest she keeps off a vehicle her master drives, in ticks (ten minutes). */
    static final long STAY_OFF_MAX = 12000;

    private record StayOff(Entity vehicle, long until) {}

    private static final Map<EntityMaid, StayOff> STAY_OFF = Collections.synchronizedMap(new WeakHashMap<>());

    private Riding() {}

    /** Whether she keeps off her master's vehicle for now (she was told to get off it). */
    public static boolean stayingOff(EntityMaid maid) {
        StayOff s = STAY_OFF.get(maid);
        if (s == null) return false;
        LivingEntity owner = maid.getOwner();
        if (s.vehicle().isRemoved() || maid.level().getGameTime() > s.until() || owner == null || owner.getControlledVehicle() != s.vehicle()) {
            STAY_OFF.remove(maid);
            return false;
        }
        return true;
    }

    static boolean moving(Entity e) {
        return e.getDeltaMovement().horizontalDistanceSqr() > MOVING * MOVING
                || e.position().distanceToSqr(e.xo, e.yo, e.zo) > MOVING * MOVING;
    }

    /** Gets her off, or says why not (as the tool's answer). */
    public static String getOff(EntityMaid maid) {
        Entity v = maid.getVehicle();
        if (v == null) return "You're not riding anything.";
        String name = v.getName().getString();
        if (v instanceof EntitySit) {
            maid.stopRiding();
            return "You got up.";
        }
        if (moving(v) || moving(maid.getRootVehicle())) return "The " + name + " is moving; you stay on until it stops.";
        Level level = maid.level();
        Vec3 at = v.getDismountLocationForPassenger(maid);
        BlockPos p = BlockPos.containing(at);
        int drop = 0;
        for (; drop <= MAX_DROP + 1; drop++) {
            BlockPos q = p.below(drop);
            if (level.getFluidState(q).is(FluidTags.LAVA)) return "There's lava where you'd get off; you stay on the " + name + ".";
            if (!level.getFluidState(q).isEmpty() || !level.getBlockState(q).getCollisionShape(level, q).isEmpty()) break;
        }
        if (drop - 1 > MAX_DROP) return "You'd drop more than " + MAX_DROP + " blocks getting off the " + name + " here; you stay on until it's lower.";
        LivingEntity owner = maid.getOwner();
        boolean masters = owner != null && owner.getControlledVehicle() == v;
        maid.stopRiding();
        if (maid.isPassenger()) return "You couldn't get off the " + name + ".";
        if (masters) {
            STAY_OFF.put(maid, new StayOff(v, level.getGameTime() + STAY_OFF_MAX));
            return "You got off the " + name + ". Your master is driving it, so you keep off it until they stop driving it (or ten minutes pass).";
        }
        return "You got off the " + name + ".";
    }
}
