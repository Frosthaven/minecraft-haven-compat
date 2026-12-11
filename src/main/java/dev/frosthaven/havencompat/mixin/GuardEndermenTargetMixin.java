package dev.frosthaven.havencompat.mixin;

import com.minecolonies.api.entity.citizen.AbstractEntityCitizen;
import dev.frosthaven.havencompat.guards.GuardEndermen;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * MineColonies' one check of "may this guard attack that mob" (melee, cavalry, ranged and druid combat, the druid's
 * potion splash, help calls): for an enderman, the building's Hostile or Unprovoked switch answers.
 */
@Mixin(targets = "com.minecolonies.core.entity.ai.workers.guard.AbstractEntityAIGuard", remap = false)
public abstract class GuardEndermenTargetMixin {
    @Inject(method = "isAttackableTarget", at = @At("HEAD"), cancellable = true)
    private static void havencompat$enderman(AbstractEntityCitizen user, LivingEntity entity, CallbackInfoReturnable<Boolean> cir) {
        Boolean answer = GuardEndermen.attack(user, entity);
        if (answer != null) cir.setReturnValue(answer);
    }
}
