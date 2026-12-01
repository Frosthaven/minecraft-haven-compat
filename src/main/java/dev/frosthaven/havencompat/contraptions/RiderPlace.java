package dev.frosthaven.havencompat.contraptions;

import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import dev.frosthaven.havencompat.Log;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Client side, two faults that put a contraption's rider at a wrong place.
 * <p>
 * {@link #place}: a rider the game does not tick is still put on its seat. The game moves a rider to its seat in the
 * rider's own tick, and it ticks only entities in loaded ground. A mob Create puts back on a carriage that comes out of
 * a portal (a drekki driver, a trader) can spawn in a game at the place it was saved at, which is in the other
 * dimension's numbers: thousands of blocks away, in ground this game does not have. It was then listed as riding, never
 * ticked, never moved: the seat looked empty ("the driver vanished for about 2 s", Shane, 2026-12-01; traintest rig
 * ride-fix-3: the driver up to 2,000 blocks from its carriage for 1.9 s, five times in 27 crossings), until the server
 * sent it again 2 seconds later (the resend that 0.49.0 takes out). Here the carriage's own tick puts such a rider on
 * its seat when it is more than {@value #FAR} blocks off; in loaded ground the game then ticks it as usual.
 * <p>
 * {@link #skipDismountMove}: Create moves a player who left a contraption seat to the seat's last place, on the client,
 * one tick later. A train rider who went through an Immersive Portals portal has left the old carriage, and the place is
 * in the old dimension's numbers: for 2 to 4 frames the camera stood there in the new dimension, a flash of whatever is
 * at that spot, until the server's next position packet (rig: 12 of 27 crossings and more, "camera 1464 blocks from the
 * frame before"). A dismount place more than {@value #DISMOUNT_REACH} blocks from the player is dropped.
 */
public final class RiderPlace {
    private static final Log LOG = new Log("[rider place] ");
    private static final double FAR = 3, DISMOUNT_REACH = 32;
    private static int placed, skipped;

    private RiderPlace() {}

    /** From the mixin, at the head of the client level's passenger tick. */
    public static void place(Entity mount, Entity rider) {
        if (!(mount instanceof AbstractContraptionEntity ace) || rider instanceof Player || rider.getVehicle() != mount || rider.isRemoved()) return;
        Vec3 seat = ace.getPassengerPosition(rider, 1f);
        if (seat == null || rider.position().distanceToSqr(seat) < FAR * FAR) return;
        double off = Math.sqrt(rider.position().distanceToSqr(seat));
        mount.positionRider(rider);
        if (placed++ < 40) LOG.info("{} rode contraption {} from {} blocks away and was not moved with it; put on its seat", rider.getName().getString(), mount.getId(), Math.round(off));
    }

    /** From the mixin, at the head of Create's move after a dismount: true drops the stored place. */
    public static boolean skipDismountMove(LivingEntity entity, Vec3 to) {
        if (entity != Minecraft.getInstance().player || to == null || entity.position().distanceToSqr(to) < DISMOUNT_REACH * DISMOUNT_REACH) return false;
        if (skipped++ < 40) LOG.info("Create's place for the player after leaving a seat is {} blocks away (the other side of a portal): not used", Math.round(Math.sqrt(entity.position().distanceToSqr(to))));
        return true;
    }
}
