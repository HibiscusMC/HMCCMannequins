package com.hibiscusmc.hmccmannequins.mannequin;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;
import java.util.regex.Pattern;

/**
 * What a mannequin wears: canonical slot name to cosmetic id and optional dye color. Encoded as
 * {@code SLOT=cosmeticId[:RRGGBB];...} so it can live in a single persistent data string.
 */
public final class MannequinEquipment {
    public static final List<String> ALL_SLOTS = List.of(
            "HELMET", "CHESTPLATE", "LEGGINGS", "BOOTS", "MAINHAND", "OFFHAND", "BACKPACK", "BALLOON"
    );

    private static final Map<String, String> SLOT_ALIASES = Map.of(
            "HEAD", "HELMET",
            "CHEST", "CHESTPLATE",
            "LEGS", "LEGGINGS",
            "FEET", "BOOTS",
            "HAND", "MAINHAND",
            "OFF_HAND", "OFFHAND"
    );
    private static final Pattern HEX_COLOR = Pattern.compile("[0-9A-F]{6}");

    private final Map<String, Entry> entries
            = new LinkedHashMap<>();

    public record Entry(@NotNull String cosmeticId, @Nullable String colorHex) {
    }

    public static @Nullable String normalizeSlot(@Nullable String name) {
        if (name == null) {
            return null;
        }

        String upper = name.trim().toUpperCase(Locale.ROOT);
        String canonical = SLOT_ALIASES.getOrDefault(upper, upper);

        return ALL_SLOTS.contains(canonical) ? canonical : null;
    }

    public static @NotNull String formatColor(int rgb) {
        return String.format(Locale.ROOT, "%06X", rgb & 0xFFFFFF);
    }

    /**
     * @return the color as uppercase RRGGBB, null when the text is not a hex color with an optional {@code #}
     */
    public static @Nullable String parseHexColor(@NotNull String input) {
        String digits = input.startsWith("#") ? input.substring(1) : input;
        String upper = digits.toUpperCase(Locale.ROOT);

        return HEX_COLOR.matcher(upper).matches() ? upper : null;
    }

    public static @NotNull MannequinEquipment decodeEquipment(@Nullable String encoded) {
        MannequinEquipment equipment = new MannequinEquipment();

        if (encoded == null || encoded.isBlank()) {
            return equipment;
        }

        for (String pair : encoded.split(";")) {
            int separator = pair.indexOf('=');
            String slot = separator < 0 ? null : normalizeSlot(pair.substring(0, separator));

            if (slot == null) {
                continue;
            }

            String value = pair.substring(separator + 1);
            int colorSeparator = value.lastIndexOf(':');
            String color = null;

            if (colorSeparator >= 0 && HEX_COLOR.matcher(value.substring(colorSeparator + 1)).matches()) {
                color = value.substring(colorSeparator + 1);
                value = value.substring(0, colorSeparator);
            }

            if (!value.isEmpty()) {
                equipment.entries.put(slot, new Entry(value, color));
            }
        }

        return equipment;
    }

    public @NotNull String encodeEquipment() {
        StringBuilder encoded = new StringBuilder();

        entries.forEach((slot, entry) -> {
            if (!encoded.isEmpty()) {
                encoded.append(';');
            }

            encoded.append(slot).append('=').append(entry.cosmeticId());

            if (entry.colorHex() != null) {
                encoded.append(':').append(entry.colorHex());
            }
        });

        return encoded.toString();
    }

    public @NotNull Map<String, Entry> entries() {
        return Collections.unmodifiableMap(entries);
    }

    public @Nullable Entry findEntry(String slot) {
        return entries.get(slot);
    }

    public boolean isEmpty() {
        return entries.isEmpty();
    }

    /**
     * Replacing the cosmetic of an occupied slot is always allowed; a new slot needs room under the limit.
     * Only entries accepted by {@code stillExists} count toward the limit, so cosmetics that were removed
     * from HMCCosmetics don't block new ones.
     */
    public boolean canEquip(String slot, int maxCosmetics, Predicate<Entry> stillExists) {
        if (entries.containsKey(slot) || maxCosmetics < 0) {
            return true;
        }

        return entries.values().stream().filter(stillExists).count() < maxCosmetics;
    }

    public void equipSlot(String slot, String cosmeticId, @Nullable String colorHex) {
        entries.put(slot, new Entry(cosmeticId, colorHex));
    }

    public void clearSlot(String slot) {
        entries.remove(slot);
    }
}