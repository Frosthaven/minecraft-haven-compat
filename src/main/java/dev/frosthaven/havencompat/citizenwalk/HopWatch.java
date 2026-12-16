package dev.frosthaven.havencompat.citizenwalk;

import dev.frosthaven.havencompat.Log;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;

/**
 * The net under {@link StepHeight} and {@link LadderClimb}: a MineColonies walker (citizen, guard, visitor, raider) that
 * goes up and down inside one block without coming nearer to the end of its path ({@link HopWindow}). MineColonies' own
 * stuck handler needs 40 to 100+ s for it (its timers wait for the next node to stay the same, and each new plan of a
 * hopping walker resets or delays them). After 3 s of it the walker plans again from where it stands (a tree or block
 * that came after the plan is then seen); when it hops again at the same place within 60 s, the stuck handler's next
 * step starts at once (see {@code CitizenNavMixin}). Speeds, jobs and the stuck handler's steps stay MineColonies' own.
 */
public final class HopWatch {
    private static final Log LOG = new Log("[citizen hops] ");

    public enum Act { NONE, REPLAN, STUCK_STEP }

    private final HopWindow window = new HopWindow();

    /** one navigator tick; the act to take now */
    public Act tick(Mob mob, Path path, long now) {
        Node end = path == null || path.isDone() ? null : path.getEndNode();
        if (end == null || mob.isPassenger() || mob.isInWater() || mob.isInLava()) {
            window.idle();
            return Act.NONE;
        }
        HopWindow.Act act = window.step(mob.getX(), mob.getY(), mob.getZ(), end.x, end.y, end.z, now);
        if (act == HopWindow.Act.NONE) return Act.NONE;
        LOG.once(act.name(), "{} went up and down {} blocks at {} {} {} for {} ticks without coming nearer to {} {} {}; {}",
            mob.getType().toShortString(), String.format("%.2f", window.rise()), String.format("%.2f", mob.getX()),
            String.format("%.2f", mob.getY()), String.format("%.2f", mob.getZ()), HopWindow.LIMIT, end.x, end.y, end.z,
            act == HopWindow.Act.REPLAN ? "it plans again" : "the stuck handler's next step starts now");
        return act == HopWindow.Act.REPLAN ? Act.REPLAN : Act.STUCK_STEP;
    }
}
