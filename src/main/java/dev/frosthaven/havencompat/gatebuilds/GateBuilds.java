package dev.frosthaven.havencompat.gatebuilds;

import com.minecolonies.api.blocks.decorative.AbstractBlockGate;
import dev.frosthaven.havencompat.Log;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

/**
 * MineColonies 1.1.1368's builder walks to a stand position (`workFrom`, the end of a path its pathfinder chose near the
 * next block) and places only once it gets there (`EntityAIStructureBuilder.walkToConstructionSite`). The pathfinder takes
 * gate cells as doors it can pass. But a gate's top cell never opens (`AbstractBlockGate.toggleGate` only flips its hinge
 * as an "open" mark; `getCollisionShape` reads `open`), and while an upgrade builds a gate or swaps wood for iron bottom-up,
 * a column is 1 or 2 cells high (or iron under wood), so its top cell sits at body height and stays solid. When the stand
 * position was inside such a gate or behind it, the builder pushed against the gate for good, its navigation never ended,
 * and the upgrade never finished (measured 2026-12-13). Now a builder counts as arrived, and places from where it stands,
 * when its stand position is inside a gate and it stands beside that cell, or when a gate is within 2 blocks of it and it
 * is within its own reach rule of the next block (5 blocks across, as `walkToConstructionSite`).
 */
public final class GateBuilds {
    private static final Log LOG = new Log("[gate builds] ");
    private static final double REACH = 5.0, BESIDE = 2.5;

    private GateBuilds() {}

    /** true: the builder stops walking to {@code workFrom} and places {@code target} from where it stands */
    public static boolean arrived(Entity worker, BlockPos workFrom, BlockPos target) {
        if (workFrom == null || worker == null) return false;
        Level level = worker.level();
        boolean standInGate = gate(level, workFrom) || gate(level, workFrom.above());
        if (standInGate && across(worker, workFrom) <= BESIDE) {
            LOG.once("inside", "a builder's stand position {} was inside a gate; it works from {} (next block {})",
                workFrom.toShortString(), worker.blockPosition().toShortString(), target.toShortString());
            return true;
        }
        if (across(worker, target) > REACH || !gateNear(level, worker.blockPosition())) return false;
        LOG.once("near", "a builder at a gate {} works from there instead of walking on to {} (next block {})",
            worker.blockPosition().toShortString(), workFrom.toShortString(), target.toShortString());
        return true;
    }

    private static boolean gate(Level level, BlockPos p) {
        return level.getBlockState(p).getBlock() instanceof AbstractBlockGate;
    }

    private static boolean gateNear(Level level, BlockPos p) {
        for (BlockPos q : BlockPos.betweenClosed(p.offset(-2, -1, -2), p.offset(2, 2, 2))) if (gate(level, q)) return true;
        return false;
    }

    private static double across(Entity e, BlockPos p) {
        double dx = e.getX() - (p.getX() + 0.5), dz = e.getZ() - (p.getZ() + 0.5);
        return Math.sqrt(dx * dx + dz * dz);
    }
}
