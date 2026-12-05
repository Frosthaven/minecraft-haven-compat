package dev.frosthaven.havencompat.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.frosthaven.havencompat.contraptions.RiderView;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The game's "terrain section at its feet is built" test does not hide a contraption's rider ({@link RiderView}). */
@Mixin(LevelRenderer.class)
public abstract class RiderViewMixin {
    @WrapOperation(method = "renderLevel", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/LevelRenderer;isSectionCompiled(Lnet/minecraft/core/BlockPos;)Z"))
    private boolean haven_compat$riderBuilt(LevelRenderer self, BlockPos pos, Operation<Boolean> original, @Local Entity entity) {
        return RiderView.rides(entity) || original.call(self, pos);
    }
}
