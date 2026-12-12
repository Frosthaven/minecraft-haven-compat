package dev.frosthaven.havencompat.mixin;

import dev.engine_room.flywheel.lib.visual.AbstractBlockEntityVisual;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Client: the block entity of a Flywheel block entity visual, for {@code createdistance/CreateFrameVisuals}. */
@Mixin(value = AbstractBlockEntityVisual.class, remap = false)
public interface FlywheelBlockEntityVisualAccessor {
    @Accessor("blockEntity")
    BlockEntity haven_compat$blockEntity();
}
