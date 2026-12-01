package dev.frosthaven.havencompat.mixin;

import dev.frosthaven.havencompat.contraptions.RiderPlace;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A contraption's rider the game does not tick is still put on its seat; see {@link RiderPlace#place}. */
@Mixin(ClientLevel.class)
public abstract class RiderPlaceMixin {
    @Inject(method = "tickPassenger", at = @At("HEAD"))
    private void havenCompat$placeRider(Entity mount, Entity rider, CallbackInfo ci) {
        RiderPlace.place(mount, rider);
    }
}
