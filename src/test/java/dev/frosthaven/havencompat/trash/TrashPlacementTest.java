package dev.frosthaven.havencompat.trash;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

import org.junit.jupiter.api.Test;

/** MineColonies Rack: box 176 x (114 + rows * 18), flush spot = TrashSlot's default 60, 57 + rows * 9. */
class TrashPlacementTest {
    private static final int[] RACK3 = {60, 84};
    private static final int[] RACK6 = {60, 111};
    private static final int[] RACK8 = {60, 129};

    /** Same as the session code path for a save state from before 0.55.1: judge it, then place it. */
    private static int[] legacy(int[] saved, int[] target, int[] defaultSpot) {
        return TrashPlacement.place(saved, TrashPlacement.legacyRef(saved, target, defaultSpot), target);
    }

    /** A slot nobody dragged goes flush on every size, in any order. */
    @Test
    void untouchedFollowsEverySize() {
        assertArrayEquals(RACK6, TrashPlacement.place(RACK3, RACK3, RACK6));
        assertArrayEquals(RACK3, TrashPlacement.place(RACK6, RACK6, RACK3));
        assertArrayEquals(RACK8, TrashPlacement.place(RACK3, RACK3, RACK8));
    }

    /** A dragged slot keeps its offset from the flush spot on another size. */
    @Test
    void dragKeepsItsOffsetFromTheCorner() {
        int[] dragged = {60 + 40, 84 - 13};
        assertArrayEquals(new int[] {100, 111 - 13}, TrashPlacement.place(dragged, RACK3, RACK6));
        assertArrayEquals(dragged, TrashPlacement.place(dragged, RACK3, RACK3));
    }

    /** Save states from before the fix: a spot saved at another rack size (both directions) goes flush. */
    @Test
    void legacySizeChangeGoesFlush() {
        assertArrayEquals(RACK3, legacy(RACK6, RACK3, RACK3));
        assertArrayEquals(RACK6, legacy(RACK3, RACK6, RACK6));
        // a wide rack: each column over 9 moves the flush spot 9 px right
        assertArrayEquals(new int[] {69, 129}, legacy(RACK8, new int[] {69, 129}, new int[] {69, 129}));
    }

    /** A box bigger than its panel: a spot on the default of another size goes to the hotbar corner. */
    @Test
    void legacyDefaultOfAnotherSizeGoesToTheHotbarCorner() {
        assertArrayEquals(new int[] {53, 77}, legacy(new int[] {60, 93}, new int[] {53, 77}, new int[] {60, 84}));
    }

    /** Save states from before the fix: an odd offset is a real drag; it stays and from then on keeps its offset from this corner. */
    @Test
    void legacyDragStays() {
        int[] dragged = {-140, 20};
        assertArrayEquals(dragged, legacy(dragged, RACK6, RACK6));
        assertArrayEquals(new int[] {-140, 20 - 27}, TrashPlacement.place(dragged, TrashPlacement.legacyRef(dragged, RACK6, RACK6), RACK3));
    }
}
