package dev.frosthaven.havencompat.citizenwalk;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.function.IntToDoubleFunction;
import org.junit.jupiter.api.Test;

class HopWindowTest {
    /** feeds n ticks of a walker at x(t), y(t), z(t) whose path ends at 10, 76, 0; the first tick that does not answer NONE */
    private static HopWindow.Act run(HopWindow w, long from, int n, IntToDoubleFunction x, IntToDoubleFunction y, IntToDoubleFunction z) {
        for (int t = 0; t < n; t++) {
            HopWindow.Act a = w.step(x.applyAsDouble(t), y.applyAsDouble(t), z.applyAsDouble(t), 10, 76, 0, from + t);
            if (a != HopWindow.Act.NONE) return a;
        }
        return HopWindow.Act.NONE;
    }

    /** the live guard's jump: from 74.5 up to 75.75 and back, 12 ticks a jump, never nearer */
    private static double jump(int t) {
        int k = t % 12;
        return k < 6 ? 74.5 + 1.25 * Math.sin(Math.PI * k / 12) : 74.5 + 1.25 * Math.sin(Math.PI * (12 - k) / 12) * (k < 11 ? 1 : 0);
    }

    @Test
    void aHopInPlacePlansAgainAfterThreeSecondsThenStartsTheStuckStep() {
        HopWindow w = new HopWindow();
        assertEquals(HopWindow.Act.NONE, run(w, 0, HopWindow.LIMIT - 1, t -> 3781.7, HopWindowTest::jump, t -> -1950.5));
        assertEquals(HopWindow.Act.REPLAN, run(w, HopWindow.LIMIT - 1, 3, t -> 3781.7, HopWindowTest::jump, t -> -1950.5));
        assertEquals(HopWindow.Act.STUCK_STEP, run(w, 200, 200, t -> 3781.7, HopWindowTest::jump, t -> -1950.5), "the same place again within 60 s");
        assertEquals(HopWindow.Act.REPLAN, run(w, 5000, 200, t -> 3781.7, HopWindowTest::jump, t -> -1950.5), "60 s later it plans first again");
    }

    @Test
    void aLadderBobOfAnEighthBlockCounts() {
        assertEquals(HopWindow.Act.REPLAN, run(new HopWindow(), 0, 200, t -> 0.3, t -> 8.0 + new double[] {0, 0.1, 0.12, 0.06}[t % 4], t -> 0.5));
    }

    @Test
    void walkingClimbingOrOneJumpIsNoHop() {
        assertEquals(HopWindow.Act.NONE, run(new HopWindow(), 0, 400, t -> t * 0.05, HopWindowTest::jump, t -> 0), "jumps while it moves on");
        assertEquals(HopWindow.Act.NONE, run(new HopWindow(), 0, 400, t -> 0.5, t -> 1 + t * 0.1, t -> 0.5), "a ladder climb");
        assertEquals(HopWindow.Act.NONE, run(new HopWindow(), 0, 400, t -> 1.33 - t * 0.003, t -> t < 12 ? jump(t) : 74.5, t -> 0.6),
            "one jump, then a slow slide along a wall");
        assertEquals(HopWindow.Act.NONE, run(new HopWindow(), 0, 400, t -> 0.5, t -> 74.5, t -> 0.5), "standing still");
    }

    @Test
    void comingNearerToTheEndRestartsTheWindow() {
        assertEquals(HopWindow.Act.NONE, run(new HopWindow(), 0, 400, t -> 9.5, t -> 70 + (t / 40) * 0.8 + jump(t) - 74.5, t -> 0.5),
            "hops that rise toward the end of the path");
    }
}
