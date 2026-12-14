package dev.frosthaven.havencompat.mixin;

import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The structure AI's stand position and last worked block, for {@link GateBuildWalkMixin}. */
@Mixin(targets = "com.minecolonies.core.entity.ai.workers.AbstractEntityAIStructure", remap = false)
public interface GateBuildStandAccessor {
    @Accessor("workFrom")
    BlockPos havenCompat$workFrom();

    @Accessor("workFrom")
    void havenCompat$setWorkFrom(BlockPos pos);

    @Accessor("prevBlockPosition")
    void havenCompat$setPrevBlockPosition(BlockPos pos);
}
