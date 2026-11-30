package dev.frosthaven.havencompat.schematics;

import com.simibubi.create.api.schematic.requirement.SchematicRequirementRegistries;
import com.simibubi.create.content.schematics.requirement.ItemRequirement;
import dev.frosthaven.havencompat.Log;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Blocks a Schematicannon skipped because they have no item of their own (Create asks for the block's item and skips
 * the block when there is none). On 2026-11-22 a printed Drilling Machine came out as its core block alone and the
 * steam engines without their shafts:
 *  - Create Ore Excavation's machine parts ({@code multiblock}, {@code io_block}, {@code kinetic_input}): the item of the
 *    Drilling Machine or Fluid Extractor places them, so they cost nothing here; the core block is charged as before.
 *    They stand only next to the rest of the machine, so a part printed alone falls away and drops nothing.
 *  - Create's powered shaft (a shaft a steam engine has taken over): charged as a shaft; it turns back into a shaft
 *    without an engine and the engine takes it over again.
 *
 * A part stays only while the block it faces is a machine part, and the cannon's blocks land in the order of their
 * flight times. On 2026-11-29 a Drilling Machine printed turned 90 degrees lost its whole lower layer (9 parts, which
 * face up): one of them got a shape update before its upper part had landed, fell away, and its removal updated the
 * rest. {@link #restore} puts such parts back after the last landing.
 */
public final class PartPrints {
    private static final String[] FREE_PARTS = {"createoreexcavation:multiblock", "createoreexcavation:io_block", "createoreexcavation:kinetic_input"};
    private static final Log LOG = new Log("[part prints] ");
    private static final String PARTS_MOD = "createoreexcavation";
    private static final int UPDATE_CLIENTS_NO_SHAPES = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    /** A Drilling Machine's farthest part is 2 steps from its core. */
    private static final int MAX_STEPS = 8;

    private PartPrints() {}

    /** The number of blocks registered (each one found in the block registry). */
    static int register() {
        int n = 0;
        for (String id : FREE_PARTS) {
            Block block = block(id);
            if (block != null) {
                SchematicRequirementRegistries.BLOCKS.register(block, (state, be) -> ItemRequirement.NONE);
                n++;
            }
        }
        Block powered = block("create:powered_shaft");
        Block shaft = block("create:shaft");
        if (powered != null && shaft != null && shaft.asItem() != Items.AIR) {
            SchematicRequirementRegistries.BLOCKS.register(powered,
                    (state, be) -> new ItemRequirement(ItemRequirement.ItemUseType.CONSUME, shaft.asItem()));
            n++;
        }
        return n;
    }

    /** The machine parts of a loaded schematic by world position; null when it has none. */
    public static Map<BlockPos, BlockState> parts(Level schematic) {
        if (!(schematic instanceof net.createmod.catnip.levelWrappers.SchematicLevel loaded)) {
            return null;
        }
        Map<BlockPos, BlockState> parts = new HashMap<>();
        for (BlockPos relative : loaded.getAllPositions()) {
            BlockPos pos = relative.offset(loaded.anchor);
            BlockState state = loaded.getBlockState(pos);
            if (isPart(state)) {
                parts.put(pos.immutable(), state);
            }
        }
        return parts.isEmpty() ? null : parts;
    }

    /**
     * Places every listed part whose cell is air now and whose machine core stands in the world, all without shape
     * updates, so each part finds the block it faces when the next update comes.
     */
    public static void restore(Level level, BlockPos cannon, Map<BlockPos, BlockState> parts) {
        int restored = 0;
        for (Map.Entry<BlockPos, BlockState> part : parts.entrySet()) {
            BlockPos pos = part.getKey();
            if (level.isLoaded(pos) && level.getBlockState(pos).isAir() && coreStands(level, parts, pos)
                    && level.setBlock(pos, part.getValue(), UPDATE_CLIENTS_NO_SHAPES)) {
                restored++;
            }
        }
        if (restored > 0) {
            LOG.info("the Schematicannon at {} put back {} of {} machine parts that fell away during its print",
                    cannon.toShortString(), restored, parts.size());
        }
    }

    /** Follows the parts' facings to the first block that is no listed part: the machine's core, if it is there. */
    private static boolean coreStands(Level level, Map<BlockPos, BlockState> parts, BlockPos pos) {
        for (int step = 0; step < MAX_STEPS; step++) {
            BlockState part = parts.get(pos);
            if (part == null) {
                BlockState core = level.getBlockState(pos);
                return !isPart(core) && PARTS_MOD.equals(BuiltInRegistries.BLOCK.getKey(core.getBlock()).getNamespace());
            }
            Property<?> facing = part.getBlock().getStateDefinition().getProperty("facing");
            if (facing == null || !(part.getValue(facing) instanceof Direction parent)) {
                return false;
            }
            pos = pos.relative(parent);
        }
        return false;
    }

    private static boolean isPart(BlockState state) {
        return List.of(FREE_PARTS).contains(BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString());
    }

    private static Block block(String id) {
        Block block = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id));
        return block == Blocks.AIR ? null : block;
    }
}
