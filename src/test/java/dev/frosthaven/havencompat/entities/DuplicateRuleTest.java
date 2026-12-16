package dev.frosthaven.havencompat.entities;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.frosthaven.havencompat.entities.DuplicateRule.Action;
import org.junit.jupiter.api.Test;

class DuplicateRuleTest {
    @Test
    void removesAStaleCopyWithAnotherId() {
        assertEquals(Action.REMOVE_OLD, DuplicateRule.decide(false, false, false, false));
    }

    @Test
    void neverRemovesTheLocalPlayerOrItsVehicle() {
        assertEquals(Action.KEEP_LOCAL, DuplicateRule.decide(false, false, true, false));
        assertEquals(Action.KEEP_LOCAL, DuplicateRule.decide(false, false, false, true));
    }

    @Test
    void leavesTheSameIdToVanilla() {
        assertEquals(Action.NONE, DuplicateRule.decide(false, true, false, false));
        assertEquals(Action.NONE, DuplicateRule.decide(true, true, true, false));
    }
}
