package dev.frosthaven.havencompat.mixin;

import dev.engine_room.flywheel.impl.visualization.storage.BlockEntityStorage;
import dev.frosthaven.havencompat.createdistance.CreateFrameVisuals;
import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Client: the list a storage's frame plan runs {@code beginFrame} on (Flywheel 1.0.6 {@code Storage.lambda$framePlan$1},
 * the supplier of {@code simpleDynamicVisuals}); for block entities it leaves out visuals beyond the Create animation
 * distance, see {@link CreateFrameVisuals}.
 */
@Mixin(targets = "dev.engine_room.flywheel.impl.visualization.storage.Storage", remap = false)
public abstract class FlywheelFrameVisualsMixin {
    @Inject(method = "lambda$framePlan$1()Ljava/util/List;", at = @At("RETURN"), cancellable = true, require = 0)
    private void haven_compat$nearVisuals(CallbackInfoReturnable<List<?>> cir) {
        if ((Object) this instanceof BlockEntityStorage) cir.setReturnValue(CreateFrameVisuals.filter(cir.getReturnValue()));
    }
}
