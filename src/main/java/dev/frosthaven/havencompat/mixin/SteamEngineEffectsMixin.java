package dev.frosthaven.havencompat.mixin;

import com.simibubi.create.content.kinetics.steamEngine.SteamEngineBlockEntity;
import dev.frosthaven.havencompat.steam.SteamEffects;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Client: a steam engine's jets and boiler sounds beyond the cut-off are skipped; see {@link SteamEffects}. */
@Mixin(value = SteamEngineBlockEntity.class, remap = false)
public abstract class SteamEngineEffectsMixin {
    @Inject(method = "spawnParticles", at = @At("HEAD"), cancellable = true, require = 0)
    private void haven_compat$farEngine(CallbackInfo ci) {
        if (SteamEffects.skipEngine((SteamEngineBlockEntity) (Object) this)) ci.cancel();
    }
}
