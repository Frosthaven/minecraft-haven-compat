package dev.frosthaven.havencompat.steam;

import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Boiler sounds, nearest first (Shane, 2026-12-12: "closest 10"): only the {@link SteamEffects#NEAREST_ENGINES} steam
 * engines nearest to the listener may play their piston sounds (Create's {@code SoundPool.playAt}, one play is the candle
 * hiss and the steam puff together, at the engine's position). Engines report themselves only on the ticks they queue a
 * sound, in no useful order, so every engine that asked in the last {@link #FORGET_TICKS} ticks is remembered, and once
 * a tick the nearest set is chosen again from all of them. An engine already in the set counts {@link #KEEP_BONUS}
 * blocks nearer, so two engines at almost the same distance do not swap places on every tick. Client thread only.
 */
final class NearestEngines {
    /** an engine that has not asked to play for this many ticks is forgotten (a piston cycle is under a second) */
    static final int FORGET_TICKS = 100;
    /** blocks of advantage for an engine already allowed, against flicker at equal distances */
    static final double KEEP_BONUS = 1.5;

    private Level level;
    private long tick = Long.MIN_VALUE;
    /** engine position -> the last tick it asked */
    private final Long2LongOpenHashMap seen = new Long2LongOpenHashMap();
    private LongOpenHashSet allowed = new LongOpenHashSet();

    /** True when the engine at pos may play now; the camera is the listener. */
    boolean allows(Level l, BlockPos pos, Vec3 camera, int nearest) {
        long t = l.getGameTime();
        if (l != level) {
            level = l;
            seen.clear();
            allowed.clear();
            tick = Long.MIN_VALUE;
        }
        long key = pos.asLong();
        boolean fresh = !seen.containsKey(key);
        seen.put(key, t);
        if (t != tick || (fresh && allowed.size() < nearest)) {
            tick = t;
            choose(camera, t, nearest);
        }
        return allowed.contains(key);
    }

    private void choose(Vec3 camera, long t, int nearest) {
        seen.long2LongEntrySet().removeIf(e -> t - e.getLongValue() > FORGET_TICKS);
        int n = seen.size();
        long[] keys = new long[n];
        double[] dist = new double[n];
        Integer[] order = new Integer[n];
        int i = 0;
        for (var e : seen.long2LongEntrySet()) {
            long k = e.getLongKey();
            double d = Math.sqrt(camera.distanceToSqr(BlockPos.getX(k) + 0.5, BlockPos.getY(k) + 0.5, BlockPos.getZ(k) + 0.5));
            keys[i] = k;
            dist[i] = allowed.contains(k) ? d - KEEP_BONUS : d;
            order[i] = i;
            i++;
        }
        Arrays.sort(order, (a, b) -> Double.compare(dist[a], dist[b]));
        LongOpenHashSet next = new LongOpenHashSet(Math.min(n, nearest));
        for (int j = 0; j < n && j < nearest; j++) next.add(keys[order[j]]);
        allowed = next;
    }

    int remembered() { return seen.size(); }
}
