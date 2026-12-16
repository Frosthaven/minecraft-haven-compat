package dev.frosthaven.havencompat.citizenwalk;

import com.minecolonies.core.entity.pathfinding.MNode;
import com.minecolonies.core.entity.pathfinding.world.CachingBlockLookup;
import dev.frosthaven.havencompat.Log;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * MineColonies 1.1.1368's path job refuses a jump of 1.3 blocks or more (`AbstractPathJob.handleTargetNotPassable`:
 * the top of the target block against the floor of the node it jumps from). A jump makes a corner node one block above
 * the node it jumps from; the corner then explores all four sides at its own height, and `getGroundHeight` takes any
 * side whose floor is at that height without the jump check: the corner's own floor is air. So one legal jump from a
 * node lets the path also jump to the other sides. From a bottom slab (floor y - 0.5) onto a top slab or a full block
 * (floor y + 1.0) that is 1.5 blocks, more than a jump (1.25): the citizen jumps against it for good (the guard tower,
 * 2026-12-16). Here a side move from such a corner is measured from the floor of the node below the corner, with the same
 * limit and the same stair exception as MineColonies' own check.
 */
public final class StepHeight {
    private static final Log LOG = new Log("[citizen steps] ");
    /** MineColonies' own limit in handleTargetNotPassable */
    static final double MAX_STEP = 1.3;

    private StepHeight() {}

    /** true: a move from {@code node} to the node at x, y, z (standing at y) is a jump MineColonies' own check refuses */
    public static boolean tooHigh(MNode node, int x, int y, int z, CachingBlockLookup blocks, LevelReader world, String route) {
        if (node == null || !node.isCornerNode()) return false;
        MNode from = node.parent;
        if (from == null || from.x != node.x || from.z != node.z || from.y >= node.y) return false;
        if (x == node.x && z == node.z || y != node.y || from.isLadder() || from.isSwimming()) return false;
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        double fromFloor = floor(from.x, from.y, from.z, blocks, world, at);
        double toFloor = floor(x, y, z, blocks, world, at);
        if (Double.isNaN(fromFloor) || Double.isNaN(toFloor) || toFloor - fromFloor < MAX_STEP) return false;
        BlockState under = blocks.getBlockState(x, y - 1, z);
        if (under.is(BlockTags.STAIRS) && under.getValue(StairBlock.HALF) == Half.BOTTOM
            && under.getValue(StairBlock.FACING) == Direction.getNearest(x - from.x, 0, z - from.z)) return false;
        LOG.once(route, "refused a {} block jump from {} {} {} to {} {} {} ({}; MineColonies' limit is {})",
            String.format("%.2f", toFloor - fromFloor), from.x, from.y, from.z, x, y, z, route, MAX_STEP);
        return true;
    }

    /** the height a mob stands at in the node x, y, z: a thin block in it (a carpet), else the top of the block under it */
    private static double floor(int x, int y, int z, CachingBlockLookup blocks, LevelReader world, BlockPos.MutableBlockPos at) {
        VoxelShape in = blocks.getBlockState(x, y, z).getCollisionShape(world, at.set(x, y, z));
        if (!in.isEmpty() && in.max(Direction.Axis.Y) <= 0.1) return y + in.max(Direction.Axis.Y);
        VoxelShape under = blocks.getBlockState(x, y - 1, z).getCollisionShape(world, at.set(x, y - 1, z));
        return under.isEmpty() ? Double.NaN : y - 1 + under.max(Direction.Axis.Y);
    }
}
