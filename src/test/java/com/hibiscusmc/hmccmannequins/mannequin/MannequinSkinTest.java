package com.hibiscusmc.hmccmannequins.mannequin;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;

import static com.hibiscusmc.hmccmannequins.mannequin.MannequinSkin.chooseSkin;
import static com.hibiscusmc.hmccmannequins.mannequin.MannequinSkin.encodeChoice;
import static com.hibiscusmc.hmccmannequins.mannequin.MannequinSkin.isDirectTexture;
import static com.hibiscusmc.hmccmannequins.mannequin.MannequinSkin.parseSkin;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MannequinSkinTest {
    private static final String URL = "http://textures.minecraft.net/texture/0a1b2c";
    private static final MannequinSkin ALEX = new MannequinSkin("MHF_Alex", null);
    private static final MannequinSkin STEVE = new MannequinSkin("MHF_Steve", null);
    private static final Map<String, MannequinSkin> SKINS = Map.of("alex", ALEX);

    private static String encodeBase64(String text) {
        return Base64.getEncoder().encodeToString(text.getBytes(StandardCharsets.UTF_8));
    }

    private static String textureJson(String url) {
        return "{\"textures\":{\"SKIN\":{\"url\":\"" + url + "\"}}}";
    }

    @Test
    void parsesPlayerName() {
        assertEquals(new MannequinSkin("MHF_Steve", null), parseSkin(" MHF_Steve "));
    }

    @Test
    void parsesTextureValue() {
        String value = encodeBase64(textureJson(URL));

        assertEquals(new MannequinSkin(null, value), parseSkin(value));
    }

    @Test
    void convertsTextureUrlToValue() {
        assertEquals(new MannequinSkin(null, encodeBase64(textureJson(URL))), parseSkin(URL));
    }

    @Test
    void rejectsInvalidSkins() {
        assertNull(parseSkin(null));
        assertNull(parseSkin(" "));
        assertNull(parseSkin("not a name"));
        assertNull(parseSkin("https://example.com/texture/0a1b2c"));
        assertNull(parseSkin(encodeBase64("not json at all")));
        assertNull(parseSkin(encodeBase64("{\"textures\":{}}")));
        assertNull(parseSkin(encodeBase64("{\"textures\":{\"SKIN\":{\"url\":{}}}}")));
        assertNull(parseSkin(encodeBase64(textureJson("http://example.com/texture/0a1b2c"))));
    }

    @Test
    void chosenSkinWinsOverTypeSkinWhileItExists() {
        assertEquals(ALEX, chooseSkin("Alex", SKINS, STEVE));
        assertEquals(STEVE, chooseSkin(null, SKINS, STEVE));
    }

    @Test
    void removedIdFallsThroughInsteadOfBecomingPlayerName() {
        assertEquals(STEVE, chooseSkin("removed", SKINS, STEVE));
        assertNull(chooseSkin("removed", SKINS, null));
    }

    @Test
    void readsPrefixedChoicesAsSkins() {
        assertEquals(parseSkin(URL), chooseSkin("custom:" + URL, SKINS, STEVE));
        assertEquals(new MannequinSkin("alex", null), chooseSkin("custom:alex", SKINS, STEVE));
        assertEquals(STEVE, chooseSkin("custom:not a skin", SKINS, STEVE));
    }

    @Test
    void encodesConfiguredIdBeforeReadingInputAsSkin() {
        assertEquals("alex", encodeChoice(" ALEX ", SKINS));
        assertEquals("custom:Notch", encodeChoice("Notch", SKINS));
        assertEquals("custom:" + URL, encodeChoice(URL, SKINS));
        assertNull(encodeChoice("not a skin", SKINS));
    }

    @Test
    void keepsCaseOfDirectTextureValues() {
        String value = encodeBase64(textureJson(URL));
        String choice = encodeChoice(value, SKINS);

        assertEquals("custom:" + value, choice);
        assertEquals(new MannequinSkin(null, value), chooseSkin(choice, SKINS, STEVE));
    }

    @Test
    void onlyDirectTexturesAreHiddenFromPlayers() {
        assertTrue(isDirectTexture("custom:" + URL));
        assertFalse(isDirectTexture("custom:Notch"));
        assertFalse(isDirectTexture("alex"));
    }
}