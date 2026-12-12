package dev.frosthaven.havencompat.mixin;

import dev.frosthaven.havencompat.spells.EquippedLookups;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Iron's curio check answered once per frame for the local player; see {@link EquippedLookups}. require = 0: another build keeps its own. */
@Pseudo
@Mixin(targets = "io.redspace.ironsspellbooks.item.curios.CurioBaseItem", remap = false)
public abstract class IronsEquippedMixin {
    @Inject(method = "isEquippedBy(Lnet/minecraft/world/entity/LivingEntity;)Z", at = @At("HEAD"), cancellable = true, require = 0)
    private void haven_compat$keptAnswer(LivingEntity entity, CallbackInfoReturnable<Boolean> cir) {
        Boolean kept = EquippedLookups.cached(this, entity);
        if (kept != null) cir.setReturnValue(kept);
    }

    @Inject(method = "isEquippedBy(Lnet/minecraft/world/entity/LivingEntity;)Z", at = @At("RETURN"), require = 0)
    private void haven_compat$keepAnswer(LivingEntity entity, CallbackInfoReturnable<Boolean> cir) {
        EquippedLookups.store(this, entity, cir.getReturnValueZ());
    }
}
