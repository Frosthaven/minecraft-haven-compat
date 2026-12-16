package dev.frosthaven.havencompat.portals;

import dev.frosthaven.havencompat.Log;
import dev.frosthaven.havencompat.mixin.ChunkMapEntitiesAccess;
import dev.frosthaven.havencompat.mixin.TrackedEntityAccess;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerPlayerConnection;
import net.minecraft.world.entity.Entity;

/**
 * Server side. A mount carried through an Immersive Portals portal under its rider is now removed from the games of the
 * other players who saw it on the near side.
 * <p>
 * Immersive Portals moves a player's vehicle with the player ({@code teleportVehicleAcrossDimensions}): a new entity in
 * the far dimension, the old one removed with its tracker dropped and no remove packet (its {@code ChunkMap} unload hook
 * skips the broadcast for an entity it is teleporting). The rider's own game moves its copy across itself. Every other
 * player who saw the mount kept the old copy in that dimension's level: drawn, frozen, in place, until they left the
 * game; when the mount came back with a new entity id, that game logged "Duplicate entity UUID" and never showed the
 * real one (see {@code entities/DuplicateEntity}). Here those players get the vanilla remove (the tracker's own
 * {@code removePlayer}, sent into the near dimension by Immersive Portals' packet redirect) before the tracker goes.
 * The rider and any player still on the mount are left to Immersive Portals.
 */
public final class VehicleCrossing {
    private static final Log LOG = new Log("[vehicle crossing] ");

    private VehicleCrossing() {}

    /** From the mixin, at the head of {@code teleportVehicleAcrossDimensions}, while the vehicle is still on the near side. */
    public static void beforeMove(Entity vehicle, Predicate<Entity> teleporting) {
        if (!(vehicle.level() instanceof ServerLevel level)) return;
        Object tracked = ((ChunkMapEntitiesAccess) level.getChunkSource().chunkMap).haven_compat$entityMap().get(vehicle.getId());
        if (!(tracked instanceof TrackedEntityAccess access)) return;
        List<ServerPlayer> others = new ArrayList<>();
        for (ServerPlayerConnection c : access.haven_compat$seenBy()) {
            ServerPlayer p = c.getPlayer();
            if (!teleporting.test(p) && p.getRootVehicle() != vehicle.getRootVehicle()) others.add(p);
        }
        if (others.isEmpty()) return;
        others.forEach(access::haven_compat$removePlayer);
        LOG.info("{} {} went through a portal under its rider: removed from {} other players' view of {}",
                vehicle.getType().toShortString(), vehicle.getName().getString(), others.size(), level.dimension().location());
    }
}
