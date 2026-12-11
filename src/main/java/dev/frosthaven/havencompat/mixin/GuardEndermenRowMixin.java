package dev.frosthaven.havencompat.mixin;

import com.ldtteam.blockui.Pane;
import com.ldtteam.blockui.controls.Text;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.minecolonies.core.client.gui.modules.building.EntityListModuleWindow;
import dev.frosthaven.havencompat.guards.GuardEndermen;
import dev.frosthaven.havencompat.guards.GuardEndermenRows;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * One row of the guard mob list window: the two enderman labels (on one line: MineColonies' name box is 100 wide and
 * wraps, which cut "Enderman (Unprovoked)" to "Enderman"), and the Unprovoked switch's ON/OFF text.
 */
@Mixin(targets = "com.minecolonies.core.client.gui.modules.building.EntityListModuleWindow$1", remap = false)
public abstract class GuardEndermenRowMixin {
    @Shadow @Final EntityListModuleWindow this$0;

    @ModifyExpressionValue(method = "updateElement", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/EntityType;getDescription()Lnet/minecraft/network/chat/Component;"))
    private Component havencompat$label(Component own, @Local ResourceLocation resource) {
        return havencompat$isSplit() ? GuardEndermenRows.label(resource, own) : own;
    }

    @ModifyExpressionValue(method = "updateElement", at = @At(value = "FIELD",
            target = "Lcom/minecolonies/core/client/gui/modules/building/EntityListModuleWindow;isInverted:Z"))
    private boolean havencompat$unprovokedSwitch(boolean inverted, @Local ResourceLocation resource) {
        return havencompat$isSplit() && GuardEndermen.UNPROVOKED.equals(resource) ? false : inverted;
    }

    @Inject(method = "updateElement", at = @At("TAIL"))
    private void havencompat$fitLabel(int index, Pane row, CallbackInfo ci, @Local ResourceLocation resource) {
        if (!havencompat$isSplit()) return;
        Text name = row.findPaneOfTypeByID("resourceName", Text.class);
        if (name != null) GuardEndermenRows.fit(name, resource);   // rows are reused: other rows get the defaults back
    }

    @Unique
    private boolean havencompat$isSplit() {
        return (Object) this$0 instanceof GuardEndermenRows rows && rows.havencompat$split();
    }
}
