package dev.frosthaven.havencompat.schematics;

import com.simibubi.create.api.schematic.requirement.SchematicRequirementRegistries;
import com.simibubi.create.content.schematics.requirement.ItemRequirement;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

import java.util.Objects;

/**
 * Easy Mob Farm farms in a Create schematic. A farm's tier is a block state ({@code tier_level}), but the mod sets it
 * again from the item that places the block ({@code MobFarmBlock.setPlacedBy} reads the stack's
 * {@code easy_mob_farm:mob_farm_data}), and a Schematicannon hands it a plain farm item: a tier 2 farm printed as the
 * lowest tier (Shane, 2026-11-30). The print now asks for a farm item of the saved tier (a higher tier costs its
 * upgrade recipe, so a plain item must not pay for it) and Create passes that same stack to {@code setPlacedBy}, so the
 * mod itself sets the right tier on the block and its block entity. No Easy Mob Farm class is linked: the component is
 * built through its codec, as the mod's recipes write it ({@code tierLevel: "tier_2"}, custom model data 2).
 */
final class FarmTiers {
    private static final ResourceLocation DATA = ResourceLocation.fromNamespaceAndPath("easy_mob_farm", "mob_farm_data");

    private FarmTiers() {
    }

    static int register() {
        DataComponentType<?> type = BuiltInRegistries.DATA_COMPONENT_TYPE.get(DATA);
        if (type == null || type.codec() == null) {
            return 0;
        }
        int n = 0;
        for (Block block : BuiltInRegistries.BLOCK) {
            if (!"easy_mob_farm".equals(BuiltInRegistries.BLOCK.getKey(block).getNamespace()) || block.asItem() == Items.AIR
                    || !(block.getStateDefinition().getProperty("tier_level") instanceof IntegerProperty tier)) {
                continue;
            }
            SchematicRequirementRegistries.BLOCKS.register(block,
                    (state, be) -> new ItemRequirement(new OfTier(stack(block, state.getValue(tier), type), type)));
            n++;
        }
        return n;
    }

    /** the farm's item at this tier, as the mod's own recipes make it */
    private static <T> ItemStack stack(Block block, int tier, DataComponentType<T> type) {
        ItemStack stack = new ItemStack(block.asItem());
        CompoundTag data = new CompoundTag();
        data.putString("tierLevel", "tier_" + tier);
        type.codec().parse(NbtOps.INSTANCE, data).result().ifPresent(value -> stack.set(type, value));
        stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(tier));
        return stack;
    }

    /** the same farm at the same tier, whatever else the item carries; an item with no tier data is the lowest tier */
    private static final class OfTier extends ItemRequirement.StackRequirement {
        private final DataComponentType<?> type;
        private final Object lowest;

        OfTier(ItemStack stack, DataComponentType<?> type) {
            super(stack, ItemRequirement.ItemUseType.CONSUME);
            this.type = type;
            this.lowest = FarmTiers.stack(Block.byItem(stack.getItem()), 0, type).get(type);
        }

        @Override
        public boolean matches(ItemStack other) {
            return ItemStack.isSameItem(stack, other) && Objects.equals(tier(other), tier(stack));
        }

        private Object tier(ItemStack of) {
            Object data = of.get(type);
            return data != null ? data : lowest;
        }
    }
}
