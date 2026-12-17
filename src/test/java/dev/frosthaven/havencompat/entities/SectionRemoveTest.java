package dev.frosthaven.havencompat.entities;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class SectionRemoveTest {
    /** Like a client-side citizen with no ids yet: equal to every other one. */
    private static final class AllEqual {
        @Override public boolean equals(Object o) { return o instanceof AllEqual; }
        @Override public int hashCode() { return 1; }
    }

    @Test
    void removesTheLeavingOneNotAnEqualOne() {
        AllEqual stays = new AllEqual(), leaves = new AllEqual();
        List<AllEqual> section = new ArrayList<>(List.of(stays, leaves));
        assertTrue(SectionRemove.removeSame(section, leaves));
        assertSame(stays, section.get(0));
        assertEquals(1, section.size());
    }

    @Test
    void anEqualButAbsentOneRemovesNothing() {
        List<AllEqual> section = new ArrayList<>(List.of(new AllEqual()));
        assertFalse(SectionRemove.removeSame(section, new AllEqual()));
        assertEquals(1, section.size());
    }
}
