package com.hibiscusmc.hmccmannequins.mannequin;

import org.junit.jupiter.api.Test;

import java.util.List;

import static com.hibiscusmc.hmccmannequins.mannequin.MannequinLimits.isReached;
import static com.hibiscusmc.hmccmannequins.mannequin.MannequinLimits.resolveLimit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MannequinLimitsTest {

    @Test
    void withoutPermissionsTheDefaultCounts() {
        assertEquals(3, resolveLimit(3, false, List.of(), false));
        assertEquals(3, resolveLimit(3, true, List.of(), false));
    }

    @Test
    void withoutStackingTheHighestValueWins() {
        assertEquals(10, resolveLimit(3, false, List.of(5, 10, 7), false));
        assertEquals(3, resolveLimit(3, false, List.of(1, 2), false));
    }

    @Test
    void withStackingEverythingIsAdded() {
        assertEquals(18, resolveLimit(3, true, List.of(5, 10), false));
    }

    @Test
    void unlimitedPermissionOrDefaultMeansUnlimited() {
        assertEquals(MannequinLimits.UNLIMITED, resolveLimit(3, false, List.of(5), true));
        assertEquals(MannequinLimits.UNLIMITED, resolveLimit(-1, true, List.of(5), false));
    }

    @Test
    void negativePermissionValuesAreIgnored() {
        assertEquals(8, resolveLimit(3, true, List.of(5, -1), false));
    }

    @Test
    void hugeSumsDoNotOverflow() {
        assertEquals(Integer.MAX_VALUE, resolveLimit(Integer.MAX_VALUE, true, List.of(Integer.MAX_VALUE), false));
    }

    @Test
    void limitIsReachedAtTheLimit() {
        assertFalse(isReached(3, 2));
        assertTrue(isReached(3, 3));
        assertTrue(isReached(0, 0));
        assertFalse(isReached(MannequinLimits.UNLIMITED, 1000));
    }
}