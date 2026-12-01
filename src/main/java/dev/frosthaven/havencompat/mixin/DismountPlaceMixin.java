package dev.frosthaven.havencompat.mixin;

import dev.frosthaven.havencompat.contraptions.RiderPlace;
import net.createmod.catnip.math.VecHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Create's move of a player to a left seat's place is skipped when that place is across a portal; see {@link RiderPlace#skipDismountMove}. */
@Mixin(targets = "com.simibubi.create.content.contraptions.ContraptionHandler", remap = false)
public abstract class DismountPlaceMixin {
    @Inject(method = "entitiesWhoJustDismountedGetSentToTheRightLocation", at = @At("HEAD"), cancellable = true)
    private static void havenCompat$skipFarPlace(LivingEntity entity, Level world, CallbackInfo ci) {
        if (!world.isClientSide) return;
        CompoundTag data = entity.getPersistentData();
        if (!data.contains("ContraptionDismountLocation")) return;
        if (RiderPlace.skipDismountMove(entity, VecHelper.readNBT(data.getList("ContraptionDismountLocation", 6)))) {
            data.remove("ContraptionDismountLocation");
            ci.cancel();
        }
    }
}
