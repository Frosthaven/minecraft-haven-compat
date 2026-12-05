package dev.frosthaven.havencompat.mixin;

import dev.frosthaven.havencompat.contraptions.RiderView;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Sodium's "its section is in the visible list" test does not hide a contraption's rider ({@link RiderView}). */
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.SodiumWorldRenderer", remap = false)
public abstract class RiderViewSodiumMixin {
    @Inject(method = "isEntityVisible", at = @At("HEAD"), cancellable = true, remap = false)
    private void haven_compat$riderVisible(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (RiderView.rides(entity)) {
            cir.setReturnValue(true);
        }
    }
}
