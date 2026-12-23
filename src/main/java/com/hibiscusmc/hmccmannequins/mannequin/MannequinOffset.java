package com.hibiscusmc.hmccmannequins.mannequin;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * An "x y z" offset from the config. Local +z is the direction the mannequin faces.
 */
public record MannequinOffset(double x, double y, double z) {
    public static final MannequinOffset ZERO = new MannequinOffset(0, 0, 0);

    public static @NotNull MannequinOffset parseOffset(@Nullable String text, @NotNull MannequinOffset fallback) {
        MannequinOffset parsed = tryParseOffset(text);

        return parsed == null ? fallback : parsed;
    }

    /**
     * @return null when the text is not three numbers separated by spaces or commas
     */
    public static @Nullable MannequinOffset tryParseOffset(@Nullable String text) {
        if (text == null) {
            return null;
        }

        String[] parts = text.trim().split("[\\s,]+");

        if (parts.length != 3) {
            return null;
        }

        try {
            return new MannequinOffset(
                    Double.parseDouble(parts[0]),
                    Double.parseDouble(parts[1]),
                    Double.parseDouble(parts[2])
            );
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    public @NotNull MannequinOffset rotatedByYaw(float yawDegrees) {
        double radians = Math.toRadians(yawDegrees);
        double cos = Math.cos(radians);
        double sin = Math.sin(radians);

        return new MannequinOffset(x * cos - z * sin, y, x * sin + z * cos);
    }

    public @NotNull MannequinOffset scaledBy(double factor) {
        return new MannequinOffset(x * factor, y * factor, z * factor);
    }

    public @NotNull MannequinOffset translatedBy(@NotNull MannequinOffset other) {
        return new MannequinOffset(x + other.x, y + other.y, z + other.z);
    }

    /**
     * The "x y z" text that {@link #parseOffset} reads back, without a trailing ".0" on whole numbers.
     */
    public @NotNull String formatOffset() {
        return formatNumber(x) + " " + formatNumber(y) + " " + formatNumber(z);
    }

    private static String formatNumber(double value) {
        if (value == Math.rint(value) && Math.abs(value) < 1.0E9) {
            return String.format(Locale.ROOT, "%d", (long) value);
        }

        return String.format(Locale.ROOT, "%s", value);
    }
}