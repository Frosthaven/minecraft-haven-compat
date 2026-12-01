package dev.frosthaven.havencompat.mixin;

import dev.frosthaven.havencompat.contraptions.SeatMaps;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A Create seat list for a contraption that is not in the player's level is kept and used; see {@link SeatMaps}. */
@Mixin(targets = "com.simibubi.create.content.contraptions.sync.ContraptionSeatMappingPacket", remap = false)
public abstract class SeatMapsMixin {
    @Shadow @Final private int entityId;
    @Shadow @Final private Map<UUID, Integer> mapping;

    @Inject(method = "handle", at = @At("HEAD"), cancellable = true)
    private void havenCompat$keepSeatList(LocalPlayer player, CallbackInfo ci) {
        if (SeatMaps.take(this.entityId, this.mapping, player)) ci.cancel();
    }
}
