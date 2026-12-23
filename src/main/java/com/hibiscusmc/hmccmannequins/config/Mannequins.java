package com.hibiscusmc.hmccmannequins.config;

import com.hibiscusmc.hmccmannequins.mannequin.MannequinEquipment;
import lombok.Getter;
import team.hypox.config.core.annotation.Comment;
import team.hypox.config.core.annotation.Config;
import team.hypox.config.core.annotation.Section;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Getter
@Config
@SuppressWarnings({"FieldMayBeFinal"})
public class Mannequins {

    @Comment("Mannequin types by id. Players need hmccmannequins.type.<id> to place and edit one.")
    private Map<String, Entry> mannequins = defaultEntries();

    @Comment("NPC skins by id: a player name, a texture value or a textures.minecraft.net URL.")
    private Map<String, String> skins = defaultSkins();

    private static Map<String, String> defaultSkins() {
        Map<String, String> skins = new LinkedHashMap<>();

        skins.put("steve", "MHF_Steve");
        skins.put("alex", "MHF_Alex");

        return skins;
    }

    private static Map<String, Entry> defaultEntries() {
        Map<String, Entry> entries = new LinkedHashMap<>();

        entries.put("armor_stand", createEntry("ARMOR_STAND", "Armor Stand Mannequin", Model.ModelType.ARMOR_STAND));
        entries.put("npc", createEntry("PLAYER_HEAD", "NPC Mannequin", Model.ModelType.NPC));

        return entries;
    }

    private static Entry createEntry(String material, String name, Model.ModelType type) {
        Entry entry = new Entry();

        entry.item.material = material;
        entry.item.name = "<white>" + name;
        entry.model.type = type;

        return entry;
    }

    @Getter
    @Section
    @SuppressWarnings({"FieldMayBeFinal"})
    public static class Entry {

        private boolean enabled = true;

        @Comment("The item players place.")
        private Item item = new Item();

        @Comment("What stands in the world.")
        private Model model = new Model();

        private Hitbox hitbox = new Hitbox();

        @Comment("Cosmetic slots it can wear: HELMET, CHESTPLATE, LEGGINGS, BOOTS, MAINHAND, OFFHAND, BACKPACK, BALLOON. HEAD, CHEST, LEGS, FEET and HAND work too.")
        private List<String> allowedSlots = new ArrayList<>(MannequinEquipment.ALL_SLOTS);

        @Comment("Most cosmetics worn at once. -1 for no limit.")
        private int maxCosmetics = -1;

        @Comment("HMCCosmetics menu id opened on this type. Empty uses the default menu.")
        private String menu = "";

        @Comment("How worn cosmetics sit on the model.")
        private Cosmetics cosmetics = new Cosmetics();
    }

    @Getter
    @Section
    @SuppressWarnings({"FieldMayBeFinal"})
    public static class Item {

        private String material = "ARMOR_STAND";

        private String name = "<white>Mannequin";

        private List<String> lore = new ArrayList<>();

        @Comment("namespace:key of an item model, empty for none.")
        private String itemModel = "";

        @Comment("0 for none.")
        private int customModelData = 0;
    }

    @Getter
    @Section
    @SuppressWarnings({"FieldMayBeFinal"})
    public static class Model {

        public enum ModelType {
            ITEM,
            ARMOR_STAND,
            NPC
        }

        @Comment("ITEM shows the item below, ARMOR_STAND and NPC need no resource pack.")
        private ModelType type = ModelType.ITEM;

        @Comment("NPC only. A skin id, player name, texture value or texture URL. Empty uses the owner's skin.")
        private String skin = "";

        @Comment("material to offset are for ITEM only, the cosmetics section sizes and places the others.")
        private String material = "ARMOR_STAND";

        @Comment("namespace:key, empty for none.")
        private String itemModel = "";

        @Comment("0 for none.")
        private int customModelData = 0;

        private double scale = 1.0;

        @Comment("x y z from the spot it was placed on. +z is the way it faces.")
        private String offset = "0 0.5 0";
    }

    @Getter
    @Section
    @SuppressWarnings({"FieldMayBeFinal"})
    public static class Hitbox {

        private double width = 0.8;

        private double height = 2.0;
    }

    @Getter
    @Section
    @SuppressWarnings({"FieldMayBeFinal"})
    public static class Cosmetics {

        private double scale = 1.0;

        @Comment("Degrees added to the facing if worn cosmetics face the wrong way.")
        private float yawOffset = 0.0f;

        @Comment("x y z of the worn figure from the spot it was placed on.")
        private String offset = "0 0 0";

        @Comment("x y z from the worn figure.")
        private String backpackOffset = "0 2 0";

        @Comment("x y z added to the balloon offset of the cosmetic.")
        private String balloonOffset = "0 0 0";

        private double balloonScale = 1.0;
    }
}