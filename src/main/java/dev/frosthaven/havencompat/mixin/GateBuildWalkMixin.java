package dev.frosthaven.havencompat.mixin;

import dev.frosthaven.havencompat.gatebuilds.BuilderWalk;
import dev.frosthaven.havencompat.gatebuilds.GateBuilds;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** EntityAIStructureBuilder.walkToConstructionSite: a stand position inside a gate (GateBuilds) or a walk that stands still
 * near its end (BuilderWalk) counts as reached. */
@Mixin(targets = "com.minecolonies.core.entity.ai.workers.builder.EntityAIStructureBuilder", remap = false)
public abstract class GateBuildWalkMixin {
    @Inject(method = "walkToConstructionSite", at = @At("HEAD"), cancellable = true, require = 1)
    private void havenCompat$gateStand(BlockPos target, CallbackInfoReturnable<Boolean> cir) {
        var ai = (GateBuildStandAccessor) this;
        var worker = ((com.minecolonies.core.entity.ai.workers.AbstractEntityAIStructure<?, ?>) (Object) this).getWorker();
        BlockPos from = ai.havenCompat$workFrom();
        if (!GateBuilds.arrived(worker, from, target) && !BuilderWalk.stuckButNear(this, worker, from, target)) return;
        ai.havenCompat$setWorkFrom(null);
        ai.havenCompat$setPrevBlockPosition(target);
        worker.getNavigation().stop();
        cir.setReturnValue(true);
    }
}
