package dev.frosthaven.havencompat.quarry;

import dev.frosthaven.havencompat.Log;
import net.minecraft.core.BlockPos;

/**
 * MineColonies 1.1.1368's quarrier ends its quarry when it enters the CLEAR stage and the stage result's position is at
 * or below the level's lowest block (EntityAIQuarrier.goToNextStage, meant for a shaft that reached the bottom). A stage
 * that ends with nothing to do reports Structurize's marker NULL_POS (-1, -1, -1), not a world position: in the Overworld
 * -1 is over -64 and the quarry goes on; in the Nether and the End (lowest block 0) the quarry ended at once, before any
 * dig. The marker now reads as "not at the bottom"; a real world y still ends the quarry as before.
 */
public final class QuarryStageEnd {
    private static final Log LOG = new Log("[nether quarry] ");
    private static final BlockPos NULL_POS = new BlockPos(-1, -1, -1);

    private QuarryStageEnd() {}

    /** The position the quarrier's bottom check reads: the marker becomes a y no level reaches down to. */
    public static BlockPos checked(BlockPos pos) {
        if (!NULL_POS.equals(pos)) return pos;
        LOG.once("marker", "a quarry stage ended at Structurize's NULL_POS marker: not read as the bottom of the world");
        return pos.atY(Integer.MAX_VALUE);
    }
}
