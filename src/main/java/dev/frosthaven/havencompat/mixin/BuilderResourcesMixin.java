package dev.frosthaven.havencompat.mixin;

import com.minecolonies.core.colony.buildings.utils.BuildingBuilderResource;
import dev.frosthaven.havencompat.builderres.BuilderResources;
import java.util.Map;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** BuildingResourcesModule: the builder's Required Resources list is saved and read back with the module (see BuilderResources). */
@Mixin(targets = "com.minecolonies.core.colony.buildings.modules.BuildingResourcesModule", remap = false)
public abstract class BuilderResourcesMixin implements BuilderResources.Access {
    @Shadow private Map<String, BuildingBuilderResource> neededResources;
    @Shadow private int currentStage;

    @Inject(method = "serializeNBT", at = @At("TAIL"))
    private void havenCompat$saveNeeded(HolderLookup.Provider provider, CompoundTag compound, CallbackInfo ci) {
        BuilderResources.save(neededResources, provider, compound);
    }

    @Inject(method = "deserializeNBT", at = @At("TAIL"))
    private void havenCompat$loadNeeded(HolderLookup.Provider provider, CompoundTag compound, CallbackInfo ci) {
        BuilderResources.load(neededResources, provider, compound);
    }

    @Override
    public void havenCompat$setCurrentStage(int stage) {
        currentStage = stage;
    }

    @Override
    public int havenCompat$currentStage() {
        return currentStage;
    }
}
