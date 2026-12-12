package dev.frosthaven.havencompat.createdistance;

import dev.frosthaven.havencompat.Log;
import dev.frosthaven.havencompat.settings.SavedNumber;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The player setting "Create Animation Distance" (Haven Performance Compat settings screen, under the portal rows; saved as
 * {@code config/haven-compat-create-animation.json}, key {@code distance}): beyond this many blocks from the camera the
 * client animation work of Create blocks stops (steam engine and burner effects in {@code steam/SteamEffects}, per-frame
 * Flywheel block entity visuals in {@code CreateFrameVisuals}). Plain shaft and cog rotation runs on the GPU and keeps
 * going at any distance. Only the player's own level counts: a level seen through a portal, Ponder and schematic levels and
 * blocks on contraptions keep everything.
 */
public final class CreateAnimationDistance {
    private static final Log LOG = new Log("[create animation distance] ");
    /** the saved value that means no limit (the slider's last step, "Unlimited") */
    public static final int UNLIMITED = 1000;
    /** the slider's steps, in blocks; 36 is the default (Shane, 2026-12-12 evening; 30 in 0.52.2) */
    public static final int[] STEPS = {8, 12, 16, 20, 24, 30, 36, 48, 64, 96, 128, UNLIMITED};

    public static final SavedNumber SETTING = new SavedNumber(36, STEPS[0], UNLIMITED,
            "haven-compat-create-animation.json", "distance", "Create animation distance", LOG);

    private CreateAnimationDistance() {}

    /** The distance in blocks, or {@link Integer#MAX_VALUE} for Unlimited. */
    public static int blocks() {
        int v = SETTING.get();
        return v >= UNLIMITED ? Integer.MAX_VALUE : v;
    }

    public static boolean unlimited() { return SETTING.get() >= UNLIMITED; }

    /** True when the block at pos in level is farther than the distance from the camera; false in any level but the player's. */
    public static boolean beyond(Level level, BlockPos pos) {
        return beyond(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
    }

    /** True when the point in level is farther than the distance from the camera; false in any level but the player's. */
    public static boolean beyond(Level level, Vec3 point) {
        return beyond(level, point.x, point.y, point.z);
    }

    public static boolean beyond(Level level, double x, double y, double z) {
        if (unlimited()) return false;
        double d = distanceSqr(level, x, y, z);
        return d >= 0 && d > (double) blocks() * blocks();
    }

    /**
     * Squared distance from the camera (the player's eyes in first person), or -1 when level is not the client level the
     * player is in (Immersive Portals' other levels, Ponder, schematics, contraption render levels: treated as near).
     */
    public static double distanceSqr(Level level, double x, double y, double z) {
        Minecraft mc = Minecraft.getInstance();
        if (level == null || !level.isClientSide || mc.player == null || level != mc.player.level()) return -1;
        return mc.gameRenderer.getMainCamera().getPosition().distanceToSqr(x, y, z);
    }
}
