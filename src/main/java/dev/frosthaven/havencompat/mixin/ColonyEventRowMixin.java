package dev.frosthaven.havencompat.mixin;

import com.ldtteam.blockui.Pane;
import com.llamalad7.mixinextras.sugar.Local;
import com.minecolonies.api.colony.colonyEvents.descriptions.IColonyEventDescription;
import dev.frosthaven.havencompat.colonyevents.EventRows;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The Town Hall's events list: each row's lines fit their boxes, a hover shows them whole, deaths name the dead first. */
@Mixin(targets = "com.minecolonies.core.client.gui.townhall.WindowInfoPage$1", remap = false)
public abstract class ColonyEventRowMixin {
    @Inject(method = "updateElement", at = @At("TAIL"))
    private void havencompat$fitRow(int index, Pane row, CallbackInfo ci, @Local IColonyEventDescription event) {
        EventRows.update(row, event);
    }
}
