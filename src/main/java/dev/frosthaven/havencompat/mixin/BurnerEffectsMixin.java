package dev.frosthaven.havencompat.mixin;

import dev.frosthaven.havencompat.steam.SteamEffects;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Client: blaze burner flames, smoke and head animation of Create and Create Crafts &amp; Additions (the liquid burner,
 * its own copy of the code) go through {@link SteamEffects}: skipped beyond the cut-off, particles on a budget near.
 */
@Pseudo
@Mixin(targets = {"com.simibubi.create.content.processing.burner.BlazeBurnerBlockEntity",
        "com.mrh0.createaddition.blocks.liquid_blaze_burner.LiquidBlazeBurnerBlockEntity"}, remap = false)
public abstract class BurnerEffectsMixin {
    @Inject(method = "spawnParticles(Lcom/simibubi/create/content/processing/burner/BlazeBurnerBlock$HeatLevel;D)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void haven_compat$burnerParticles(CallbackInfo ci) {
        if (SteamEffects.skipBurnerParticles((BlockEntity) (Object) this)) ci.cancel();
    }

    @Inject(method = "tickAnimation()V", at = @At("HEAD"), cancellable = true, require = 0)
    private void haven_compat$burnerAnimation(CallbackInfo ci) {
        if (SteamEffects.skipBurnerAnimation((BlockEntity) (Object) this)) ci.cancel();
    }
}
