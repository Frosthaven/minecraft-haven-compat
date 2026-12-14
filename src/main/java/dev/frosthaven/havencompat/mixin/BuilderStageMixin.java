package dev.frosthaven.havencompat.mixin;

import com.minecolonies.core.entity.ai.workers.AbstractEntityAIStructure;
import dev.frosthaven.havencompat.builderres.BuilderResources;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** BuildingStructureHandler.setStage: the builder hut's step follows the stage the blueprint is put at (see BuilderResources). */
@Mixin(targets = "com.minecolonies.core.entity.ai.workers.util.BuildingStructureHandler", remap = false)
public abstract class BuilderStageMixin {
    @Shadow @Final private AbstractEntityAIStructure<?, ?> structureAI;
    @Shadow private int stage;

    @Inject(method = "setStage", at = @At("RETURN"))
    private void havenCompat$step(CallbackInfo ci) {
        BuilderResources.stageSet(structureAI, stage);
    }
}
