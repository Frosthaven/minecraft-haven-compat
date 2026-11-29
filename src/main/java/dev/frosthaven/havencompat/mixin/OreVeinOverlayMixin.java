package dev.frosthaven.havencompat.mixin;

import dev.frosthaven.havencompat.Log;
import journeymap.api.v2.client.IClientAPI;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Client side. Create Ore Excavation 1.6.8 draws its veins on JourneyMap (grey: found with the vein finder; yellow:
 * in the Vein Atlas the player carries) and has a toggle for them on the full map. Each time JourneyMap stops mapping
 * (a level change: here every portal crossing) the plugin empties its own lists but leaves the drawn overlays on the
 * map, then draws a new set; a vein the atlas takes over from the finder's list also keeps its grey box. The toggle
 * removes only the set in its lists, so boxes and labels of earlier sets stayed with the overlay switched off (Shane,
 * 2026-11-29). Now everything this plugin drew is removed when mapping stops and when the toggle goes off.
 * Logs "[vein overlay]" once.
 */
@Pseudo
@Mixin(targets = "com.tom.createores.jm.OreVeinsOverlay", remap = false)
public abstract class OreVeinOverlayMixin {
    private static final Log HAVEN_LOG = new Log("[vein overlay] ");
    private static final String PLUGIN = "createoreexcavation";

    @Shadow private IClientAPI api;
    @Shadow private boolean activated;

    @Inject(method = "onMappingStopped", at = @At("HEAD"))
    private void havenCompat$clearAtStop(CallbackInfo ci) {
        havenCompat$clear();
    }

    @Inject(method = "toggleOverlay", at = @At("RETURN"))
    private void havenCompat$clearWhenOff(CallbackInfo ci) {
        if (!activated) havenCompat$clear();
    }

    private void havenCompat$clear() {
        if (api == null) return;
        api.removeAll(PLUGIN);
        HAVEN_LOG.once("clear", "Create Ore Excavation's vein overlays are cleared from JourneyMap when mapping stops and when its toggle goes off");
    }
}
