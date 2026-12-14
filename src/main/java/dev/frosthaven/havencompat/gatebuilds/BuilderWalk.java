package dev.frosthaven.havencompat.gatebuilds;

import dev.frosthaven.havencompat.Log;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;

/**
 * MineColonies 1.1.1368's builder checks its distance to its stand position (`workFrom`) only once its navigation is done
 * (`EntityNavigationUtils.walkToPos`). A path whose last steps the builder cannot take (measured 2026-12-13 on the stock
 * Medieval Oak gatehouse: the builder on the hut's ladder, its stand position a 1-high gap between two oak slabs, path
 * status IN_PROGRESS_FOLLOWING for good) never ends, so the builder hung there 2.4 blocks from its stand position and the
 * upgrade never finished. Now a builder that has come no closer (by {@link #GAIN}) to one stand position for {@link #STILL_CALLS} walk calls
 * counts as arrived when it is within MineColonies' own walk distance of that position (4 blocks) or within its reach rule
 * of the next block (5 blocks across).
 */
public final class BuilderWalk {
    private static final Log LOG = new Log("[builder walk] ");
    /** walk calls without a move (the builder's AI calls it about every 5 ticks: about 25 s) */
    static final int STILL_CALLS = 100;
    private static final double NEAR_STAND = 4.0, REACH = 5.0;
    /** a walk that gets this much closer to its stand position counts as progress (a builder on a ladder bobs up and down) */
    private static final double GAIN = 0.5;
    private static final Map<Object, State> STATES = new WeakHashMap<>();

    private static final class State {
        BlockPos stand, target;
        double best;
        int still;
    }

    private BuilderWalk() {}

    /** true: the builder has stood still on its walk to {@code workFrom} long enough, near enough, to place from where it is */
    public static boolean stuckButNear(Object ai, Entity worker, BlockPos workFrom, BlockPos target) {
        if (workFrom == null || worker == null) {
            STATES.remove(ai);
            return false;
        }
        State s = STATES.computeIfAbsent(ai, k -> new State());
        double ds = Math.sqrt(worker.distanceToSqr(workFrom.getX() + 0.5, workFrom.getY(), workFrom.getZ() + 0.5));
        if (!workFrom.equals(s.stand) || !target.equals(s.target) || ds < s.best - GAIN) {
            s.stand = workFrom; s.target = target; s.best = ds; s.still = 0;
            return false;
        }
        if (++s.still < STILL_CALLS) return false;
        BlockPos at = worker.blockPosition();
        double dx = worker.getX() - (target.getX() + 0.5), dz = worker.getZ() - (target.getZ() + 0.5);
        if (ds > NEAR_STAND && Math.sqrt(dx * dx + dz * dz) > REACH) return false;
        STATES.remove(ai);
        LOG.once("near", "a builder came no closer at {} for {} walk calls, {} blocks from its stand position {}; it works from there (next block {})",
            at.toShortString(), STILL_CALLS, String.format("%.1f", ds), workFrom.toShortString(), target.toShortString());
        return true;
    }
}
