package local.maidbrain.path;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import local.maidbrain.doors.Doors;
import net.minecraft.core.BlockPos;

/**
 * What a search needs to know about her, read on the main thread when the request is made, so the worker never touches
 * the maid: TLM's per-maid door, gate and climbing settings, her home area (only when the scope keeps her to it: TLM's
 * tasks, not her own walks), the doors that refused her lately (0.15.0), and her height.
 */
public record Traits(boolean openDoors, boolean openGates, boolean climb, boolean doorsOn,
                     boolean restricted, long center, float radius, LongSet refused, float height) {
    /** Her height in blocks (TLM: 0.6 wide, 1.5 tall). */
    public static final float HEIGHT = 1.5F;

    /**
     * Her traits now. {@code keepToArea}: whether her home area limits the search (TLM's tasks do, as TLM's pathfinder
     * does while she's inside it; her own walks don't, as errands don't now).
     */
    public static Traits of(EntityMaid maid, boolean keepToArea) {
        var c = maid.getConfigManager();
        boolean restricted = keepToArea && maid.hasRestriction() && maid.isWithinRestriction();
        LongSet refused = new LongOpenHashSet();
        for (BlockPos p : Doors.refusedNow(maid, maid.level().getGameTime())) refused.add(p.asLong());
        return new Traits(c.isOpenDoor(), c.isOpenFenceGate(), c.isActiveClimbing(), Doors.on(),
                restricted, maid.getRestrictCenter().asLong(), maid.getRestrictRadius(), refused, HEIGHT);
    }

    /** For tests and tools: TLM's defaults (doors, gates and climbing on), no home area. */
    public static Traits defaults() {
        return new Traits(true, true, true, Doors.on(), false, 0, -1, new LongOpenHashSet(), HEIGHT);
    }

    /** Whether her home area keeps her out of this block (TLM's rule: the distance from its centre, as a sphere). */
    boolean outside(int x, int y, int z) {
        if (!restricted || radius < 0) return false;
        long dx = x - BlockPos.getX(center), dy = y - BlockPos.getY(center), dz = z - BlockPos.getZ(center);
        return dx * dx + dy * dy + dz * dz >= (double) radius * radius;
    }
}
