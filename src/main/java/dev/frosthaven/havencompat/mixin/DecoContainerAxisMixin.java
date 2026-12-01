package dev.frosthaven.havencompat.mixin;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * A Create Deco shipping container that runs north-south took items in only half of its blocks. Its block entity builds
 * the multiblock's inventory with Create's {@code ItemVaultBlock.getVaultBlockAxis}, which answers only for Create's own
 * Item Vault (null for a shipping container), so the list of blocks always ran along x: for a container along z, the
 * blocks beside its first two rows (half its own, half the neighbour's or air), never its far half. Seen 2026-12-01:
 * a 2x2x4 copper store full at 160 of 320 slots, the rest of the copper going on to the overflow trash can. Here the
 * axis comes from the container's own block state.
 */
@Mixin(targets = "com.github.talrey.createdeco.blocks.ShippingContainerBlock$Entity", remap = false)
public abstract class DecoContainerAxisMixin {
    @Redirect(method = "initCapability", at = @At(value = "INVOKE",
            target = "Lcom/simibubi/create/content/logistics/vault/ItemVaultBlock;getVaultBlockAxis(Lnet/minecraft/world/level/block/state/BlockState;)Lnet/minecraft/core/Direction$Axis;"))
    private Direction.Axis havenCompat$ownAxis(BlockState state) {
        return state.hasProperty(BlockStateProperties.HORIZONTAL_AXIS) ? state.getValue(BlockStateProperties.HORIZONTAL_AXIS) : null;
    }
}
