package dev.frosthaven.havencompat.mixin;

import net.minecraft.world.entity.ai.navigation.PathNavigation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/** MineColonies' PathingStuckHandler: its level, its delay and its next step, for {@link CitizenNavMixin}'s hop net. */
@Mixin(targets = "com.minecolonies.core.entity.pathfinding.navigation.PathingStuckHandler", remap = false)
public interface StuckStepAccessor {
    @Accessor("stuckLevel") int havenCompat$stuckLevel();
    @Accessor("stuckLevel") void havenCompat$setStuckLevel(int level);
    @Accessor("delayToNextUnstuckAction") void havenCompat$setDelay(int ticks);
    @Invoker("tryUnstuck") void havenCompat$tryUnstuck(PathNavigation nav);
}
