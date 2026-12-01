package dev.frosthaven.havencompat.mixin;

import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import dev.frosthaven.havencompat.contraptions.ContraptionSpawn;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A carriage entity is not put at a stale place of its level; see {@link ContraptionSpawn#keepPlace}. */
@Mixin(targets = "com.simibubi.create.content.trains.entity.Carriage$DimensionalCarriageEntity", remap = false)
public abstract class CarriagePlaceMixin {
    @Inject(method = "alignEntity", at = @At("HEAD"), cancellable = true)
    private void havenCompat$keepPlace(CarriageContraptionEntity entity, CallbackInfo ci) {
        if (ContraptionSpawn.keepPlace(entity)) ci.cancel();
    }
}
