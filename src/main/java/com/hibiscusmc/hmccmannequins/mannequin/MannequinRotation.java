package com.hibiscusmc.hmccmannequins.mannequin;

/**
 * Picks the yaw a placed mannequin gets from the yaw of the player placing it.
 */
public final class MannequinRotation {

    private MannequinRotation() {
    }

    /**
     * The player's yaw turned by 180 degrees so the mannequin faces the player, rounded to the nearest multiple of
     * the step and wrapped to [-180, 180). A step of 0 or less keeps the exact yaw.
     */
    public static float snapPlacementYaw(float playerYaw, int stepDegrees) {
        double yaw = playerYaw + 180.0;

        if (stepDegrees > 0) {
            yaw = Math.round(yaw / stepDegrees) * (double) stepDegrees;
        }

        return (float) wrapDegrees(yaw);
    }

    private static double wrapDegrees(double degrees) {
        double wrapped = degrees % 360.0;

        if (wrapped >= 180.0) {
            wrapped -= 360.0;
        }

        if (wrapped < -180.0) {
            wrapped += 360.0;
        }

        return wrapped;
    }
}