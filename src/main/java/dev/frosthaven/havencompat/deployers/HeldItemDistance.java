package dev.frosthaven.havencompat.deployers;

import dev.frosthaven.havencompat.Log;
import dev.frosthaven.havencompat.mixin.CompatMixinPlugin;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Create 6.0.10 draws a placed Deployer's held item with its block entity renderer in every frame
 * ({@code DeployerRenderer.renderSafe -> renderItem -> ItemRenderer.render}); Flywheel (Colorwheel) instances only
 * the shaft, pole and hand. At Shane's shop (nine tree farms 20 to 60 blocks away) that item draw was 5.4 % of the
 * render thread (study 2026-12-12), almost all of it the item model's vertices. Here the item is not drawn when the
 * deployer is more than {@link #maxDistance()} blocks from the camera; the rest of the renderer (filter slot, and the parts when
 * Flywheel is off) is unchanged, and nearer deployers draw as before.
 * <p>
 * The camera is the block entity dispatcher's ({@code BlockEntityRenderDispatcher.camera}, set for each view: an
 * Immersive Portals view has its own), the same one vanilla's own distance check uses. Only for deployers in a client
 * level: Ponder scenes and schematic previews draw in their own levels and stay as they are. Deployers on a moving
 * contraption draw no held item in Create 6 (their block entity renderer is off, {@code DeployerActorVisual} draws the
 * parts), so there is nothing to leave out there.
 */
public final class HeldItemDistance {
    private static final Log LOG = new Log("[deployer items] ");
    static final String TARGET = "com.simibubi.create.content.kinetics.deployer.DeployerRenderer";

    /** Beyond this many blocks from the camera a placed deployer's held item is not drawn (see {@link #maxDistance()}). */
    static final double MAX_BLOCKS = 30;

    private HeldItemDistance() {}

    /**
     * The one place every use reads the distance. To become the player setting "Create animation distance" (default 30
     * blocks) when that setting lands; until then the constant.
     */
    public static double maxDistance() { return MAX_BLOCKS; }

    /** True when this deployer's held item is too far from the camera to draw. */
    public static boolean skip(BlockEntity be) {
        if (be == null || !(be.getLevel() instanceof ClientLevel)) return false;
        Camera camera = Minecraft.getInstance().getBlockEntityRenderDispatcher().camera;
        if (camera == null) return false;
        Vec3 eye = camera.getPosition();
        BlockPos p = be.getBlockPos();
        double dx = p.getX() + 0.5 - eye.x, dy = p.getY() + 0.5 - eye.y, dz = p.getZ() + 0.5 - eye.z;
        double max = maxDistance();
        if (dx * dx + dy * dy + dz * dz <= max * max) return false;
        LOG.once("on", "held items of placed deployers beyond {} blocks from the camera are not drawn", max);
        return true;
    }

    /** Once at client setup: is the mixin on Create's {@code DeployerRenderer.renderItem} in place? */
    public static void report() {
        try {
            Class.forName(TARGET, false, HeldItemDistance.class.getClassLoader());
        } catch (ClassNotFoundException | LinkageError e) {
            LOG.warnOnce("missing", "Create has no {} ({}): deployer items draw at every distance", TARGET, e.toString());
            return;
        }
        if (!CompatMixinPlugin.applied(TARGET)) {
            LOG.warnOnce("missing", "patch NOT applied to {}: deployer items draw at every distance", TARGET);
        }
    }
}
