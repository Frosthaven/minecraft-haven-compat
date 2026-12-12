package dev.frosthaven.havencompat.createdistance;

import dev.frosthaven.havencompat.Log;
import dev.frosthaven.havencompat.settings.SavedNumber;

/**
 * The player setting "Create Effects Nearby" (Haven Performance Compat settings screen, under Create Animation Distance;
 * saved as {@code config/haven-compat-create-effects.json}, key {@code nearest}): within the Create Animation Distance
 * only the N steam engines and the N blaze burners nearest to the camera run their effects (engines: steam jets and
 * boiler sounds; burners: flames and smoke), counted per kind; the rest are quiet and cost nothing. All = no limit.
 */
public final class CreateEffectsNearby {
    /** the saved value that means All (no nearest rule) */
    public static final int ALL = 1000;
    /** the slider's steps; 5 is the default (Shane, 2026-12-12 evening; 10 in 0.52.2) */
    public static final int[] STEPS = {3, 5, 10, 15, 20, 30, 50, ALL};

    public static final SavedNumber SETTING = new SavedNumber(5, STEPS[0], ALL,
            "haven-compat-create-effects.json", "nearest", "Create effects nearby", new Log("[create effects nearby] "));

    private CreateEffectsNearby() {}

    /** sources of one kind that run their effects, or 0 for All */
    public static int nearest() {
        int v = SETTING.get();
        return v >= ALL ? 0 : v;
    }
}
