package dev.frosthaven.havencompat.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.frosthaven.havencompat.quarry.QuarryStageEnd;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The one getWorldPos() in EntityAIQuarrier.goToNextStage: its y is compared with getMinBuildHeight() (see QuarryStageEnd). */
@Mixin(targets = "com.minecolonies.core.entity.ai.workers.production.EntityAIQuarrier", remap = false)
public abstract class QuarryStageEndMixin {
    @ModifyExpressionValue(method = "goToNextStage", require = 1, at = @At(value = "INVOKE",
        target = "Lcom/ldtteam/structurize/placement/BlockPlacementResult;getWorldPos()Lnet/minecraft/core/BlockPos;"))
    private BlockPos havenCompat$stageEnd(BlockPos pos) {
        return QuarryStageEnd.checked(pos);
    }
}
