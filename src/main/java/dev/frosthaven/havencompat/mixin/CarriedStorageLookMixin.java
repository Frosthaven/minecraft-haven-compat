package dev.frosthaven.havencompat.mixin;

import com.simibubi.create.content.contraptions.Contraption;
import dev.frosthaven.havencompat.contraptions.CarriedStorageLook;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The storage a contraption's new copy holds is applied to its block entities when they are built; see {@link CarriedStorageLook}. */
@Mixin(value = Contraption.class, remap = false)
public abstract class CarriedStorageLookMixin {
    @Unique private boolean havenCompat$storageShown;

    @Inject(method = "getOrCreateClientContraptionLazy", at = @At("RETURN"))
    private void havenCompat$showAtFirstDraw(CallbackInfoReturnable<?> cir) {
        if (this.havenCompat$storageShown || cir.getReturnValue() == null) return;
        this.havenCompat$storageShown = true;
        CarriedStorageLook.show((Contraption) (Object) this);
    }

    @Inject(method = "resetClientContraption", at = @At("TAIL"))
    private void havenCompat$showAfterRebuild(CallbackInfo ci) {
        if (this.havenCompat$storageShown) CarriedStorageLook.show((Contraption) (Object) this);
    }
}
