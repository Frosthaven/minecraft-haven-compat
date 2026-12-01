package dev.frosthaven.havencompat.contraptions;

import dev.frosthaven.havencompat.Log;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.world.entity.Entity;

/**
 * Server side. The vanilla spawn packet carries {@code ServerEntity}'s last sent position, which moves only every
 * update interval; a Create contraption that moved since then spawned on a client where it no longer was. The packet
 * now carries the entity's position now. Clients need nothing: the server alone fixes it for every player.
 *
 * <p>Train carriages (update interval 3) stayed invisible on a client until they left view and came back (Create
 * issue 10660; at Haven's Village Underground station 5 of 30 arrivals at normal settings, 2026-11-03). The server
 * starts sending an entity once the chunk it is in now is in the player's view ({@code ChunkMap.TrackedEntity.updatePlayer}),
 * so a carriage that just crossed into the player's outermost chunk spawned up to 2 ticks of travel behind, in a chunk
 * the client never received. The client does not tick an entity there, and a carriage moves and becomes renderable only
 * in its own client tick ({@code CarriageContraptionEntity.tickContraption}); it also skips server move and teleport
 * packets for it ({@code isControlledByLocalInstance()} is true). So it stayed frozen there.
 *
 * <p>Pulley, piston and bearing contraptions, elevators included ({@code ControlledContraptionEntity}, update interval
 * 40), vanished for good on one player's client while others saw them (2026-11-11). Its spawn data carries the
 * controller as an offset from the server's {@code blockPosition()} now ({@code ControllerRelative}); the client adds
 * that offset to the block of the spawn position. After a move of up to 2 seconds the two differ, the client looks for
 * the pulley at the wrong block, finds none, and {@code tickContraption} discards the entity on that client. The server
 * keeps sending it moves for an id the client no longer has, until the player leaves its range or joins again.
 */
public final class ContraptionSpawn {
    /** Create: a train carriage, and a contraption a block moves (pulley, elevator, piston, bearing). */
    public static final String CARRIAGE = "com.simibubi.create.content.trains.entity.CarriageContraptionEntity";
    public static final String CONTROLLED = "com.simibubi.create.content.contraptions.ControlledContraptionEntity";
    private static final Log LOG = new Log("[contraptions] ");

    private ContraptionSpawn() {
    }

    /** The spawn packet with the contraption's position now (vanilla's uses the last position sent). */
    public static Packet<ClientGamePacketListener> packet(Entity contraption) {
        LOG.once("on", "train carriages and moved contraptions (elevators, pulleys, pistons, bearings) spawn on clients at their real position");
        return new ClientboundAddEntityPacket(contraption.getId(), contraption.getUUID(), contraption.getX(), contraption.getY(), contraption.getZ(),
                contraption.getXRot(), contraption.getYRot(), contraption.getType(), 0, contraption.getDeltaMovement(), contraption.getYHeadRot());
    }

    /**
     * A rider of a contraption (a mob on a train seat): its spawn packet at its position now. The vanilla packet carries
     * the position the server last sent for it, and a seated rider's position is never sent (the client places it on its
     * seat). Create adds a carriage's riders again from their saved data when the carriage comes into loaded ground or out
     * of a portal, at the spot they were saved at, then seats them; a player at the station got the rider there, in a
     * chunk that player's game did not have. A game draws and ticks only entities in its loaded chunks, and a rider moves
     * to its seat only when ticked, so it stayed attached to the seat but unseen: a train's drekki driver was missing for
     * players who watched the train arrive and for players riding it out of the Nether (Shane, 2026-11-27; traintest rig:
     * the watcher's game listed the drekki on the carriage, did not draw it, and drew the chicken beside it).
     */
    public static Packet<ClientGamePacketListener> rider(Entity e, Packet<ClientGamePacketListener> packet) {
        if (!(packet instanceof ClientboundAddEntityPacket add) || e.getVehicle() == null) return packet;
        String v = e.getRootVehicle().getClass().getName();
        if (!v.equals(CARRIAGE) && !v.equals(CONTROLLED) && !isContraption(e.getRootVehicle())) return packet;
        if (Math.abs(add.getX() - e.getX()) < 1 && Math.abs(add.getY() - e.getY()) < 1 && Math.abs(add.getZ() - e.getZ()) < 1) return packet;
        LOG.info("{} on a {} spawned on a client {} blocks from its seat: sent at its seat", e.getName().getString(), e.getRootVehicle().getType().toShortString(),
            Math.round(Math.sqrt(e.distanceToSqr(add.getX(), add.getY(), add.getZ()))));
        return new ClientboundAddEntityPacket(e.getId(), e.getUUID(), e.getX(), e.getY(), e.getZ(), add.getXRot(), add.getYRot(), e.getType(), add.getData(),
            e.getDeltaMovement(), add.getYHeadRot());
    }

    private static boolean isContraption(Entity v) {
        for (Class<?> c = v.getClass(); c != null; c = c.getSuperclass())
            if (c.getName().equals("com.simibubi.create.content.contraptions.AbstractContraptionEntity")) return true;
        return false;
    }

    /**
     * Client. A train carriage new in this game takes the place in its synced data at once, when its wheels in this game
     * are not already near that place.
     * <p>
     * Create's client moves a carriage from where it last had its wheels on the track graph toward the synced place, along
     * the track. A carriage that left the overworld at one portal and came back at another (L&S into the Nether, out at
     * the coal drill) still had its wheels at the first portal in this game, with no way along the track between them in
     * the overworld: the new carriage entity stayed at the L&S portal, 454 blocks away, with its riders. Players at the
     * coal drill saw no train, or a train without its drekki driver; a player riding it saw no driver (Shane,
     * 2026-11-27; traintest rig runs D to E2: the watcher's game held the carriage at -834 72 1651, the server at the coal
     * drill).
     * <p>
     * Once per carriage entity, and not for a carriage this game already moves itself (0.49.0). Until then every sync
     * packet in the entity's first second set the wheels to the server's place, which is one network delay old: a rider
     * who went through a portal with the train (a new carriage entity on the far side) saw the train stop and jump 2 to 7
     * times in that second (Shane, 2026-12-01: "the train position after entering a portal seems to be getting hard set
     * for multiple seconds"; traintest rig ride-base-4, 40 ms delay each way: 225 to 1100 ms of stopped view in every one
     * of 21 ride crossings, none on foot). A carriage with a wheel in the entity's level and within {@value #NEAR} blocks
     * of track of the synced place is left to Create's own smooth approach. A carriage with no wheel in that level yet
     * (the server put a rider across a portal one network delay before this game's wheels get there) takes the synced
     * place once: its copy on the far side then moves from the first tick, where it otherwise stood still until the
     * wheels came (rig ride-fix-6: 0.4 s stops) or sat at the place of its last visit (see {@link #keepPlace}).
     */
    public static void snap(com.simibubi.create.content.trains.entity.CarriageSyncData data, Entity entity, com.simibubi.create.content.trains.entity.Carriage carriage) {
        if (!entity.level().isClientSide || entity.tickCount > 20 || carriage == null || !SNAPPED.add(entity)) return;
        var dce = carriage.getDimensional(entity.level());
        if (dce == null || !dce.pointsInitialised) return;
        if (wheelIn(carriage, entity.level()) && near(data, carriage)) { LOG.once("smooth", "a new carriage entity whose wheels this game already has in place keeps moving smoothly (no jump to the server's older place)"); return; }
        dce.pointsInitialised = false;
        LOG.once("snap", "train carriages new in this game take their synced place at once (not slid from an old portal)");
    }

    static final float NEAR = 24;
    static final int YOUNG = 20;

    /** true when one of the carriage's end wheels is in this level in this game (or cannot be read: then Create decides) */
    private static boolean wheelIn(com.simibubi.create.content.trains.entity.Carriage carriage, net.minecraft.world.level.Level level) {
        for (var point : new com.simibubi.create.content.trains.entity.TravellingPoint[]{carriage.getLeadingPoint(), carriage.getTrailingPoint()})
            if (point == null || point.node1 == null || level.dimension().equals(point.node1.getLocation().dimension)) return true;
        return false;
    }

    /**
     * Client, from the mixin at the head of Create's {@code alignEntity}: true leaves the carriage entity where it is.
     * <p>
     * Create keeps a carriage's place per level and moves that place only while one of the carriage's end wheels is in
     * the level. A carriage copy on the far side of a portal exists on the server one network delay before this game has
     * a wheel there, and until then Create put the new entity at the place of the carriage's last visit to that level:
     * the coal drill's portal while it came out at the copper drill's, 600 blocks away, with the player seated on it
     * (rig ride-fix-4 and -5: the camera 131 to 350 blocks away for 2 to 4 frames at most crossings). With no end wheel
     * in the entity's level that place cannot be current, so the entity keeps its own (the spawn packet's, see
     * {@link #packet}) until a wheel arrives.
     */
    public static boolean keepPlace(Entity entity) {
        if (!entity.level().isClientSide || !(entity instanceof com.simibubi.create.content.trains.entity.CarriageContraptionEntity cce) || cce.getCarriage() == null) return false;
        var carriage = cce.getCarriage();
        /* a young copy: the place is worked out again from the wheels first. Immersive Portals lines a new copy up in its
           second tick (ip_alignNewCopy), after Create's sync has put the wheels across and before Create's own tick has
           moved the stored place: the place was still the last visit's (rig ride-dbg-2: 597 blocks, 2 of 12 crossings) */
        if (entity.tickCount <= YOUNG && carriage.train != null && !carriage.train.derailed) carriage.updateContraptionAnchors();
        if (wheelIn(carriage, entity.level())) return false;
        LOG.once("keep", "a carriage entity keeps its own place while this game has none of its wheels in its level (not Create's place from the carriage's last visit there)");
        return true;
    }

    /** carriage entities already looked at (weak: an entity the game dropped leaves the set) */
    private static final java.util.Set<Entity> SNAPPED = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());

    /** true when the first wheel in this game is within NEAR blocks of track of the synced place (either direction) */
    private static boolean near(com.simibubi.create.content.trains.entity.CarriageSyncData data, com.simibubi.create.content.trains.entity.Carriage carriage) {
        try {
            var graph = carriage.train.graph;
            if (graph == null || data.wheelLocations.isEmpty() || data.wheelLocations.get(0) == null) return false;
            var pair = data.wheelLocations.get(0);
            var n1 = graph.getNode(pair.getFirst().getFirst());
            var n2 = graph.getNode(pair.getFirst().getSecond());
            if (n1 == null || n2 == null) return false;
            var from = graph.getConnectionsFrom(n1);
            var edge = from == null ? null : from.get(n2);
            if (edge == null) return false;
            var here = carriage.bogeys.get(true).leading();
            if (here.node1 == null || here.node2 == null || here.edge == null) return false;
            if (here.edge == edge) return Math.abs(here.position - pair.getSecond()) <= NEAR;
            var target = new com.simibubi.create.content.trains.entity.TravellingPoint(n1, n2, edge, pair.getSecond(), false);
            for (boolean forward : new boolean[]{true, false}) {
                float d = data.getDistanceTo(graph, here, target, NEAR, forward);
                if (d >= 0 && d <= NEAR) return true;
            }
            return false;
        } catch (RuntimeException e) {
            LOG.once("near", "could not compare a new carriage's wheels with its synced place ({}): it takes the synced place", e.toString());
            return false;
        }
    }
}
