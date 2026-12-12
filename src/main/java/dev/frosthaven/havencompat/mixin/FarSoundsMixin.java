package dev.frosthaven.havencompat.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.audio.Listener;
import dev.frosthaven.havencompat.sounds.FarSounds;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A sound the listener cannot hear is not started; see {@link FarSounds}. Before the volume, listeners and channel. */
@Mixin(SoundEngine.class)
public abstract class FarSoundsMixin {
    @Shadow @Final private Listener listener;

    @Inject(method = "play(Lnet/minecraft/client/resources/sounds/SoundInstance;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/sounds/SoundEngine;calculateVolume(FLnet/minecraft/sounds/SoundSource;)F"),
            cancellable = true, require = 0)
    private void haven_compat$farSound(SoundInstance instance, CallbackInfo ci, @Local Sound sound) {
        if (FarSounds.skip(instance, sound, this.listener.getTransform().position())) ci.cancel();
    }
}
