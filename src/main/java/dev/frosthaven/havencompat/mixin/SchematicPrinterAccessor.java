package dev.frosthaven.havencompat.mixin;

import com.simibubi.create.content.schematics.SchematicPrinter;
import net.createmod.catnip.levelWrappers.SchematicLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The loaded schematic of a print, for {@link dev.frosthaven.havencompat.schematics.PartPrints#parts}. */
@Mixin(value = SchematicPrinter.class, remap = false)
public interface SchematicPrinterAccessor {
    @Accessor("blockReader")
    SchematicLevel haven$blockReader();
}
