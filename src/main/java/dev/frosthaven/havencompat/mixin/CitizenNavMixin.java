package dev.frosthaven.havencompat.mixin;

import com.minecolonies.api.entity.pathfinding.IStuckHandler;
import com.minecolonies.core.entity.pathfinding.navigation.MinecoloniesAdvancedPathNavigate;
import com.minecolonies.core.entity.pathfinding.navigation.PathingStuckHandler;
import dev.frosthaven.havencompat.citizenwalk.HopWatch;
import dev.frosthaven.havencompat.citizenwalk.LadderClimb;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** MinecoloniesAdvancedPathNavigate: climbs that finish ({@link LadderClimb}) and the hop net ({@link HopWatch}). */
@Mixin(targets = "com.minecolonies.core.entity.pathfinding.navigation.MinecoloniesAdvancedPathNavigate", remap = false)
public abstract class CitizenNavMixin {
    @Shadow private IStuckHandler<MinecoloniesAdvancedPathNavigate> stuckHandler;
    @Shadow private boolean doLadderMovement() { throw new AssertionError(); }
    @Unique private final HopWatch havenCompat$hops = new HopWatch();

    @Inject(method = "handleLadders", at = @At("HEAD"), cancellable = true, require = 1)
    private void havenCompat$climb(CallbackInfoReturnable<Boolean> cir) {
        PathNavigation nav = (PathNavigation) (Object) this;
        Mob mob = ((MinecoloniesAdvancedPathNavigate) (Object) this).getOurEntity();
        if (LadderClimb.before(nav.getPath(), mob) == LadderClimb.Step.CLIMB) cir.setReturnValue(doLadderMovement());
    }

    @Inject(method = "tick", at = @At("HEAD"), require = 1)
    private void havenCompat$hops(CallbackInfo ci) {
        var self = (MinecoloniesAdvancedPathNavigate) (Object) this;
        Mob mob = self.getOurEntity();
        switch (havenCompat$hops.tick(mob, self.getPath(), mob.level().getGameTime())) {
            case REPLAN -> self.recalc();
            case STUCK_STEP -> {
                if (stuckHandler instanceof PathingStuckHandler<?> h) {
                    var steps = (StuckStepAccessor) h;
                    if (steps.havenCompat$stuckLevel() < 1) steps.havenCompat$setStuckLevel(1);
                    steps.havenCompat$setDelay(0);
                    steps.havenCompat$tryUnstuck(self);
                } else self.recalc();
            }
            case NONE -> {}
        }
    }
}
