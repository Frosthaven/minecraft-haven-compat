package dev.frosthaven.havencompat.entities;

import java.util.List;

/**
 * Both sides. An entity section (vanilla {@code ClassInstanceMultiMap}) drops the leaving entity by identity.
 * <p>
 * Vanilla removes with {@code List.remove(Object)}, which uses {@code equals}. MineColonies' citizen says it equals any
 * citizen with the same colony and citizen id, and on the client both ids are often still 0, so all citizens in one
 * section count as equal (an old and a new copy of one citizen are equal on both sides). A citizen walking out of a
 * section then removed another citizen from it: the walker stayed listed in its old section as well. When that old
 * chunk stopped ticking (the player moved away), {@code stopTicking} ended the walker's ticks although it stood in a
 * loaded chunk elsewhere: drawn in its last step, sliding back and forth with the frame, legs never moving on (the
 * "jittering colonist", 2026-12-16) until the old chunk loaded again. The other citizen was listed nowhere
 * ("Entity ... wasn't found in section" in the log).
 */
public final class SectionRemove {
    private SectionRemove() {}

    /** Removes the first element that is {@code key} itself; true when one was removed. */
    public static boolean removeSame(List<?> list, Object key) {
        for (int i = 0, n = list.size(); i < n; i++) {
            if (list.get(i) == key) {
                list.remove(i);
                return true;
            }
        }
        return false;
    }
}
