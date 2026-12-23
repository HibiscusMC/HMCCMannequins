package com.hibiscusmc.hmccmannequins.mannequin;

import org.junit.jupiter.api.Test;

import static com.hibiscusmc.hmccmannequins.mannequin.MannequinOffset.ZERO;
import static com.hibiscusmc.hmccmannequins.mannequin.MannequinOffset.parseOffset;
import static org.junit.jupiter.api.Assertions.assertEquals;

class MannequinOffsetTest {

    private static final double TOLERANCE = 1e-9;

    @Test
    void parsesSpaceAndCommaSeparatedComponents() {
        assertEquals(new MannequinOffset(0, 2, 0), parseOffset("0 2 0", ZERO));
        assertEquals(new MannequinOffset(1.5, -2, 3), parseOffset(" 1.5,-2  3 ", ZERO));
    }

    @Test
    void parseOffsetReturnsFallbackForWrongPartCountNonNumbersOrNull() {
        MannequinOffset fallback = new MannequinOffset(9, 9, 9);

        assertEquals(ZERO, parseOffset("1 2", ZERO));
        assertEquals(fallback, parseOffset("a b c", fallback));
        assertEquals(ZERO, parseOffset(null, ZERO));
    }

    @Test
    void rotationByZeroYawKeepsForwardDirection() {
        MannequinOffset rotated = new MannequinOffset(0, 1, 1).rotatedByYaw(0);

        assertEquals(0, rotated.x(), TOLERANCE);
        assertEquals(1, rotated.z(), TOLERANCE);
    }

    @Test
    void rotationByNinetyDegreesTurnsForwardIntoNegativeX() {
        MannequinOffset rotated = new MannequinOffset(0, 1, 1).rotatedByYaw(90);

        assertEquals(-1, rotated.x(), TOLERANCE);
        assertEquals(0, rotated.z(), TOLERANCE);
        assertEquals(1, rotated.y());
    }

    @Test
    void scalesEveryComponent() {
        assertEquals(new MannequinOffset(0, 2, 2), new MannequinOffset(0, 1, 1).scaledBy(2));
    }

    @Test
    void translatesByAnotherOffset() {
        assertEquals(new MannequinOffset(1, 3, 4), new MannequinOffset(0, 1, 1).translatedBy(new MannequinOffset(1, 2, 3)));
    }
}