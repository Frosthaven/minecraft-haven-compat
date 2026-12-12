package dev.frosthaven.havencompat.mixin;

import com.simibubi.create.content.fluids.tank.SoundPool;
import dev.frosthaven.havencompat.steam.SteamEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Client: a boiler's pooled piston sounds (hiss and steam) beyond the cut-off are skipped, near ones share a budget; see {@link SteamEffects}. */
@Mixin(value = SoundPool.class, remap = false)
public abstract class BoilerSoundMixin {
    @Inject(method = "playAt(Lnet/minecraft/world/level/Level;J)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void haven_compat$boilerSound(Level level, long pos, CallbackInfo ci) {
        if (SteamEffects.skipBoilerSound(level, BlockPos.of(pos))) ci.cancel();
    }
}
