package dev.frosthaven.havencompat.mixin;

import com.ldtteam.blockui.controls.Tooltip;
import com.ldtteam.structurize.blueprints.v1.Blueprint;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.frosthaven.havencompat.styles.PackOverlays;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The Build Tool's hover on a blueprint button gets a "Haven addition" line when the blueprint comes from our overlay. */
@Mixin(targets = "com.ldtteam.structurize.client.gui.WindowExtendedBuildTool", remap = false)
public abstract class StyleHoverMixin {
    @WrapOperation(method = "handleBlueprint", at = @At(value = "INVOKE",
            target = "Lcom/ldtteam/blockui/controls/Tooltip;setText(Ljava/util/List;)V"))
    private void havencompat$havenLine(Tooltip tip, List<MutableComponent> lines, Operation<Void> original,
                                       @Local(ordinal = 0) Blueprint first) {
        if (first != null && PackOverlays.isOurs(first.getPackName(), first.getFileName())) {
            MutableComponent line = Component.translatable("haven_compat.styles.haven_addition").withStyle(ChatFormatting.GOLD);
            if (!lines.contains(line)) lines.add(line);   // a locked blueprint sets the same list twice
        }
        original.call(tip, lines);
    }
}
