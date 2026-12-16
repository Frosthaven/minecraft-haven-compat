package dev.frosthaven.havencompat.mixin;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import net.minecraft.server.level.ChunkMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The server's entity trackers by entity id (values are {@code ChunkMap.TrackedEntity}, see {@link TrackedEntityAccess}). */
@Mixin(ChunkMap.class)
public interface ChunkMapEntitiesAccess {
    @Accessor("entityMap")
    Int2ObjectMap<?> haven_compat$entityMap();
}
