package dev.frosthaven.havencompat.mixin;

import dev.frosthaven.havencompat.portals.VehicleCrossing;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Other players' games drop the old copy of a mount carried through a portal; see {@link VehicleCrossing}. */
@Mixin(targets = "qouteall.imm_ptl.core.teleportation.ServerTeleportationManager", remap = false)
public abstract class VehicleCrossingMixin {
    @Shadow
    public abstract boolean isTeleporting(Entity entity);

    @Inject(method = "teleportVehicleAcrossDimensions", at = @At("HEAD"))
    private void haven_compat$removeForWatchers(Entity vehicle, ResourceKey<Level> to, Vec3 eye, CallbackInfoReturnable<Entity> cir) {
        VehicleCrossing.beforeMove(vehicle, this::isTeleporting);
    }
}
