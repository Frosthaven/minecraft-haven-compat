package dev.frosthaven.havencompat.contraptions;

import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import dev.frosthaven.havencompat.Log;
import net.minecraft.world.entity.Entity;

/**
 * A rider of a Create contraption is drawn by the rule its carriage is drawn by: in the camera's view. The game skips an
 * entity while the terrain section at its feet is not built, and Sodium skips one whose section is not in its visible
 * list. A train runs ahead of both lists (new terrain after a portal, a fast line), and Create draws the carriage without
 * asking either: the train stayed and its riders blinked in and out (Shane, 2026-12-05; rig: a driver in view and on its
 * seat was left out of 27% of the frames of a ride, every one with one of the two tests false).
 */
public final class RiderView {
    private static final Log LOG = new Log("[rider view] ");

    private RiderView() {
    }

    /** True for an entity seated on a contraption: the two terrain tests do not apply to it. */
    public static boolean rides(Entity entity) {
        try {
            if (entity == null || !(entity.getVehicle() instanceof AbstractContraptionEntity)) {
                return false;
            }
            LOG.once("on", "riders of a contraption are drawn while in view, built terrain or not");
            return true;
        } catch (Throwable t) {
            LOG.warnOnce("rides", "rider view test failed; riders follow the terrain tests: " + t);
            return false;
        }
    }
}
