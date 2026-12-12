package dev.frosthaven.havencompat.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.frosthaven.havencompat.deployers.HeldItemDistance;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A far placed deployer's held item is not drawn; see {@link HeldItemDistance}. require = 0: another Create keeps its own. */
@Pseudo
@Mixin(targets = "com.simibubi.create.content.kinetics.deployer.DeployerRenderer", remap = false)
public abstract class DeployerItemDistanceMixin {
    @Inject(method = "renderItem(Lcom/simibubi/create/content/kinetics/deployer/DeployerBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void haven_compat$farItem(@Coerce BlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer, int light, int overlay, CallbackInfo ci) {
        if (HeldItemDistance.skip(be)) ci.cancel();
    }
}
