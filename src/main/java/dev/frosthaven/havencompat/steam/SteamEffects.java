package dev.frosthaven.havencompat.steam;

import dev.frosthaven.havencompat.Log;
import dev.frosthaven.havencompat.createdistance.CreateAnimationDistance;
import java.util.concurrent.ThreadLocalRandom;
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
 * <li>Near: burner particles have a budget of {@link #BURNER_BUDGET} spawn calls a tick over all burners in range, and
 * only the {@link #NEAREST_ENGINES} steam engines nearest to the listener play their boiler sounds; burners: with more in range each one goes through at the rate
 * budget / calls, so every burner still flames and the plant still hisses.</li>
 * </ul>
 * Only block entities in the player's own level count: a level seen through an Immersive Portals portal keeps all its
 * effects. Ponder and schematic levels are other levels too. Nothing here touches kinetic or synced state.
 */
public final class SteamEffects {
    private static final Log LOG = new Log("[steam effects] ");
    /** burner particle calls a tick, over all burners within the distance; 16 = 320 a second, against 1,100 at the plant */
    public static final int BURNER_BUDGET = 16;

    /**
     * steam engines whose boiler sounds play: the nearest this many to the listener (Shane, 2026-12-12: "closest 10");
     * the others stay silent and reach neither the sound engine nor Sound Physics Remastered, which traces rays for every
     * sound it is given. Each play is a candle hiss and a steam puff together (Create's boiler sound pool).
     */
    public static final int NEAREST_ENGINES = 10;

    /** switches for tests (a probe sets them by reflection); all on in play */
    static volatile boolean budgetOn = true, soundOn = true;
    /** test switch: when above 0, used in place of NEAREST_ENGINES */
    static volatile int nearestOverride;

    private static final Budget BURNERS = new Budget();
    private static final NearestEngines ENGINES = new NearestEngines();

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
        if (!on.isEmpty()) LOG.once("on", "effects off beyond the Create animation distance ({}), budgets a tick: {} burner particle calls,"
                + " boiler sounds from the nearest {} engines: {}", CreateAnimationDistance.unlimited() ? "unlimited" : CreateAnimationDistance.blocks(), BURNER_BUDGET, NEAREST_ENGINES, on);
        if (!off.isEmpty()) LOG.warnOnce("off", "NOT applied (mod changed?), effects run as before: {}", off);
    }

    /** Engine: true when its jets and sounds are skipped this tick */
    public static boolean skipEngine(BlockEntity be) {
        return far(be);
    }

    /** Burner head: true when its animation is skipped this tick */
    public static boolean skipBurnerAnimation(BlockEntity be) {
        return far(be);
    }

    /** Burner flames and smoke: true when skipped this tick */
    public static boolean skipBurnerParticles(BlockEntity be) {
        Level level = be.getLevel();
        if (far(level, be.getBlockPos())) return true;
        if (!budgetOn || CreateAnimationDistance.distanceSqr(level, 0, 0, 0) < 0 || BURNERS.pass(level, BURNER_BUDGET)) return false;
        LOG.once("budget", "burner particles share a budget of {} calls a tick ({} burners in range)", BURNER_BUDGET, BURNERS.last);
        return true;
    }

    /** Boiler sound pool (Create's {@code SoundPool.playAt}, pos = the engine): true when this play is skipped */
    public static boolean skipBoilerSound(Level level, BlockPos pos) {
        if (far(level, pos)) return true;
        if (!soundOn || CreateAnimationDistance.distanceSqr(level, 0, 0, 0) < 0) return false;
        net.minecraft.world.phys.Vec3 camera = net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        if (ENGINES.allows(level, pos, camera, nearestOverride > 0 ? nearestOverride : NEAREST_ENGINES)) return false;
        LOG.once("nearest engines", "boiler sounds come from the nearest {} engines ({} engines asked)", NEAREST_ENGINES, ENGINES.remembered());
        return true;
    }

    /** Calls a client tick in one level: each call passes at the rate budget / calls of the previous tick. */
    static final class Budget {
        private Level level;
        private long tick = Long.MIN_VALUE;
        private int now, last;

        boolean pass(Level l, int budget) {
            long t = l.getGameTime();
            if (l != level || t != tick) {
                last = l == level && t == tick + 1 ? now : 0;
                level = l;
                tick = t;
                now = 0;
            }
            now++;
            return last <= budget || ThreadLocalRandom.current().nextInt(last) < budget;
        }
    }

    private static boolean far(BlockEntity be) {
        return far(be.getLevel(), be.getBlockPos());
    }

    private static boolean far(Level level, BlockPos pos) {
        if (!CreateAnimationDistance.beyond(level, pos)) return false;
        LOG.once("far", "engine and burner effects beyond {} blocks are skipped", CreateAnimationDistance.blocks());
        return true;
    }
}
