package dev.frosthaven.havencompat.contraptions;

import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import dev.frosthaven.havencompat.Log;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Client side. A Create seat list (which rider sits on which seat of a contraption) that the game cannot use yet is used
 * as soon as it can be, not dropped.
 * <p>
 * Create sends the list in its own packet ({@code ContraptionSeatMappingPacket}) each time a rider is seated, and its
 * handler looks for the contraption only in the level the player is in; a list for a contraption that is not there is
 * dropped without a word. With a train through an Immersive Portals portal the carriage on the far side is a new entity
 * in the other level, and Create seats its mob riders (a drekki driver, a chicken, a trader) on it while the player is
 * still on the near side, or before the player's game has the carriage. Without its list the rider counts as riding but
 * has no seat, and a rider with no seat is never moved: it stayed in the air where it came out of the portal while the
 * train went on. It took its seat again when the next list for that carriage came: at once on a carriage the player
 * was then seated on, after seconds on any other (Shane, 2026-12-01: "the drekki immediately stops after entering a
 * portal (train leaves them stranded mid-air)", back "when we seat ourselves or after x time"; traintest rig
 * ride-base-5, 32 crossings: 56 times, the driver 1.2 to 2.0 s, a trader on the other carriage up to 36 s and 110
 * blocks behind).
 * <p>
 * Here: a list whose contraption is not in the player's level is given to that contraption in another client level
 * (Immersive Portals keeps one per dimension), or kept {@value #KEEP_MS} ms and given when the contraption arrives in
 * any of them. Entity ids are the server's, one counter for all levels. Logs "[seat lists]".
 * <p>
 * The second half of the same fault: the vanilla rider list. A mob the list names can reach the game after the list did,
 * and vanilla then skips it for good: it stood at the portal with no vehicle (rig, coal excavator portal: 2 s, until
 * the server's old resend). Each seat list is watched {@value #WATCH_MS} ms: a mob it names that is in the contraption's
 * level, within {@value #REACH} blocks of it and not riding it, is seated ("seated from the seat list").
 */
public final class SeatMaps {
    private static final Log LOG = new Log("[seat lists] ");
    private static final long KEEP_MS = 10_000;
    private record Kept(Map<UUID, Integer> mapping, long at) {}
    private static final Map<Integer, Kept> KEPT = new HashMap<>();
    private static final long WATCH_MS = 5_000;
    private static final double REACH = 48;
    /** the latest seat list of each contraption, for the riders that come late */
    private static final Map<Integer, Kept> WATCHED = new HashMap<>();
    private static java.lang.reflect.Method worlds;
    private static boolean noWorlds;
    private static int logged;

    private SeatMaps() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, e -> { if (!KEPT.isEmpty() || !WATCHED.isEmpty()) tick(); });
    }

    /** From the mixin, at the head of Create's handler: true when the list was taken here (Create's handler is skipped). */
    public static boolean take(int entityId, Map<UUID, Integer> mapping, LocalPlayer player) {
        if (player == null || player.clientLevel == null) return false;
        if (mapping.isEmpty()) WATCHED.remove(entityId); else WATCHED.put(entityId, new Kept(mapping, System.currentTimeMillis()));
        if (player.clientLevel.getEntity(entityId) instanceof AbstractContraptionEntity) { KEPT.remove(entityId); return false; }   // Create's own way
        if (!give(entityId, mapping, 0)) KEPT.put(entityId, new Kept(mapping, System.currentTimeMillis()));
        return true;
    }

    private static void tick() {
        if (Minecraft.getInstance().level == null) { KEPT.clear(); WATCHED.clear(); return; }
        long now = System.currentTimeMillis();
        WATCHED.entrySet().removeIf(e -> now - e.getValue().at > WATCH_MS);
        if (!WATCHED.isEmpty()) seatLate(now);
        KEPT.entrySet().removeIf(e -> now - e.getValue().at > KEEP_MS || give(e.getKey(), e.getValue().mapping, now - e.getValue().at));
    }

    /** The list goes to the contraption with that id in any client level; false when no level has it (yet). */
    private static boolean give(int entityId, Map<UUID, Integer> mapping, long waited) {
        for (ClientLevel level : levels()) {
            Entity e = level.getEntity(entityId);
            if (!(e instanceof AbstractContraptionEntity ace) || ace.getContraption() == null) continue;
            ace.getContraption().setSeatMapping(new HashMap<>(mapping));
            if (logged++ < 30) LOG.info("the seat list of contraption {} ({} riders) was used in {}{}: Create looked only in the player's level", entityId, mapping.size(),
                    level.dimension().location(), waited > 0 ? " " + waited + " ms after it came" : "");
            return true;
        }
        return false;
    }

    /** A mob a watched list names, in the contraption's level and near it but not riding it, takes its seat. */
    private static void seatLate(long now) {
        Entity local = Minecraft.getInstance().player;
        for (ClientLevel level : levels()) {
            for (var w : WATCHED.entrySet()) {
                if (!(level.getEntity(w.getKey()) instanceof AbstractContraptionEntity ace) || ace.getContraption() == null) continue;
                Map<UUID, Integer> mapping = w.getValue().mapping;
                boolean all = true;
                for (UUID id : mapping.keySet()) { boolean on = false; for (Entity p : ace.getPassengers()) if (p.getUUID().equals(id)) { on = true; break; } if (!on) { all = false; break; } }
                if (all) continue;
                for (Entity e : level.entitiesForRendering()) {
                    if (e == local || e.getVehicle() == ace || !mapping.containsKey(e.getUUID()) || e.distanceToSqr(ace) > REACH * REACH) continue;
                    e.startRiding(ace, true);
                    if (logged++ < 60) LOG.info("{} (entity {}) was in {} without its seat on contraption {}, {} ms after the seat list came; seated from the seat list", e.getName().getString(), e.getId(),
                            level.dimension().location(), w.getKey(), now - w.getValue().at);
                }
            }
        }
    }

    /** Every client level: Immersive Portals' list, else the one level the game has. */
    @SuppressWarnings("unchecked")
    private static Iterable<ClientLevel> levels() {
        if (!noWorlds) {
            try {
                if (worlds == null) worlds = Class.forName("qouteall.imm_ptl.core.ClientWorldLoader").getMethod("getClientWorlds");
                return (Iterable<ClientLevel>) worlds.invoke(null);
            } catch (ReflectiveOperationException | LinkageError | RuntimeException e) { noWorlds = true; }
        }
        ClientLevel level = Minecraft.getInstance().level;
        return level == null ? List.of() : List.of(level);
    }
}
