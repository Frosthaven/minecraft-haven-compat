package dev.frosthaven.havencompat.contraptions;

import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.contraptions.elevator.ElevatorContraption;
import com.simibubi.create.content.contraptions.elevator.ElevatorFloorListPacket;
import dev.frosthaven.havencompat.Log;
import java.util.HashMap;
import java.util.Map;
import net.createmod.catnip.platform.CatnipServices;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Client side. An elevator cabin near the player, in the level the player is in, with no floor list asks the server for
 * it (Create's own RequestFloorList, which the server answers from the player's level).
 * <p>
 * The server's start-tracking send ({@link ElevatorFloors}) does not cover a cabin first seen through an Immersive
 * Portals view: the server sends the list then, but Create's handler looks the cabin up in the player's own level, finds
 * nothing and drops it, and once the player goes through the cabin is still tracked, so nothing sends it again (Shane's
 * elevator at -665, 1660, 2026-11-28: the floors went out as his train crossed into the Nether, "No Floors" when he came
 * back). Asking from the level the cabin is in covers that and any other way the list goes missing. Each cabin is asked
 * at most 3 times, 10 s apart (an elevator with no contacts has no floors to send).
 */
public final class ElevatorFloorsClient {
    private static final Log LOG = new Log("[elevator floors] ");
    private static final int RANGE = 64, TRIES = 3, APART = 200;
    /** cabin entity id: how many times asked, and the tick of the last */
    private static final Map<Integer, long[]> asked = new HashMap<>();
    private static ClientLevel seen;
    private static int logged;

    private ElevatorFloorsClient() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, e -> tick());
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null || mc.getConnection() == null) { asked.clear(); seen = null; return; }
        if (level != seen) { asked.clear(); seen = level; }  /* another level (a portal, a rejoin): ask afresh */
        long now = level.getGameTime();
        if (now % 20 != 0) return;
        AABB near = mc.player.getBoundingBox().inflate(RANGE);
        for (AbstractContraptionEntity cabin : level.getEntitiesOfClass(AbstractContraptionEntity.class, near)) {
            if (!(cabin.getContraption() instanceof ElevatorContraption elevator)) continue;
            if (elevator.namesList != null && !elevator.namesList.isEmpty()) continue;
            long[] a = asked.computeIfAbsent(cabin.getId(), k -> new long[]{0, Long.MIN_VALUE / 2});
            if (a[0] >= TRIES || now - a[1] < APART) continue;
            a[0]++; a[1] = now;
            CatnipServices.NETWORK.sendToServer(new ElevatorFloorListPacket.RequestFloorList(cabin));
            if (logged++ < 20) LOG.info("the elevator at {} had no floors here: asked the server (try {})", cabin.blockPosition().toShortString(), a[0]);
        }
    }
}
