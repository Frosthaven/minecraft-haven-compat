package dev.frosthaven.havencompat.citizenwalk;

import com.minecolonies.core.entity.pathfinding.PathPointExtended;
import com.minecolonies.core.entity.pathfinding.PathfindingUtils;
import dev.frosthaven.havencompat.Log;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;

/**
 * MineColonies 1.1.1368's ladder following (`MinecoloniesAdvancedPathNavigate.handleLadders`) on the way up a ladder or a
 * scaffold column. It counts a ladder node as reached only within 0.1 block of its height, and it hands the climb to
 * plain walking when the next node is the top one (the node after it is level with it).
 * <ul>
 * <li>Past a node: the climb aims one block above the next node, so a fast tick or a scaffold's top took the citizen past
 * the 0.1 window; it then stood on the ladder or scaffold one block above the node it still wanted, its lift pushing it
 * 0.1 up and gravity back: a 4 tick bob of 0.12 block, for good (2026-12-16, ladder and scaffold columns).</li>
 * <li>The top node: its ladder facing is the default DOWN (the path sets a facing only where the next node is higher),
 * and `followThePath` skips a DOWN node as soon as the citizen is below it (a rule meant for the way down). So the
 * citizen left the column a block too low, fell, planned again and climbed again: a 16 tick loop (a builder on his own
 * scaffold).</li>
 * <li>A stale check after its own step: when it counts a ladder node as reached on the way up, it moves on and then
 * compares the new next node with the node after the old one (read before the move: the same node), takes it for the
 * top of the climb and hands the citizen to walking for that tick. Walking aims at the node's center 1 cm away; when the
 * move control takes that aim (it skips new aims while it jumps, up to 20 ticks), the citizen turns 90 degrees along the
 * wall, its jump then holds that turn for 20 ticks, and with no push into the ladder it stops climbing and drifts
 * sideways. Under a ring of top slabs (a mine shaft's levels, every 4 blocks) its head caught the slab beside the
 * ladder: 7 to 16 s in place while it drifted back at 0.002 block a tick (colony 3's mine, 2026-12-16).</li>
 * <li>A path planned in mid-climb (a citizen's walk asks again every few seconds): the path job's first node lacks the
 * start node's ladder flag, so the first tick of the new path went to walking with the same turn.</li>
 * </ul>
 * Now a citizen above the next ladder node on the way up passes it, and within 0.1 below it too when the node after it is
 * a ladder node (MineColonies' own step, taken before its stale check), and a path planned in mid-climb on the way up
 * starts with a ladder node. In a scaffold column (any climbable but a ladder
 * block: on a ladder, walking off into the block beside the exit pushes the climber up, so MineColonies' hand-over works
 * there) a top node reached from below takes the facing of the climbable below it, and the lift goes on until the
 * citizen is level with it (then MineColonies' own steps take over).
 */
public final class LadderClimb {
    private static final Log LOG = new Log("[citizen ladders] ");
    /** MineColonies' own window around a ladder node */
    private static final double NEAR = 0.1;

    public enum Step { OWN, CLIMB }

    private LadderClimb() {}

    /** OWN: MineColonies' own ladder steps go on (maybe one node further); CLIMB: lift the citizen to the next node */
    public static Step before(Path path, Mob mob) {
        if (path == null || path.isDone()) return Step.OWN;
        startOnLadder(path, mob);
        int i = path.getNextNodeIndex();
        if (i < 1 || i >= path.getNodeCount()) return Step.OWN;
        topFacing(path, i, mob);
        topFacing(path, i + 1, mob);
        if (!(path.getNode(i) instanceof PathPointExtended next) || !(path.getNode(i - 1) instanceof PathPointExtended prev)) return Step.OWN;
        if (!next.isOnLadder() || !prev.isOnLadder() || prev.y >= next.y) return Step.OWN;
        if (Math.abs(mob.getX() - (next.x + 0.5)) >= 0.5 || Math.abs(mob.getZ() - (next.z + 0.5)) >= 0.5) return Step.OWN;
        double y = mob.getY();
        Node after = i + 1 < path.getNodeCount() ? path.getNode(i + 1) : null;
        // a ladder node after the next one: MineColonies' own advance (within NEAR) is done here, before its stale check
        double past = after instanceof PathPointExtended a && a.isOnLadder() ? -NEAR : NEAR;
        if (after != null && y > next.y + past && y < next.y + 2.0) {
            path.setNextNodeIndex(i + 1);
            LOG.once(y > next.y + NEAR ? "past" : "reached", "a climber stood {} above its next ladder node {} {} {}; it now counts as passed",
                String.format("%.2f", y - next.y), next.x, next.y, next.z);
            return before(path, mob); // the new next node too (a path planned a node low)
        }
        if (after != null && after.y == next.y && y < next.y && !onLadderBlock(next, mob)) {
            LOG.once("top", "a climber {} below the top ladder node {} {} {} climbs on to it (was handed to walking there)",
                String.format("%.2f", next.y - y), next.x, next.y, next.z);
            return Step.CLIMB;
        }
        return Step.OWN;
    }

    /** a path planned in mid-climb on the way up: MineColonies' path job (`finalizePath`) makes the first node without the
     *  start node's ladder flag, so handleLadders hands its first tick to walking; it gets the flag and facing that
     *  MineColonies gives every other ladder node (the way down stays MineColonies' own) */
    private static void startOnLadder(Path path, Mob mob) {
        if (path.getNextNodeIndex() != 0 || path.getNodeCount() < 2 || mob.onGround() || !mob.onClimbable()) return;
        if (!(path.getNode(0) instanceof PathPointExtended start) || start.isOnLadder()) return;
        if (!(path.getNode(1) instanceof PathPointExtended n) || !n.isOnLadder() || n.x != start.x || n.z != start.z || n.y <= start.y) return;
        BlockPos at = mob.blockPosition();
        if (at.getX() != start.x || at.getZ() != start.z) return;
        start.setOnLadder(true);
        PathfindingUtils.setLadderFacing(mob.level(), new BlockPos(start.x, start.y, start.z), start);
        LOG.once("start", "a path planned on a ladder at {} {} {} starts as a ladder node (was handed to walking for a tick)",
            start.x, start.y, start.z);
    }

    /** a real ladder: walking off it into the block beside the exit climbs on (a pushed ladder climber rises), so
     *  MineColonies' own hand-over works there; a scaffold column or other climbable has no such push */
    private static boolean onLadderBlock(Node n, Mob mob) {
        return mob.level().getBlockState(new BlockPos(n.x, n.y, n.z)).getBlock() instanceof LadderBlock;
    }

    /** the top node of a climb (on a ladder, reached from the ladder node below it, the node after it level) keeps the
     *  facing of the ladder below it in place of the default DOWN, so `followThePath` does not skip it while the
     *  citizen is still below it; MineColonies' own handleLadders can move on to it in the same tick, so the next node
     *  is fixed too */
    private static void topFacing(Path path, int k, Mob mob) {
        if (k < 1 || k + 1 >= path.getNodeCount()) return;
        if (!(path.getNode(k) instanceof PathPointExtended top) || !(path.getNode(k - 1) instanceof PathPointExtended below)) return;
        if (!top.isOnLadder() || top.getLadderFacing() != Direction.DOWN || !below.isOnLadder() || below.y >= top.y) return;
        if (path.getNode(k + 1).y != top.y || onLadderBlock(top, mob)) return;
        top.setLadderFacing(below.getLadderFacing() == Direction.DOWN ? Direction.UP : below.getLadderFacing());
    }
}
