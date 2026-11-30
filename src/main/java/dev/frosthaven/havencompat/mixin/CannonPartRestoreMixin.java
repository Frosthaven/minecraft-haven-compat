package dev.frosthaven.havencompat.mixin;

import com.simibubi.create.content.schematics.cannon.SchematicannonBlockEntity;
import dev.frosthaven.havencompat.schematics.PartPrints;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

/**
 * A Schematicannon puts back the machine parts that fell away during its print, once its last block has landed; see
 * {@link PartPrints#restore}. The list is taken when the print ends (the schematic is unloaded right after) and is not
 * saved: a server stop in the seconds between the end of a print and its last landing loses it.
 */
@Mixin(value = SchematicannonBlockEntity.class, remap = false)
public abstract class CannonPartRestoreMixin {
    @Unique private Map<BlockPos, BlockState> haven$parts;

    @Inject(method = "finishedPrinting", at = @At("HEAD"))
    private void haven$keepParts(CallbackInfo ci) {
        SchematicannonBlockEntity cannon = (SchematicannonBlockEntity) (Object) this;
        haven$parts = PartPrints.parts(((SchematicPrinterAccessor) cannon.printer).haven$blockReader());
    }

    @Inject(method = "tickFlyingBlocks", at = @At("RETURN"))
    private void haven$restoreParts(CallbackInfo ci) {
        SchematicannonBlockEntity cannon = (SchematicannonBlockEntity) (Object) this;
        if (haven$parts != null && cannon.flyingBlocks.isEmpty() && cannon.getLevel() != null && !cannon.getLevel().isClientSide) {
            PartPrints.restore(cannon.getLevel(), cannon.getBlockPos(), haven$parts);
            haven$parts = null;
        }
    }
}
