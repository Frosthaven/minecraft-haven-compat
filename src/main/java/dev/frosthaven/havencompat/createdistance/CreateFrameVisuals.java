package dev.frosthaven.havencompat.createdistance;

import dev.frosthaven.havencompat.Log;
import dev.frosthaven.havencompat.mixin.FlywheelBlockEntityVisualAccessor;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Flywheel runs {@code beginFrame} of every simple dynamic visual each frame (Flywheel 1.0.6 {@code Storage.framePlan}: the
 * list {@code simpleDynamicVisuals}). Create's block entity visuals that move every frame (steam engine piston and linkage,
 * deployer, mechanical arm, press, mixer, funnels and tunnels, gauges, packager, frogport, chain conveyor and more) write
 * new instance data there, and the backend uploads it (Colorwheel: {@code ClrwlInstancedInstancer.writeChanged}). Only
 * blaze burners use Flywheel's own distance limiter, and that limiter still updates every frame within 45 blocks.
 * {@code mixin/FlywheelFrameVisualsMixin} hands the block entity storage's frame plan this filtered list instead: a block
 * entity visual in the player's level beyond the Create animation distance is left out (its parts stay where they were
 * drawn last; it moves again from the first frame back in range, as its beginFrame computes the pose from the block
 * entity's state). A visual created beyond the distance gets one beginFrame first, so its parts never sit in an unset pose. Entity and effect visuals (contraptions, trains) and Flywheel's vanilla visuals (chests, bells) are never filtered. Rotation of shafts and cogs is
 * not frame work (the GPU turns them from a speed) and keeps going.
 */
public final class CreateFrameVisuals {
    private static final Log LOG = new Log("[create animation distance] ");
    /** counters for tests (a probe reads them by reflection): frame plans filtered, visuals seen, visuals run */
    public static long plans, seen, run;
    /** visuals that had at least one beginFrame: one created beyond the distance still gets its first pose */
    private static final Set<Object> POSED = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));

    /**
     * Visuals that draw part of a moving contraption (rope and hose pulleys, elevator pulleys, bearing tops, gantry
     * carriages): the contraption is an entity and keeps moving, so these always run (a frozen rope would not reach a
     * moving elevator). Matched on the class and its superclasses. Flywheel's vanilla visuals (chest and shulker box lids,
     * bells, minecarts: package {@code dev.engine_room.flywheel.vanilla}, since Flywheel 1.0 the separate mod Vanillin,
     * {@code dev.engine_room.vanillin}; neither is in the pack on 2026-12-12) always run too: the setting is about Create
     * machines.
     */
    private static final java.util.Set<String> CONTRAPTION_PARTS = java.util.Set.of(
            "com.simibubi.create.content.contraptions.pulley.AbstractPulleyVisual",
            "com.simibubi.create.content.contraptions.elevator.ElevatorPulleyVisual",
            "com.simibubi.create.content.contraptions.bearing.BearingVisual",
            "com.simibubi.create.content.contraptions.bearing.StabilizedBearingVisual",
            "com.simibubi.create.content.contraptions.gantry.GantryCarriageVisual");
    private static final String VANILLA_VISUALS = "dev.engine_room.flywheel.vanilla.", VANILLIN_VISUALS = "dev.engine_room.vanillin.";
    private static final ClassValue<Boolean> ALWAYS_RUNS = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            for (Class<?> c = type; c != null; c = c.getSuperclass()) {
                if (CONTRAPTION_PARTS.contains(c.getName()) || c.getName().startsWith(VANILLA_VISUALS)
                        || c.getName().startsWith(VANILLIN_VISUALS)) return true;
            }
            return false;
        }
    };

    private CreateFrameVisuals() {}

    public static List<?> filter(List<?> visuals) {
        plans++;
        seen += visuals.size();
        Minecraft mc = Minecraft.getInstance();
        if (CreateAnimationDistance.unlimited() || mc.player == null || visuals.isEmpty()) {
            run += visuals.size();
            return visuals;
        }
        Level level = mc.player.level();
        Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();
        double max = (double) CreateAnimationDistance.blocks() * CreateAnimationDistance.blocks();
        List<Object> near = null;
        for (int i = 0; i < visuals.size(); i++) {
            Object v = visuals.get(i);
            boolean keep = true;
            if (v instanceof FlywheelBlockEntityVisualAccessor a && !ALWAYS_RUNS.get(v.getClass())) {
                BlockEntity be = a.haven_compat$blockEntity();
                BlockPos p = be.getBlockPos();
                keep = be.getLevel() != level || cam.distanceToSqr(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5) <= max;
                if (!keep && POSED.add(v)) keep = true;   // first frame of a visual created far away
            }
            if (!keep && near == null) {
                near = new ArrayList<>(visuals.size());
                for (int j = 0; j < i; j++) near.add(visuals.get(j));
            } else if (keep && near != null) {
                near.add(v);
            }
        }
        if (near == null) {
            run += visuals.size();
            return visuals;
        }
        run += near.size();
        LOG.once("visuals", "moving parts of Create blocks beyond {} blocks pause ({} of {} frame visuals run)",
                CreateAnimationDistance.blocks(), near.size(), visuals.size());
        return near;
    }
}
