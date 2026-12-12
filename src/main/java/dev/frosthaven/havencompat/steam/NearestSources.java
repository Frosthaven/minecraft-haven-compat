package dev.frosthaven.havencompat.steam;

import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Nearest sources first (the Create Effects Nearby setting, Shane 2026-12-12: "closest 10"): of one kind of effect source
 * (steam engines, blaze burners), only the N nearest to the camera run their effects. Sources report themselves when
 * they would run an effect, in no useful order, so every source that asked in the last {@link #FORGET_TICKS} ticks is
 * remembered, and once a tick the nearest set is chosen again from all of them. A source already in the set counts
 * {@link #KEEP_BONUS} blocks nearer, so two sources at almost the same distance do not swap places on every tick.
 * Client thread only.
 */
final class NearestSources {
    /** a source that has not asked for this many ticks is forgotten (engines and burners ask every tick while they run) */
    static final int FORGET_TICKS = 100;
    /** blocks of advantage for a source already allowed, against flicker at equal distances */
    static final double KEEP_BONUS = 1.5;

    private Level level;
    private long tick = Long.MIN_VALUE;
    /** engine position -> the last tick it asked */
    private final Long2LongOpenHashMap seen = new Long2LongOpenHashMap();
    private LongOpenHashSet allowed = new LongOpenHashSet();

    /** True when the source at pos may run its effect now; nearest &lt;= 0 allows every source. */
    boolean allows(Level l, BlockPos pos, Vec3 camera, int nearest) {
        if (nearest <= 0) return true;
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
