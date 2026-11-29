package dev.frosthaven.havencompat.mixin;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.contraptions.elevator.ElevatorColumn;
import com.simibubi.create.content.contraptions.elevator.ElevatorContactBlock;
import dev.frosthaven.havencompat.Log;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Server side. An elevator keeps the floor it was called to in its contacts' saved data ("ColumnTarget"). Create
 * 6.0.10 loses and then invents that value:
 * <ol>
 * <li>a contact saved before its first tick (a chunk loaded at the edge of the loaded area never ticks) has no column
 * yet and writes no target, so the saved one is gone;</li>
 * <li>a contact whose column has no target writes the column's unset value, 0, and the next load reads that 0 as a
 * real call.</li>
 * </ol>
 * The cabin then drives to height 0, where no floor is, and the contact it left still says "called", so its button
 * does nothing (Shane's elevator at -665, 1660, floors at 64 and -59, parked at y 2 on 2026-11-29). Here a contact
 * that has not started keeps the target it loaded, a column with no target writes none, and a column already holding
 * that invented 0 (no contact at height 0) goes back to the contact that still says "called".
 * Logs "[elevator target]".
 */
@Mixin(targets = "com.simibubi.create.content.contraptions.elevator.ElevatorContactBlockEntity", remap = false)
public abstract class ElevatorTargetMixin {
    private static final Log HAVEN_LOG = new Log("[elevator target] ");
    private static final String KEY = "ColumnTarget";

    @Shadow public ElevatorColumn.ColumnCoords columnCoords;
    @Shadow private int yTargetFromNBT;

    @Inject(method = "write", at = @At("RETURN"))
    private void havenCompat$keepTarget(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket, CallbackInfo ci) {
        if (clientPacket) return;
        if (columnCoords == null) {
            if (yTargetFromNBT != Integer.MIN_VALUE) tag.putInt(KEY, yTargetFromNBT);
            return;
        }
        ElevatorColumn column = ElevatorColumn.get(((BlockEntity) (Object) this).getLevel(), columnCoords);
        if (column != null && !column.isTargetAvailable()) tag.remove(KEY);
    }

    @Inject(method = "initialize", at = @At("RETURN"))
    private void havenCompat$repairTarget(CallbackInfo ci) {
        BlockEntity self = (BlockEntity) (Object) this;
        Level level = self.getLevel();
        if (level == null || level.isClientSide() || columnCoords == null) return;
        ElevatorColumn column = ElevatorColumn.get(level, columnCoords);
        if (column == null || !column.isTargetAvailable() || column.getTargetedYLevel() != 0) return;
        BlockPos pos = self.getBlockPos();
        if (pos.getY() == 0 || AllBlocks.ELEVATOR_CONTACT.has(level.getBlockState(column.contactAt(0)))) return;
        BlockState state = self.getBlockState();
        if (!state.hasProperty(ElevatorContactBlock.CALLING) || !state.getValue(ElevatorContactBlock.CALLING)) return;
        column.target(pos.getY());
        column.markDirty();
        HAVEN_LOG.info("the elevator column at {} held a call to height 0, where no contact is: back to the called contact at y {}",
                pos.toShortString(), pos.getY());
    }
}
