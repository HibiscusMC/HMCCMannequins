package com.hibiscusmc.hmccmannequins.mannequin;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MannequinTypesTest {

    @Test
    void acceptsBothSlotStyles() {
        List<String> unknown = new ArrayList<>();
        Set<String> slots = MannequinTypes.resolveSlots(List.of("helmet", "HAND", "Backpack", "off_hand"), unknown::add);

        assertEquals(Set.of("HELMET", "MAINHAND", "BACKPACK", "OFFHAND"), slots);
        assertTrue(unknown.isEmpty());
    }

    @Test
    void reportsUnknownSlotsAndKeepsTheValidOnes() {
        List<String> unknown = new ArrayList<>();
        Set<String> slots = MannequinTypes.resolveSlots(List.of("HELMET", "WINGS"), unknown::add);

        assertEquals(Set.of("HELMET"), slots);
        assertEquals(List.of("WINGS"), unknown);
    }

    @Test
    void trimsSkinNamesAndTreatsBlankAsNone() {
        List<String> invalid = new ArrayList<>();

        assertEquals(new MannequinSkin("Notch_1", null), MannequinTypes.resolveSkin(" Notch_1 ", Map.of(), invalid::add));
        assertNull(MannequinTypes.resolveSkin("  ", Map.of(), invalid::add));
        assertTrue(invalid.isEmpty());
    }

    @Test
    void reportsInvalidTypeSkins() {
        List<String> invalid = new ArrayList<>();

        assertNull(MannequinTypes.resolveSkin("not a name", Map.of(), invalid::add));
        assertNull(MannequinTypes.resolveSkin("seventeen_letters", Map.of(), invalid::add));
        assertEquals(List.of("not a name", "seventeen_letters"), invalid);
    }

    @Test
    void prefersSkinIdOverPlayerName() {
        Map<String, MannequinSkin> skins = Map.of("steve", new MannequinSkin("MHF_Steve", null));

        assertEquals(skins.get("steve"), MannequinTypes.resolveSkin("Steve", skins, value -> {
        }));
    }

    @Test
    void lowerCasesSkinIdsAndSkipsInvalidSkins() {
        List<String> invalid = new ArrayList<>();
        Map<String, MannequinSkin> skins = MannequinTypes.resolveSkins(
                Map.of("Guard", "MHF_Alex", "broken", "not a skin"),
                invalid::add
        );

        assertEquals(Map.of("guard", new MannequinSkin("MHF_Alex", null)), skins);
        assertEquals(List.of("broken"), invalid);
    }

    @Test
    void fallsBackToEverySlotWhenNoneIsValid() {
        Set<String> slots = MannequinTypes.resolveSlots(List.of("WINGS"), name -> {
        });

        assertEquals(Set.copyOf(MannequinEquipment.ALL_SLOTS), slots);
    }
}