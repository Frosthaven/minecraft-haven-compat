package dev.frosthaven.havencompat.steam;

import dev.frosthaven.havencompat.Log;
import dev.frosthaven.havencompat.createdistance.CreateAnimationDistance;
import dev.frosthaven.havencompat.createdistance.CreateEffectsNearby;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Client effects of a running steam plant: Create's steam engine ({@code spawnParticles}: steam jets and the boiler's
 * piston sounds) and the blaze burners of Create and Create Crafts &amp; Additions ({@code spawnParticles}: flames and
 * smoke; {@code tickAnimation}: the head). Each block entity runs them every client tick; a plant of 54 engines and 55
 * burners spawned about 600 particles and played 110 sounds a second (rig, 2026-12-12).
 * <ul>
 * <li>Far: beyond the Create animation distance ({@link CreateAnimationDistance}, default 30 blocks) none of them runs.
 * Vanilla adds no particle beyond 32 blocks anyway ({@code LevelRenderer.addParticleInternal}), and the loudest plant
 * sound, the boiler's hiss (candle extinguish, volume up to 1.5), is silent beyond 24 blocks. A burner head that missed
 * ticks chases its angle again from the first tick back in range.</li>
 * <li>Near: the Create Effects Nearby setting ({@link CreateEffectsNearby}, default 10): only the N engines nearest to the
 * camera run their jets and boiler sounds, and only the N nearest burners their flames and smoke (counted per kind,
 * {@link NearestSources}); All = as Create does it.</li>
 * </ul>
 * Only block entities in the player's own level count: a level seen through an Immersive Portals portal keeps all its
 * effects. Ponder and schematic levels are other levels too. Nothing here touches kinetic or synced state.
 */
public final class SteamEffects {
    private static final Log LOG = new Log("[steam effects] ");
    /**
     * test switches for measuring each part alone (a probe sets them by reflection; all false in play): engine jets
     * ({@code addParticle} in {@code SteamEngineBlockEntity.spawnParticles}), the engine's sound queueing
     * ({@code BoilerData.queueSoundOnSide}), boiler sound plays ({@code SoundPool.playAt}), burner particles, burner head
     * animation; farEffectsOff keeps every effect at any distance while the frame visuals still pause
     */
    static volatile boolean testEngineParticlesOff, testEngineSoundQueueOff, testBoilerPlaysOff, testBurnerParticlesOff,
            testBurnerAnimOff, farEffectsOff;

    public static boolean testEngineParticlesOff() { return testEngineParticlesOff; }
    public static boolean testEngineSoundQueueOff() { return testEngineSoundQueueOff; }

    private static final NearestSources ENGINES = new NearestSources(), BURNERS = new NearestSources();

    private SteamEffects() {}

    /** target class -> the effect methods our mixins hook in it */
    private static final String[][] TARGETS = {
            {"com.simibubi.create.content.kinetics.steamEngine.SteamEngineBlockEntity", "spawnParticles"},
            {"com.simibubi.create.content.processing.burner.BlazeBurnerBlockEntity", "spawnParticles", "tickAnimation"},
            {"com.mrh0.createaddition.blocks.liquid_blaze_burner.LiquidBlazeBurnerBlockEntity", "spawnParticles", "tickAnimation"},
            {"com.simibubi.create.content.fluids.tank.SoundPool", "playAt"},
            {"dev.engine_room.flywheel.impl.visualization.storage.Storage", "lambda$framePlan$1"}};

    /** Once at client start: which targets carry the hooks (loads each class without initialising it). */
    public static void report() {
        java.util.List<String> on = new java.util.ArrayList<>(), off = new java.util.ArrayList<>();
        for (String[] t : TARGETS) {
            String name = t[0].substring(t[0].lastIndexOf('.') + 1);
            Class<?> c;
            try {
                c = Class.forName(t[0], false, SteamEffects.class.getClassLoader());
            } catch (ClassNotFoundException | LinkageError e) {
                continue;   // mod not installed
            }
            boolean methods = true;
            for (int i = 1; i < t.length; i++) {
                String m = t[i];
                methods &= java.util.Arrays.stream(c.getDeclaredMethods()).anyMatch(x -> x.getName().equals(m));
            }
            (methods && dev.frosthaven.havencompat.mixin.CompatMixinPlugin.applied(t[0]) ? on : off).add(name);
        }
        if (!on.isEmpty()) LOG.once("on", "effects off beyond the Create animation distance ({}); within it only the nearest {} engines and"
                + " burners run theirs: {}", CreateAnimationDistance.unlimited() ? "unlimited" : CreateAnimationDistance.blocks(),
                CreateEffectsNearby.nearest() == 0 ? "all" : CreateEffectsNearby.nearest(), on);
        if (!off.isEmpty()) LOG.warnOnce("off", "NOT applied (mod changed?), effects run as before: {}", off);
    }

    /** Engine (HEAD of {@code spawnParticles}): true when its jets and sound queueing are skipped this tick */
    public static boolean skipEngine(BlockEntity be) {
        return far(be) || !nearby(ENGINES, be, "engines");
    }

    /** Burner head: true when its animation is skipped this tick */
    public static boolean skipBurnerAnimation(BlockEntity be) {
        if (testBurnerAnimOff) return true;
        return far(be);
    }

    /** Burner flames and smoke: true when skipped this tick */
    public static boolean skipBurnerParticles(BlockEntity be) {
        if (testBurnerParticlesOff) return true;
        return far(be) || !nearby(BURNERS, be, "burners");
    }

    /**
     * Boiler sound pool (Create's {@code SoundPool.playAt}, pos = the engine): true when this play is skipped. Engines that
     * are not among the nearest never queue a sound (their {@code spawnParticles} is skipped), so only the distance and the
     * test switch count here.
     */
    public static boolean skipBoilerSound(Level level, BlockPos pos) {
        return testBoilerPlaysOff || far(level, pos);
    }

    /** True when be is among the nearest of its kind (or the setting is All, or be is not in the player's level). */
    private static boolean nearby(NearestSources set, BlockEntity be, String kind) {
        int n = CreateEffectsNearby.nearest();
        Level level = be.getLevel();
        if (n <= 0 || CreateAnimationDistance.distanceSqr(level, 0, 0, 0) < 0) return true;
        net.minecraft.world.phys.Vec3 camera = net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        if (set.allows(level, be.getBlockPos(), camera, n)) return true;
        LOG.once("nearby " + kind, "only the nearest {} {} run their effects ({} {} asked)", n, kind, set.remembered(), kind);
        return false;
    }

    private static boolean far(BlockEntity be) {
        return far(be.getLevel(), be.getBlockPos());
    }

    private static boolean far(Level level, BlockPos pos) {
        if (farEffectsOff || !CreateAnimationDistance.beyond(level, pos)) return false;
        LOG.once("far", "engine and burner effects beyond {} blocks are skipped", CreateAnimationDistance.blocks());
        return true;
    }
}
