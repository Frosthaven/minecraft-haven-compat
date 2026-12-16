package dev.frosthaven.havencompat.citizenwalk;

/**
 * {@link HopWatch}'s rule, plain numbers only: a walker that goes up and down inside one block for {@link #LIMIT} ticks
 * without coming {@link #GAIN} nearer to the end of its path.
 */
final class HopWindow {
    /** 3 s: a walker that can take a step takes it in one or two jumps (a jump is about 12 ticks); a hop loop is 4 to 16 ticks */
    static final int LIMIT = 60;
    /** ticks of the window with vertical motion (a hop loop moves in 45 to 60 of 60 ticks) and takeoffs in it: one jump
     *  on the way to a ladder is not a hop (a walker sliding slowly along a wall after one jump matched a looser rule) */
    static final int MOVING = LIMIT / 2, TAKEOFFS = 3;
    /** a second hop at the same place within 60 s goes to the stuck handler */
    static final int AGAIN = 1200;
    /** horizontal room of a hop, the vertical range of one (more is a climb, less is standing), the gain that counts as progress */
    static final double ROOM = 1.0, MIN_RISE = 0.1, MAX_RISE = 1.7, GAIN = 0.5;

    enum Act { NONE, REPLAN, STUCK_STEP }

    private double ax, az, ymin, ymax, lastY, best;
    private int ticks, moving, takeoffs, idle, endX, endY, endZ;
    private boolean started, rising;
    private long lastFire = Long.MIN_VALUE / 2;
    private double fireX, fireY, fireZ, lastRise;

    /** the vertical range of the window that fired last */
    double rise() { return lastRise; }

    /** a tick without a path to follow: after 5 s of them the window starts over */
    void idle() {
        if (++idle > 100) started = false;
    }

    /** one tick of a walker at x, y, z on a path that ends at the node ex, ey, ez */
    Act step(double x, double y, double z, int ex, int ey, int ez, long now) {
        idle = 0;
        double dx = x - (ex + 0.5), dy = y - ey, dz = z - (ez + 0.5);
        double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (!started || ex != endX || ey != endY || ez != endZ) {
            endX = ex; endY = ey; endZ = ez; best = dist; started = true;
            restart(x, y, z);
            return Act.NONE;
        }
        if (dist < best - GAIN || (x - ax) * (x - ax) + (z - az) * (z - az) > ROOM * ROOM) {
            best = Math.min(best, dist);
            restart(x, y, z);
            return Act.NONE;
        }
        ymin = Math.min(ymin, y); ymax = Math.max(ymax, y);
        if (ymax - ymin > MAX_RISE) { restart(x, y, z); return Act.NONE; }
        if (Math.abs(y - lastY) > 0.005) moving++;
        boolean up = y > lastY + 0.005;
        if (up && !rising) takeoffs++;
        rising = up;
        lastY = y;
        if (++ticks < LIMIT || moving < MOVING || takeoffs < TAKEOFFS || ymax - ymin < MIN_RISE) return Act.NONE;
        boolean again = now - lastFire < AGAIN && Math.abs(x - fireX) < 2 && Math.abs(y - fireY) < 2 && Math.abs(z - fireZ) < 2;
        lastFire = now; fireX = x; fireY = y; fireZ = z;
        best = dist;
        lastRise = ymax - ymin;
        restart(x, y, z);
        return again ? Act.STUCK_STEP : Act.REPLAN;
    }

    private void restart(double x, double y, double z) {
        ax = x; az = z; ymin = ymax = lastY = y; ticks = 0; moving = 0; takeoffs = 0; rising = false;
    }
}
