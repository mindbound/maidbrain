package local.maidbrain.doors;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.Behavior;

/** In her core activity, beside TLM's own door behaviour: {@link Doors#tick} every other tick. */
public final class DoorKeeper extends Behavior<EntityMaid> {
    /** Adds it to every maid's brain (TLM's add-on API). */
    public static final class Extra implements com.github.tartaricacid.touhoulittlemaid.api.entity.ai.IExtraMaidBrain {
        @Override
        public java.util.List<com.mojang.datafixers.util.Pair<Integer, net.minecraft.world.entity.ai.behavior.BehaviorControl<? super EntityMaid>>> getCoreBehaviors() {
            return java.util.List.of(com.mojang.datafixers.util.Pair.of(2, new DoorKeeper()));
        }
    }

    public DoorKeeper() {
        super(Map.of(), 40);
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, EntityMaid maid) {
        return Doors.on();
    }

    @Override
    protected boolean canStillUse(ServerLevel level, EntityMaid maid, long gameTime) {
        return Doors.on();
    }

    @Override
    protected void start(ServerLevel level, EntityMaid maid, long gameTime) {
        Doors.tick(level, maid);
    }

    @Override
    protected void tick(ServerLevel level, EntityMaid maid, long gameTime) {
        if ((gameTime + maid.getId()) % 2 == 0) Doors.tick(level, maid);
    }
}
