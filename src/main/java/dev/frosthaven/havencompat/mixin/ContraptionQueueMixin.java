package dev.frosthaven.havencompat.mixin;

import com.simibubi.create.content.contraptions.ContraptionHandler;
import dev.frosthaven.havencompat.leaks.ContraptionQueues;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Client: contraptions that join a client level Create never ticks must not stay in its queue; see {@link ContraptionQueues}. */
@Mixin(value = ContraptionHandler.class, remap = false)
public abstract class ContraptionQueueMixin {
    @Inject(method = "addSpawnedContraptionsToCollisionList", at = @At("HEAD"), cancellable = true)
    private static void haven_compat$weakOffLevel(Entity entity, Level world, CallbackInfo ci) {
        if (ContraptionQueues.offLevel(entity, world)) ci.cancel();
    }
}
