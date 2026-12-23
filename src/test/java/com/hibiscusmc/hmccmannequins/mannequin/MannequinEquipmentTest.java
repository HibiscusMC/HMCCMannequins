package com.hibiscusmc.hmccmannequins.mannequin;

import org.junit.jupiter.api.Test;

import static com.hibiscusmc.hmccmannequins.mannequin.MannequinEquipment.decodeEquipment;
import static com.hibiscusmc.hmccmannequins.mannequin.MannequinEquipment.formatColor;
import static com.hibiscusmc.hmccmannequins.mannequin.MannequinEquipment.normalizeSlot;
import static com.hibiscusmc.hmccmannequins.mannequin.MannequinEquipment.parseHexColor;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MannequinEquipmentTest {

    private static MannequinEquipment crownAndWings() {
        MannequinEquipment equipment = new MannequinEquipment();

        equipment.equipSlot("HELMET", "crown", null);
        equipment.equipSlot("BACKPACK", "wings", "FF8800");

        return equipment;
    }

    @Test
    void normalizesSlotAliasesCaseAndWhitespace() {
        assertEquals("HELMET", normalizeSlot("head"));
        assertEquals("CHESTPLATE", normalizeSlot("CHEST"));
        assertEquals("LEGGINGS", normalizeSlot("legs"));
        assertEquals("BOOTS", normalizeSlot("Feet"));
        assertEquals("MAINHAND", normalizeSlot("HAND"));
        assertEquals("OFFHAND", normalizeSlot("off_hand"));
        assertEquals("OFFHAND", normalizeSlot("OFFHAND"));
        assertEquals("BALLOON", normalizeSlot(" balloon "));
    }

    @Test
    void normalizeSlotReturnsNullForUnknownOrMissingName() {
        assertNull(normalizeSlot("TAIL"));
        assertNull(normalizeSlot(null));
    }

    @Test
    void encodesEntriesInEquipOrderWithOptionalColor() {
        MannequinEquipment equipment = new MannequinEquipment();

        assertTrue(equipment.isEmpty());

        equipment.equipSlot("HELMET", "crown", null);
        equipment.equipSlot("BACKPACK", "wings", "FF8800");

        assertEquals("HELMET=crown;BACKPACK=wings:FF8800", equipment.encodeEquipment());
    }

    @Test
    void decodingEncodedEquipmentRestoresEntries() {
        MannequinEquipment equipment = crownAndWings();

        MannequinEquipment decoded = decodeEquipment(equipment.encodeEquipment());

        assertEquals(equipment.entries(), decoded.entries());
        assertEquals("FF8800", decoded.findEntry("BACKPACK").colorHex());
        assertNull(decoded.findEntry("HELMET").colorHex());
    }

    @Test
    void decodingSkipsMalformedPairsAndKeepsNonColorSuffixInId() {
        MannequinEquipment decoded = decodeEquipment("garbage;HEAD=a:b;=x;BOOTS=");

        assertEquals(1, decoded.entries().size());
        assertEquals("a:b", decoded.findEntry("HELMET").cosmeticId());
    }

    @Test
    void decodingNullOrEmptyTextGivesEmptyEquipment() {
        assertTrue(decodeEquipment(null).isEmpty());
        assertTrue(decodeEquipment("").isEmpty());
    }

    @Test
    void allowsReplacingOccupiedSlotAndAnySlotWithoutLimit() {
        MannequinEquipment equipment = crownAndWings();

        assertTrue(equipment.canEquip("HELMET", 2, entry -> true));
        assertTrue(equipment.canEquip("BOOTS", -1, entry -> true));
        assertTrue(equipment.canEquip("HELMET", 1, entry -> false));
    }

    @Test
    void newSlotNeedsRoomUnderLimit() {
        MannequinEquipment equipment = crownAndWings();

        assertFalse(equipment.canEquip("BOOTS", 2, entry -> true));
        assertTrue(equipment.canEquip("BOOTS", 3, entry -> true));
        assertFalse(equipment.canEquip("BOOTS", 0, entry -> true));
        assertFalse(equipment.canEquip("BOOTS", 1, entry -> true));
    }

    @Test
    void entriesRejectedByStillExistsDoNotCountTowardLimit() {
        MannequinEquipment equipment = crownAndWings();

        assertTrue(equipment.canEquip("BOOTS", 2, entry -> !entry.cosmeticId().equals("crown")));
    }

    @Test
    void equippingOccupiedSlotReplacesEntry() {
        MannequinEquipment equipment = crownAndWings();

        equipment.equipSlot("HELMET", "hat", "00FF00");

        assertEquals("hat", equipment.findEntry("HELMET").cosmeticId());
        assertEquals("00FF00", equipment.findEntry("HELMET").colorHex());
    }

    @Test
    void clearingEverySlotLeavesEquipmentEmpty() {
        MannequinEquipment equipment = crownAndWings();

        equipment.clearSlot("HELMET");
        equipment.clearSlot("BACKPACK");

        assertTrue(equipment.isEmpty());
    }

    @Test
    void formatsColorAsSixUppercaseHexDigits() {
        assertEquals("00FF0A", formatColor(0xFF0A));
    }

    @Test
    void parsesHexColorInAnyCaseWithOptionalHash() {
        assertEquals("FF8800", parseHexColor("FF8800"));
        assertEquals("FF8800", parseHexColor("#ff8800"));
        assertEquals("00ABCD", parseHexColor("00aBcD"));
    }

    @Test
    void parseHexColorReturnsNullForInvalidText() {
        assertNull(parseHexColor(""));
        assertNull(parseHexColor("#"));
        assertNull(parseHexColor("FF880"));
        assertNull(parseHexColor("FF88000"));
        assertNull(parseHexColor("##FF8800"));
        assertNull(parseHexColor("GG8800"));
    }
}