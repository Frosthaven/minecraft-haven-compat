package dev.frosthaven.havencompat.entities;

import dev.frosthaven.havencompat.Log;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/**
 * Client. A spawn packet for an entity whose UUID this level already holds under another entity id: the old copy is
 * removed first, then the new one is added. The newest add from the server wins.
 * <p>
 * Vanilla's {@code EntityLookup.add} keeps the first entity with a UUID and logs "Duplicate entity UUID" for the new
 * one, which is still put in its terrain section and ticked, but not in the id map. So the server's packets for the new
 * id are dropped ("missing entity for data tracking"), the new copy is not drawn (the draw list is the id map), and the
 * old copy stays drawn where the client last saw it, still, until the player leaves the game. Every later add of that
 * entity adds one more hidden copy. Shane's own game, 2026-11-27 and -28: 402 such lines for one drekki, the L&S
 * Courier Line's conductor, in the Nether level that Immersive Portals keeps loaded beside the Overworld.
 * <p>
 * Same level only: Immersive Portals keeps one client level per dimension, and the same UUID in two of them is a normal
 * state during a portal crossing. Left as vanilla: the local player, the vehicle it rides (removing that copy would
 * dismount it on this client), and an old copy with the same entity id (vanilla removes that one itself).
 */
public final class DuplicateEntity {
    private static final Log LOG = new Log("[duplicate entity] ");
    static final long LOG_EVERY_MS = 30_000;
    private static final Map<UUID, Long> LOGGED = new HashMap<>();
    private static int quiet;

    private DuplicateEntity() {}

    /** From the mixin, at the head of {@code ClientLevel.addEntity}, before vanilla's own same-id removal. */
    public static void beforeAdd(ClientLevel level, Entity old, Entity entity) {
        if (old == null) return;
        Player local = Minecraft.getInstance().player;
        boolean localSide = local != null && (old == local || local.getVehicle() != null && isVehicleOf(old, local));
        switch (DuplicateRule.decide(old == entity, old.getId() == entity.getId(), localSide, entity == local)) {
            case NONE -> {}
            case KEEP_LOCAL -> LOG.warnOnce("local:" + old.getUUID(), "{} {} in {}: a new copy (id {}) arrived while the old one (id {}) is this player or its vehicle; left as vanilla",
                    old.getType().toShortString(), old.getName().getString(), level.dimension().location(), entity.getId(), old.getId());
            case REMOVE_OLD -> {
                log(level, old, entity);
                old.setRemoved(Entity.RemovalReason.DISCARDED);
                old.onClientRemoval();
            }
        }
    }

    private static boolean isVehicleOf(Entity e, Player p) {
        for (Entity v = p.getVehicle(); v != null; v = v.getVehicle()) if (v == e) return true;
        return false;
    }

    private static void log(ClientLevel level, Entity old, Entity entity) {
        long now = System.currentTimeMillis();
        Long last = LOGGED.get(old.getUUID());
        if (last != null && now - last < LOG_EVERY_MS) { quiet++; return; }
        LOGGED.put(old.getUUID(), now);
        LOGGED.values().removeIf(t -> now - t > LOG_EVERY_MS);
        LOG.info("{} {} in {}: old copy id {} at {} (in this game {} ticks) removed, new copy id {} at {}{}",
                old.getType().toShortString(), old.getName().getString(), level.dimension().location(),
                old.getId(), pos(old), old.tickCount, entity.getId(), pos(entity),
                quiet > 0 ? " (" + quiet + " more since the last line)" : "");
        quiet = 0;
    }

    private static String pos(Entity e) {
        return String.format(Locale.ROOT, "%.1f %.1f %.1f", e.getX(), e.getY(), e.getZ());
    }
}
