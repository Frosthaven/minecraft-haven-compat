package dev.frosthaven.havencompat.schematics;

import dev.frosthaven.havencompat.Log;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Create parts whose saved data is right only in the direction the schematic was taken in (Shane's ore excavator,
 * printed a quarter turn round on 2026-11-29: a boiler in nine pieces, a belt and the drill line running backwards).
 * Called for every placed template ({@link SavedPositions#placed}), so the data is already right in the Schematicannon's
 * own copy of the schematic.
 * <ul>
 *   <li>Fluid tanks and item vaults: only the group's controller, its lowest corner, carries the group's size, and the
 *       cell that was the lowest corner is another corner after a turn or mirror, where it claims the size into empty
 *       space. The size (and a tank's window and contents) moves to the cell that is the lowest corner now, and every
 *       cell's saved positions follow the placement.</li>
 *   <li>Rotation Speed Controller: its shaft always turns in the direction of the set value's sign along its own axis,
 *       whatever turns the cogwheel on top; every other part's direction follows from what drives it. Where the turn
 *       or mirror reverses the controller's axis the set value is negated, so the shaft keeps its direction relative
 *       to the rest of the machine.</li>
 *   <li>Every rotating part starts from rest ({@code atRest}).</li>
 *   <li>A steam engine's shaft ({@code create:powered_shaft}) keeps the offset to its engine ({@code EnginePos}), which
 *       turns with the placement. The Schematicannon prints such a shaft as a plain one (PartPrints); this is for
 *       placements that keep the data (a structure block, {@code /place template}).</li>
 * </ul>
 */
final class TurnedPrints {
    private static final Log LOG = new Log("[turned prints] ");
    private static final Set<String> GROUPS = Set.of("create:fluid_tank", "create:creative_fluid_tank", "create:item_vault");
    private static final String[] CONTROLLER_KEYS = {"Window", "Size", "Height", "Length", "TankContent"};
    private static final String SPEED_CONTROLLER = "create:rotation_speed_controller";
    private static final String POWERED_SHAFT = "create:powered_shaft";

    private TurnedPrints() {
    }

    static void placed(List<StructureTemplate.StructureBlockInfo> infos, StructurePlaceSettings settings) {
        Map<String, Map<BlockPos, CompoundTag>> cells = new HashMap<>();
        for (StructureTemplate.StructureBlockInfo info : infos) {
            CompoundTag nbt = info.nbt();
            if (nbt == null) {
                continue;
            }
            String id = nbt.getString("id");
            atRest(nbt);
            if (id.equals(SPEED_CONTROLLER)) {
                speedController(info.state(), nbt, settings);
            } else if (id.equals(POWERED_SHAFT)) {
                poweredShaft(nbt, settings);
            } else if (GROUPS.contains(id)) {
                cells.computeIfAbsent(id, k -> new HashMap<>()).put(info.pos().immutable(), nbt);
            }
        }
        cells.values().forEach(group -> groups(group, settings));
    }

    /** {@code state} is the saved state: vanilla turns the block states after this hook, so its axis is the one before the turn. */
    private static void speedController(BlockState state, CompoundTag nbt, StructurePlaceSettings settings) {
        int value = nbt.getInt("ScrollValue");
        if (value == 0 || !state.hasProperty(BlockStateProperties.HORIZONTAL_AXIS)) {
            return;
        }
        if (reverses(state.getValue(BlockStateProperties.HORIZONTAL_AXIS), settings.getRotation(), settings.getMirror())) {
            nbt.putInt("ScrollValue", -value);
            LOG.once("speed controller", "a Rotation Speed Controller's set value is negated where a turned or mirrored placement reverses its axis");
        }
    }

    /**
     * A rotating part saved while it ran carries its speed, its source's position and its network. Placed elsewhere or
     * turned, those are another machine's: with them parts stood still for good or, against a speed controller this
     * class corrected, Create broke a shaft and a cogwheel as a speed conflict. The part starts from rest and takes
     * its rotation from its new neighbours, as a block set by hand does. (The Schematicannon does this itself.)
     */
    private static void atRest(CompoundTag nbt) {
        if (!nbt.contains("Speed", net.minecraft.nbt.Tag.TAG_FLOAT) || !(nbt.contains("Network", net.minecraft.nbt.Tag.TAG_COMPOUND) || nbt.contains("Source"))) {
            return;
        }
        nbt.remove("Network");
        nbt.remove("Source");
        nbt.putFloat("Speed", 0);
    }

    /** The offset from a steam engine's shaft to its engine turns with the placement; with the saved one the shaft refuses its engine and stands still. */
    private static void poweredShaft(CompoundTag nbt, StructurePlaceSettings settings) {
        NbtUtils.readBlockPos(nbt, "EnginePos").ifPresent(offset ->
                nbt.put("EnginePos", NbtUtils.writeBlockPos(StructureTemplate.transform(offset, settings.getMirror(), settings.getRotation(), BlockPos.ZERO))));
    }

    /**
     * Whether a spin about {@code axis} reads with the other sign after the placement. A spin is kept as a speed about
     * the positive axis direction; a turn carries that direction along, and a mirror also reverses the spin itself.
     */
    static boolean reverses(Direction.Axis axis, Rotation rotation, Mirror mirror) {
        Direction positive = Direction.fromAxisAndDirection(axis, Direction.AxisDirection.POSITIVE);
        boolean negative = rotation.rotate(mirror.mirror(positive)).getAxisDirection() == Direction.AxisDirection.NEGATIVE;
        return negative != (mirror != Mirror.NONE);
    }

    private static void groups(Map<BlockPos, CompoundTag> cells, StructurePlaceSettings settings) {
        Map<BlockPos, List<BlockPos>> byController = new HashMap<>();
        cells.forEach((pos, nbt) -> {
            BlockPos controller = controller(pos, nbt, settings);
            if (controller != null) {
                byController.computeIfAbsent(controller, k -> new java.util.ArrayList<>()).add(pos);
            }
        });
        byController.forEach((controller, members) -> {
            CompoundTag from = cells.get(controller);
            if (from == null) {
                return;
            }
            BlockPos lowest = members.get(0);
            for (BlockPos member : members) {
                lowest = new BlockPos(Math.min(lowest.getX(), member.getX()), Math.min(lowest.getY(), member.getY()), Math.min(lowest.getZ(), member.getZ()));
            }
            CompoundTag to = cells.get(lowest);
            if (to == null || !members.contains(lowest)) {
                return;
            }
            if (to != from) {
                for (String key : CONTROLLER_KEYS) {
                    if (from.contains(key)) {
                        to.put(key, from.get(key));
                        from.remove(key);
                    }
                }
                LOG.once("group", "a tank or vault group placed turned or mirrored: its size moved to the corner that is the lowest now");
            }
            for (BlockPos member : members) {
                CompoundTag nbt = cells.get(member);
                nbt.put("LastKnownPos", NbtUtils.writeBlockPos(member));
                if (member.equals(lowest)) {
                    nbt.remove("Controller");
                } else {
                    nbt.put("Controller", NbtUtils.writeBlockPos(lowest));
                }
            }
        });
    }

    /** Where this cell's controller is placed: the saved offset to it, turned as the placement turns. {@code null}: unknown. */
    private static BlockPos controller(BlockPos pos, CompoundTag nbt, StructurePlaceSettings settings) {
        if (!nbt.contains("Controller")) {
            return pos;
        }
        BlockPos saved = NbtUtils.readBlockPos(nbt, "Controller").orElse(null);
        BlockPos own = NbtUtils.readBlockPos(nbt, "LastKnownPos").orElse(null);
        if (saved == null || own == null) {
            return null;
        }
        return pos.offset(StructureTemplate.transform(saved.subtract(own), settings.getMirror(), settings.getRotation(), BlockPos.ZERO));
    }
}
