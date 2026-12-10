package dev.frosthaven.havencompat.mixin;

import com.ldtteam.structurize.storage.StructurePacks;
import dev.frosthaven.havencompat.styles.PackOverlays;
import java.nio.file.Path;
import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** After Structurize registers a pack, {@link PackOverlays} may register it again with our overlay merged in (in place, no copy). */
@Mixin(value = StructurePacks.class, remap = false)
public abstract class StylePacksMixin {
    @Inject(method = "discoverPackAtPath", at = @At("TAIL"))
    private static void havencompat$overlay(Path element, boolean immutable, List<String> modList, boolean clientPack, String owner, CallbackInfo ci) {
        if (PackOverlays.isMerging()) return;
        PackOverlays.afterRegister(element, modList, clientPack, owner);
    }
}
