package dev.frosthaven.havencompat.colonyevents;

import java.util.function.ToIntFunction;

/**
 * The texts of a Town Hall event row, with no Minecraft types (unit tested). MineColonies stores a death's cause as the
 * death message with the citizen's name replaced by "Citizen" ({@code EntityCitizen.die}): "Citizen was slain by Bamboo
 * Creeper", "Citizen went up in flames".
 */
public final class EventText {
    private EventText() {}

    static final String CITIZEN = "Citizen ";
    static final String ELLIPSIS = "...";
    /** The smallest text scale a row line takes; a text that needs less ends with {@link #ELLIPSIS} instead. */
    public static final double MIN_SCALE = 0.6;

    /** "was slain by Bamboo Creeper" (the cause after "Citizen "), or null when the cause does not start with it. */
    public static String tail(String cause) {
        if (cause == null || !cause.startsWith(CITIZEN) || cause.length() == CITIZEN.length()) return null;
        return cause.substring(CITIZEN.length());
    }

    /** The row's second line: "Slain by Bamboo Creeper", "Went up in flames"; a cause without "Citizen " unchanged. */
    public static String shortCause(String cause) {
        String t = tail(cause);
        if (t == null) return cause == null ? "" : cause;
        if (t.startsWith("was ") && t.length() > 4) t = t.substring(4);
        return t.substring(0, 1).toUpperCase(java.util.Locale.ROOT) + t.substring(1);
    }

    /**
     * The scale that fits a text of this width into the line: 1 when it fits, else smaller, never under MIN_SCALE. BlockUI
     * lays a line out in {@code (int) (lineWidth / scale)} font pixels, so the scale leaves one pixel to spare (lineWidth /
     * textWidth gave 212.99 -> 212 for a 213 wide text and cut its last word).
     */
    public static double scale(int textWidth, int lineWidth) {
        if (textWidth <= lineWidth || textWidth <= 0) return 1.0;
        return Math.max(MIN_SCALE, (double) lineWidth / (textWidth + 1));
    }

    /** The widest text, in font pixels, that a line shows at MIN_SCALE (one pixel to spare, as {@link #scale}). */
    public static int widthAtMinScale(int lineWidth) {
        return (int) (lineWidth / MIN_SCALE) - 1;
    }

    /** True when the text does not fit even at MIN_SCALE (it is then shown cut with an ellipsis). */
    public static boolean needsCut(int textWidth, int lineWidth) {
        return textWidth > widthAtMinScale(lineWidth);
    }

    /** The longest start of text that, with "...", is at most maxWidth wide by the given measure. */
    public static String cut(String text, int maxWidth, ToIntFunction<String> width) {
        int lo = 0, hi = text.length();
        while (lo < hi) {   // the longest prefix length whose "prefix..." fits
            int mid = (lo + hi + 1) / 2;
            if (width.applyAsInt(text.substring(0, mid).stripTrailing() + ELLIPSIS) <= maxWidth) lo = mid; else hi = mid - 1;
        }
        return text.substring(0, lo).stripTrailing() + ELLIPSIS;
    }
}
