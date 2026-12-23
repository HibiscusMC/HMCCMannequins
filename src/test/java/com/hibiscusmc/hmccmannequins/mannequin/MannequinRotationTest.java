package com.hibiscusmc.hmccmannequins.mannequin;

import org.junit.jupiter.api.Test;

import static com.hibiscusmc.hmccmannequins.mannequin.MannequinRotation.snapPlacementYaw;
import static org.junit.jupiter.api.Assertions.assertEquals;

class MannequinRotationTest {

    @Test
    void facesTheOppositeDirectionOfThePlayer() {
        assertEquals(-180.0f, snapPlacementYaw(0.0f, 45));
        assertEquals(-90.0f, snapPlacementYaw(90.0f, 45));
        assertEquals(0.0f, snapPlacementYaw(180.0f, 45));
        assertEquals(90.0f, snapPlacementYaw(-90.0f, 45));
    }

    @Test
    void roundsToTheNearestStep() {
        assertEquals(-180.0f, snapPlacementYaw(10.0f, 45));
        assertEquals(-135.0f, snapPlacementYaw(30.0f, 45));
        assertEquals(-90.0f, snapPlacementYaw(80.0f, 90));
    }

    @Test
    void wrapsLargeAngles() {
        assertEquals(snapPlacementYaw(0.0f, 45), snapPlacementYaw(360.0f, 45));
        assertEquals(snapPlacementYaw(90.0f, 45), snapPlacementYaw(-270.0f, 45));
    }

    @Test
    void aStepOfZeroKeepsTheExactYaw() {
        assertEquals(-170.0f, snapPlacementYaw(10.0f, 0));
    }
}