package com.hibiscusmc.hmccmannequins.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import team.hypox.config.core.ConfigLoader;
import team.hypox.config.yaml.YamlFormat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MannequinsTest {

    @TempDir
    private Path directory;

    private Mannequins loadMannequins() throws Exception {
        ConfigLoader loader = ConfigLoader.builder()
                .format(YamlFormat.create())
                .directory(directory)
                .build();

        return loader.load(Mannequins.class, "mannequins.yml").get();
    }

    private Map<String, Mannequins.Entry> loadEntries() throws Exception {
        return loadMannequins().mannequins();
    }

    @Test
    void writesTheDefaultSkins() throws Exception {
        loadMannequins();

        assertEquals(Map.of("steve", "MHF_Steve", "alex", "MHF_Alex"), loadMannequins().skins());
    }

    @Test
    void addsSkinsToAnExistingFile() throws Exception {
        Path file = directory.resolve("mannequins.yml");

        Files.writeString(file, "mannequins:\n  custom:\n    model:\n      skin: Notch\n");

        Mannequins loaded = loadMannequins();

        assertEquals("Notch", loaded.mannequins().get("custom").model().skin());
        assertEquals(List.of("steve", "alex"), List.copyOf(loaded.skins().keySet()));
        assertTrue(Files.readString(file).contains("MHF_Alex"));
    }

    @Test
    void writesTheDefaultTypes() throws Exception {
        loadEntries();

        Map<String, Mannequins.Entry> entries = loadEntries();

        assertEquals(List.of("armor_stand", "npc"), List.copyOf(entries.keySet()));
        assertEquals(Mannequins.Model.ModelType.ARMOR_STAND, entries.get("armor_stand").model().type());
        assertEquals(Mannequins.Model.ModelType.NPC, entries.get("npc").model().type());
        assertEquals("", entries.get("armor_stand").model().itemModel());
        assertEquals("", entries.get("npc").model().itemModel());
        assertEquals("PLAYER_HEAD", entries.get("npc").item().material());
    }

    @Test
    void loadsAnEntryWithoutATypeAsItem() throws Exception {
        Files.writeString(directory.resolve("mannequins.yml"),
                "mannequins:\n  custom:\n    model:\n      item-model: pack:statue\n");

        Mannequins.Model model = loadEntries().get("custom").model();

        assertEquals(Mannequins.Model.ModelType.ITEM, model.type());
        assertEquals("pack:statue", model.itemModel());
    }

    @Test
    void keepsAnExistingFileWithoutAddingTypes() throws Exception {
        Files.writeString(directory.resolve("mannequins.yml"), "mannequins:\n  custom:\n    max-cosmetics: 2\n");

        assertEquals(List.of("custom"), List.copyOf(loadEntries().keySet()));
    }
}