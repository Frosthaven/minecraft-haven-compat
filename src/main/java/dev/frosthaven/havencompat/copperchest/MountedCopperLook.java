package dev.frosthaven.havencompat.copperchest;

import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.contraptions.Contraption;
import dev.frosthaven.havencompat.Log;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;

/**
 * Server side. The copper look ({@link CopperLook}) of a Sophisticated Storage chest that a Create contraption carries:
 * read and set, for {@code oxidation/ContraptionAging}.
 * <p>
 * A carried chest is no block entity. Its look sits in three places: the storage item of its mounted storage
 * (Sophisticated Storage Create Integration's {@code MountedSophisticatedStorage}: the chest as an item, its wood type a
 * component; this one is written back into the chest when the contraption is taken apart, and it is what players' games
 * are sent while it rides), the tag Create sends with a new copy of the contraption ({@code Contraption.updateTags}, key
 * {@code woodType}), and the block's saved tag when it has one. All three are set; both halves of a double chest
 * change together. Reflection only: neither mod is a compile dependency, and a failure is logged once and the chests
 * stay as they are.
 */
public final class MountedCopperLook {
    private static final Log LOG = new Log("[copper look] ");
    private static final String MOUNTED = "net.p3pp3rf1y.sophisticatedstoragecreateintegration.storage.MountedSophisticatedStorage";
    private static Class<?> mounted;
    private static Method getStack, setStack, getWood, setWood, getHolder, renderAfterSync, sendUpdate;
    private static Field updateTags;
    private static boolean broken, looked;

    private MountedCopperLook() {}

    /** Every unwaxed copper look chest of the contraption: local position -> stage (0 new .. 3 oxidized). */
    public static Map<BlockPos, Integer> stages(AbstractContraptionEntity e) {
        Map<BlockPos, Integer> out = new HashMap<>();
        Contraption c = e.getContraption();
        if (c == null || broken) return out;
        for (var en : c.getBlocks().entrySet()) {
            CompoundTag tag = en.getValue().nbt();
            int stage = tag != null && tag.contains("woodType") ? CopperLook.agingStage(tag.getString("woodType")) : -1;
            if (stage >= 0) out.put(en.getKey(), stage);
        }
        if (look()) {
            try {
                for (var en : c.getStorage().getAllItemStorages().entrySet()) {
                    if (!mounted.isInstance(en.getValue())) continue;
                    Optional<?> wood = (Optional<?>) getWood.invoke(null, getStack.invoke(en.getValue()));
                    int stage = wood.isPresent() ? CopperLook.agingStage((WoodType) wood.get()) : -1;
                    if (stage >= 0) out.put(en.getKey(), stage); else out.remove(en.getKey());
                }
            } catch (ReflectiveOperationException | RuntimeException ex) { fail(ex); }
        }
        return out;
    }

    /** The other half of a double chest at a local position, or null. */
    public static BlockPos otherHalf(Contraption c, BlockPos pos) {
        StructureBlockInfo info = c.getBlocks().get(pos);
        if (info == null) return null;
        BlockState state = info.state();
        if (!state.hasProperty(BlockStateProperties.CHEST_TYPE) || !state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)
                || state.getValue(BlockStateProperties.CHEST_TYPE) == ChestType.SINGLE) return null;
        Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        BlockPos other = pos.relative(state.getValue(BlockStateProperties.CHEST_TYPE) == ChestType.LEFT ? facing.getClockWise() : facing.getCounterClockWise());
        return c.getBlocks().containsKey(other) ? other : null;
    }

    /** Gives the chest at a local position of this contraption entity the unwaxed look of a stage. */
    @SuppressWarnings("unchecked")
    public static void set(AbstractContraptionEntity e, BlockPos pos, int stage) {
        Contraption c = e.getContraption();
        if (c == null) return;
        String name = CopperLook.lookName(stage);
        WoodType type = CopperLook.look(stage);
        if (name == null || type == null) return;
        StructureBlockInfo info = c.getBlocks().get(pos);
        if (info != null && info.nbt() != null && info.nbt().contains("woodType")) {
            CompoundTag tag = info.nbt().copy();
            tag.putString("woodType", name);
            e.setBlock(pos, new StructureBlockInfo(info.pos(), info.state(), tag));
        }
        if (!look()) return;
        try {
            CompoundTag sent = ((Map<BlockPos, CompoundTag>) updateTags.get(c)).get(pos);
            if (sent != null && sent.contains("woodType")) sent.putString("woodType", name);
            Object storage = c.getStorage().getAllItemStorages().get(pos);
            if (storage == null || !mounted.isInstance(storage)) return;
            ItemStack stack = (ItemStack) getStack.invoke(storage);
            setWood.invoke(null, stack, type);
            try {
                setStack.invoke(storage, stack);   // marks the storage for Create's sync to players
                Object holder = getHolder.invoke(storage);
                renderAfterSync.invoke(holder);
                sendUpdate.invoke(holder);
            } catch (java.lang.reflect.InvocationTargetException ex) {
                /* the look is set; only the push to players failed (a storage that has not ticked on its contraption yet).
                   Create's own storage sync and the next copy of the contraption carry it */
                LOG.once("push", "a carried chest's new copper look could not be sent at once ({}); it follows with the next storage sync", String.valueOf(ex.getCause()));
            }
        } catch (ReflectiveOperationException | RuntimeException ex) { fail(ex); }
    }

    private static boolean look() {
        if (looked) return mounted != null && !broken;
        looked = true;
        try {
            Class<?> m = Class.forName(MOUNTED);
            Class<?> base = Class.forName("net.p3pp3rf1y.sophisticatedcore.compat.create.MountedStorageBase");
            Class<?> item = Class.forName("net.p3pp3rf1y.sophisticatedstorage.item.WoodStorageBlockItem");
            getStack = base.getMethod("getStorageStack");
            setStack = m.getMethod("setStorageStack", ItemStack.class);
            getWood = item.getMethod("getWoodType", Class.forName("net.neoforged.neoforge.common.extensions.IDataComponentHolderExtension"));
            setWood = item.getMethod("setWoodType", ItemStack.class, WoodType.class);
            getHolder = m.getMethod("getStorageHolder");
            Class<?> holder = getHolder.getReturnType();
            renderAfterSync = holder.getMethod("updateClientBlockRenderAfterNextSync");
            sendUpdate = holder.getMethod("sendStorageUpdatePayload");
            updateTags = Contraption.class.getDeclaredField("updateTags");
            updateTags.setAccessible(true);
            mounted = m;
        } catch (ClassNotFoundException ex) {
            /* no Sophisticated Storage Create Integration: carried chests have no mounted storage of that kind */
        } catch (ReflectiveOperationException | LinkageError ex) { fail(ex); }
        return mounted != null && !broken;
    }

    private static void fail(Throwable ex) {
        broken = true;
        LOG.error("mounted", "Sophisticated Storage's mounted chest changed: copper look chests on contraptions do not age", ex);
    }
}
