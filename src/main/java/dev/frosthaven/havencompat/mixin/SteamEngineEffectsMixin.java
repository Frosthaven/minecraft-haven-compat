package dev.frosthaven.havencompat.mixin;

import com.simibubi.create.content.kinetics.steamEngine.SteamEngineBlockEntity;
import dev.frosthaven.havencompat.steam.SteamEffects;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.level.Level;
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

    /** test switch only: the jet particles alone */
    @WrapWithCondition(method = "spawnParticles", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;addParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V"))
    private boolean haven_compat$testJets(Level level, ParticleOptions o, double x, double y, double z, double dx, double dy, double dz) {
        return !SteamEffects.testEngineParticlesOff();
    }

    /** test switch only: the sound queueing alone */
    @WrapWithCondition(method = "spawnParticles", require = 0, at = @At(value = "INVOKE",
            target = "Lcom/simibubi/create/content/fluids/tank/BoilerData;queueSoundOnSide(Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)V"))
    private boolean haven_compat$testQueue(com.simibubi.create.content.fluids.tank.BoilerData boiler, BlockPos pos, Direction side) {
        return !SteamEffects.testEngineSoundQueueOff();
    }
}
