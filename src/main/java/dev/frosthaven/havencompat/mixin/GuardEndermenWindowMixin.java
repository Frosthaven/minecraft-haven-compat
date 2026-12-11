package dev.frosthaven.havencompat.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.minecolonies.api.colony.buildings.modules.IEntityListModuleView;
import dev.frosthaven.havencompat.guards.GuardEndermen;
import dev.frosthaven.havencompat.guards.GuardEndermenRows;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The guard mob list window: the Unprovoked row after Enderman (Hostile); its switch reads "present = on" (the list
 * itself is inverted), so a click on ON removes the id and a click on OFF adds it.
 */
@Mixin(targets = "com.minecolonies.core.client.gui.modules.building.EntityListModuleWindow", remap = false)
public abstract class GuardEndermenWindowMixin implements GuardEndermenRows {
    @Shadow @Final private List<ResourceLocation> groupedItemList;
    @Shadow @Final private List<ResourceLocation> currentDisplayedList;
    @Shadow private String filter;
    @Unique private boolean havencompat$split;

    @Override
    public boolean havencompat$split() { return havencompat$split; }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void havencompat$addRow(IEntityListModuleView view, CallbackInfo ci) {
        havencompat$split = GuardEndermenRows.addRow(view.getId(), groupedItemList);
    }

    @ModifyExpressionValue(method = "switchClicked", at = @At(value = "FIELD",
            target = "Lcom/minecolonies/core/client/gui/modules/building/EntityListModuleWindow;isInverted:Z"))
    private boolean havencompat$unprovokedClick(boolean inverted, @Local ResourceLocation item) {
        return havencompat$split && GuardEndermen.UNPROVOKED.equals(item) ? false : inverted;
    }

    @Inject(method = "updateResources", at = @At(value = "INVOKE",
            target = "Lcom/minecolonies/core/client/gui/modules/building/EntityListModuleWindow;updateResourceList()V"))
    private void havencompat$arrange(CallbackInfo ci) {
        if (havencompat$split) GuardEndermenRows.arrange(currentDisplayedList, filter);
    }
}
