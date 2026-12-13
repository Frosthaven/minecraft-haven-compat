package dev.frosthaven.havencompat.colonyevents;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EventTextTest {
    @Test
    void aSlainCauseDropsCitizenWas() {
        assertEquals("Slain by Bamboo Creeper", EventText.shortCause("Citizen was slain by Bamboo Creeper"));
        assertEquals("was slain by Bamboo Creeper", EventText.tail("Citizen was slain by Bamboo Creeper"));
    }

    @Test
    void anotherVerbKeepsIt() {
        assertEquals("Went up in flames", EventText.shortCause("Citizen went up in flames"));
        assertEquals("went up in flames", EventText.tail("Citizen went up in flames"));
    }

    @Test
    void aCauseWithoutCitizenStaysAsItIs() {
        assertEquals("Belle W. Gooder fell", EventText.shortCause("Belle W. Gooder fell"));
        assertNull(EventText.tail("Belle W. Gooder fell"));
        assertNull(EventText.tail("Citizen "));
        assertEquals("", EventText.shortCause(null));
    }

    @Test
    void aWideTextShrinksDownToTheMinimumOnly() {
        assertEquals(1.0, EventText.scale(100, 135));
        assertEquals(EventText.MIN_SCALE, EventText.scale(1000, 135));
        assertFalse(EventText.needsCut(224, 135));
        assertTrue(EventText.needsCut(225, 135));
    }

    @Test
    void theScaledLineHoldsTheWholeText() {   // BlockUI lays out (int) (lineWidth / scale) font pixels
        for (int w = 136; w <= 224; w++) {
            double s = EventText.scale(w, 135);
            assertTrue((int) (135 / s) >= w, "width " + w);
        }
        assertTrue((int) (110 / EventText.scale(134, 110)) >= 134);   // -29999984 -64 -29999984 on the pos line
        assertTrue((int) (135 / EventText.MIN_SCALE) >= EventText.widthAtMinScale(135));
    }

    @Test
    void aCutEndsWithAnEllipsisWithinTheWidth() {
        String cut = EventText.cut("Citizen was slain by Armor Piercing", 54, s -> s.length() * 6);
        assertEquals("Citize...", cut);
        assertTrue(cut.length() * 6 <= 54);
        assertEquals("Citizen...", EventText.cut("Citizen was", 62, s -> s.length() * 6));   // no space before the dots
    }
}
