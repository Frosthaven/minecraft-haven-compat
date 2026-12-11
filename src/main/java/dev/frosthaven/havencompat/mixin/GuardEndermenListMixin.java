package dev.frosthaven.havencompat.mixin;

import dev.frosthaven.havencompat.guards.GuardEndermen;
import java.util.Set;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** MineColonies' load of a mob list keeps only entity type ids; the Unprovoked switch's id is kept too. */
@Mixin(targets = "com.minecolonies.core.colony.buildings.modules.EntityListModule", remap = false)
public abstract class GuardEndermenListMixin {
    @Shadow @Final private Set<ResourceLocation> mobsAllowed;
    @Shadow @Final private String id;

    @Inject(method = "deserializeNBT", at = @At("HEAD"))
    private void havencompat$keepUnprovoked(HolderLookup.Provider provider, CompoundTag tag, CallbackInfo ci) {
        if (!GuardEndermen.LIST_ID.equals(id)) return;
        CompoundTag own = tag.contains(id) ? tag.getCompound(id) : tag;   // as MineColonies reads it
        ListTag list = own.getList("newmoblist", Tag.TAG_STRING);
        for (int i = 0; i < list.size(); i++) {
            if (GuardEndermen.UNPROVOKED.toString().equals(list.getString(i))) mobsAllowed.add(GuardEndermen.UNPROVOKED);
        }
    }
}
