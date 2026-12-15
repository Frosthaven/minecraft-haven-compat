package dev.frosthaven.havencompat.trash;

/**
 * Where the trash slot goes when a screen opens, for screens whose box size changes under one TrashSlot id (a
 * MineColonies Rack of 3 to 8 rows, a vanilla chest of 1 to 3 rows, a Mekanism factory tier, an AE2 terminal at another
 * window size). Pure math, in TrashSlot's units (offset from the centre of the image box, anchors 0.5).
 *
 * <p>{@code target} is the flush spot for this screen at its current size, {@code ref} the target that was current when
 * the saved spot was last placed or stored. The slot keeps its offset from that target: zero for a slot nobody dragged
 * (it goes flush again), the player's offset for a dragged one. With no ref (state from before 0.55.1), {@link #legacyRef}
 * judges the saved spot: a whole number of 9 px steps from this screen's target or default counts as the flush spot of
 * another size (the box grows 18 px per row or column around its centre, so the centre-relative spot moves 9 px).
 */
final class TrashPlacement {
    /** Half a slot row or column: how far a flush spot moves, from the box centre, per row or column the box grows. */
    static final int STEP = 9;
    /** Size changes larger than this many steps are not a size change but a drag. */
    static final int MAX_STEPS = 16;

    private TrashPlacement() {
    }

    /** The spot to use now: the saved spot moved with the flush spot, so its offset from {@code ref} stays. */
    static int[] place(int[] saved, int[] ref, int[] target) {
        return new int[] {target[0] + saved[0] - ref[0], target[1] + saved[1] - ref[1]};
    }

    /**
     * The ref for a saved spot that has none: the saved spot itself when it was a flush spot of another size (so
     * {@link #place} moves it flush), else this screen's target (a drag: it stays, and keeps its offset from this corner).
     */
    static int[] legacyRef(int[] saved, int[] target, int[] defaultSpot) {
        return sizeStep(saved, target) || sizeStep(saved, defaultSpot) ? saved.clone() : target.clone();
    }

    /** True when {@code saved} is {@code spot} moved by whole 9 px steps (zero included) on both axes. */
    static boolean sizeStep(int[] saved, int[] spot) {
        int dx = saved[0] - spot[0];
        int dy = saved[1] - spot[1];
        return dx % STEP == 0 && dy % STEP == 0 && Math.abs(dx) <= STEP * MAX_STEPS && Math.abs(dy) <= STEP * MAX_STEPS;
    }
}
