package dev.frosthaven.havencompat.mixin;

import java.util.Set;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerPlayerConnection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/** {@code ChunkMap.TrackedEntity}: who sees the entity, and vanilla's remove for one of them. */
@Mixin(targets = "net.minecraft.server.level.ChunkMap$TrackedEntity")
public interface TrackedEntityAccess {
    @Accessor("seenBy")
    Set<ServerPlayerConnection> haven_compat$seenBy();

    @Invoker("removePlayer")
    void haven_compat$removePlayer(ServerPlayer player);
}
