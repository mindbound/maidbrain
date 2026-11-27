package local.maidbrain.path;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;

/**
 * The game's own path type of a block ({@code WalkNodeEvaluator.getPathTypeFromState}, protected static, so called from
 * a subclass). It carries NeoForge's block and fluid hooks and every mod's mixin into it (Lithium, Steam 'n' Rails,
 * Copycats+, Create Connected, Townstead, Bookshelf in the pack), and reads only the getter it's given, so it works on a
 * copy of the world. Never instantiated.
 */
final class GameTypes extends WalkNodeEvaluator {
    private GameTypes() {}

    static PathType of(BlockGetter getter, BlockPos pos) {
        return getPathTypeFromState(getter, pos);
    }
}
