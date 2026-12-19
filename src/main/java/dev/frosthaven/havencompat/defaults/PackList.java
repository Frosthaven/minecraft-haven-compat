package dev.frosthaven.havencompat.defaults;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * The pack's {@code resourcePacks} list applied to the selected resource packs (bottom, lowest priority, first): a
 * listed pack is enabled when it is first seen installed, or when it is installed again after it was removed;
 * "above" / "below" place it right above or below another selected pack. A pack the player turned off while it stayed
 * installed is never turned back on ({@code seen}: pack id -> installed when last looked at).
 */
public final class PackList {
    private PackList() {
    }

    /** Enables the newly seen packs in {@code selected}; returns what was enabled, for the log (empty: no change). */
    public static List<String> enable(List<String> selected, Collection<String> available, JsonArray list, JsonObject seen) {
        List<String> enabled = new ArrayList<>();
        for (JsonElement el : list) {
            JsonObject entry = el.getAsJsonObject();
            String id = entry.get("id").getAsString();
            boolean present = available.contains(id);
            boolean wasSeen = seen.has(id) && seen.get(id).getAsBoolean();
            seen.addProperty(id, present);
            if (!present || wasSeen || selected.contains(id)) {
                continue;   // not installed, installed before (the player's choice stands), or already on
            }
            int at = selected.size();
            String anchor = entry.has("above") ? entry.get("above").getAsString() : entry.has("below") ? entry.get("below").getAsString() : null;
            if (anchor != null && selected.contains(anchor)) {
                at = selected.indexOf(anchor) + (entry.has("above") ? 1 : 0);
            }
            selected.add(at, id);
            enabled.add(anchor == null ? id : id + (entry.has("above") ? " above " : " below ") + anchor);
        }
        return enabled;
    }

    /**
     * Default Options 21.1.8 replaced the whole selection with its own first-run list on a first launch, after
     * {@link #enable} had marked the listed packs as seen: they were off for good (every new install until 2026-12-19).
     * That state is: at least 3 listed packs installed and seen, none of them selected. Their {@code seen} marks are then
     * removed, so {@link #enable} turns them on again. Returns whether it did. The caller runs it once per install.
     */
    public static boolean repair(List<String> selected, Collection<String> available, JsonArray list, JsonObject seen) {
        List<String> off = new ArrayList<>();
        for (JsonElement el : list) {
            String id = el.getAsJsonObject().get("id").getAsString();
            if (!available.contains(id)) {
                continue;
            }
            if (selected.contains(id) || !seen.has(id) || !seen.get(id).getAsBoolean()) {
                return false;   // one is on, or was never seen: not that state
            }
            off.add(id);
        }
        if (off.size() < 3) {
            return false;
        }
        off.forEach(seen::remove);
        return true;
    }
}
