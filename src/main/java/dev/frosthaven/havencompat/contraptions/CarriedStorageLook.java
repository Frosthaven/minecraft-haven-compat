package dev.frosthaven.havencompat.contraptions;

import com.simibubi.create.api.contraption.storage.SyncedMountedStorage;
import com.simibubi.create.content.contraptions.Contraption;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import dev.frosthaven.havencompat.Log;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

/**
 * A new copy of a contraption in the game drew its tanks (and other synced storage blocks) with the contents they had
 * when the contraption was assembled, until the next change on the server. Create applies the synced storage to the
 * block entities while it reads the copy ({@code MountedStorageManager.read} -> {@code afterSync}), but the block
 * entities are built later, with the first draw ({@code Contraption.getOrCreateClientContraptionLazy}), from the tag
 * saved at assembly: {@code getBlockEntityClientSide} returns nothing at the read, so nothing is applied. A train gets a
 * new copy at every portal and whenever it comes back into view: a tank emptied at a station showed full again.
 * <p>
 * Here: when the block entities are built (first draw, and Create's rebuild of them), the storage the game already
 * holds is applied again, and a tank takes its level at once.
 */
public final class CarriedStorageLook {
    private CarriedStorageLook() {}
    private static final Log LOG = new Log("[carried storage] ");

    public static void show(Contraption contraption) {
        Minecraft mc = Minecraft.getInstance();
        if (!mc.isSameThread()) { mc.execute(() -> show(contraption)); return; }
        try {
            var storage = contraption.getStorage();
            storage.getAllItemStorages().forEach((pos, s) -> { if (s instanceof SyncedMountedStorage synced) apply(contraption, pos, synced); });
            storage.getFluids().storages.forEach((pos, s) -> { if (s instanceof SyncedMountedStorage synced) apply(contraption, pos, synced); });
        } catch (Throwable t) {
            LOG.warnOnce("show", "could not show the contents of a contraption's storage: {}", t.toString());
        }
    }

    private static void apply(Contraption contraption, BlockPos pos, SyncedMountedStorage synced) {
        synced.afterSync(contraption, pos);
        // afterSync lets the level run to the new value; a new copy starts at it
        if (contraption.getBlockEntityClientSide(pos) instanceof FluidTankBlockEntity tank && tank.getFluidLevel() != null) {
            var inv = tank.getTankInventory();
            tank.getFluidLevel().startWithValue(inv.getCapacity() <= 0 ? 0 : (double) inv.getFluidAmount() / inv.getCapacity());
        }
    }
}
