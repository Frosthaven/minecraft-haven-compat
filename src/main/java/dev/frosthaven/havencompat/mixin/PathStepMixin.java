package dev.frosthaven.havencompat.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.sugar.Local;
import com.minecolonies.core.entity.pathfinding.MNode;
import com.minecolonies.core.entity.pathfinding.pathjobs.AbstractPathJob;
import com.minecolonies.core.entity.pathfinding.world.CachingBlockLookup;
import dev.frosthaven.havencompat.citizenwalk.StepHeight;
import net.minecraft.world.level.LevelReader;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** AbstractPathJob: a side move from a jump's corner node gets MineColonies' own jump limit ({@link StepHeight}), both
 * for a new node (getGroundHeight) and for a known node that would take the corner as its new parent (updateNode in
 * exploreInDirection). No callback objects: path jobs call both very often. */
@Mixin(targets = "com.minecolonies.core.entity.pathfinding.pathjobs.AbstractPathJob", remap = false)
public abstract class PathStepMixin {
    @Shadow protected CachingBlockLookup cachedBlockLookup;
    @Shadow @Final protected LevelReader world;

    @ModifyReturnValue(method = "getGroundHeight", at = @At("RETURN"), require = 1)
    private int havenCompat$jumpLimit(int ground, @Local(argsOnly = true) MNode node, @Local(argsOnly = true, ordinal = 0) int x,
                                      @Local(argsOnly = true, ordinal = 1) int y, @Local(argsOnly = true, ordinal = 2) int z) {
        return ground == y && StepHeight.tooHigh(node, x, y, z, cachedBlockLookup, world, "new node") ? Integer.MIN_VALUE : ground;
    }

    @WrapWithCondition(method = "exploreInDirection", require = 1, at = @At(value = "INVOKE",
        target = "Lcom/minecolonies/core/entity/pathfinding/pathjobs/AbstractPathJob;updateNode(Lcom/minecolonies/core/entity/pathfinding/MNode;Lcom/minecolonies/core/entity/pathfinding/MNode;DD)V"))
    private boolean havenCompat$jumpLimitParent(AbstractPathJob job, MNode node, MNode next, double heuristic, double cost) {
        return !StepHeight.tooHigh(node, next.x, next.y, next.z, cachedBlockLookup, world, "new parent");
    }
}
