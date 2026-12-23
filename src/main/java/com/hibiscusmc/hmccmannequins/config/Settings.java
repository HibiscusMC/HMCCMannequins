package com.hibiscusmc.hmccmannequins.config;

import lombok.Getter;
import team.hypox.config.core.annotation.Comment;
import team.hypox.config.core.annotation.Config;
import team.hypox.config.core.annotation.Key;
import team.hypox.config.core.annotation.Section;

import java.util.ArrayList;
import java.util.List;

@Getter
@Config
@SuppressWarnings({"FieldMayBeFinal"})
public class Settings {

    @Comment("HMCCosmetics menu opened on mannequins. Empty uses the HMCCosmetics default menu.")
    private String defaultMenu = "";

    @Comment("Players further away than this can't edit a mannequin.")
    private double maxEditDistance = 8.0;

    @Comment("Placed mannequins turn in steps of this many degrees. 0 for free rotation.")
    private int rotationStep = 45;

    @Comment("Worlds where mannequins can't be placed.")
    private List<String> disabledWorlds = new ArrayList<>();

    @Comment("Permission needed to dye cosmetics on a mannequin. Empty for none.")
    private String dyePermission = "hmccosmetics.cmd.dye";

    private Limits limits = new Limits();

    private Storage storage = new Storage();

    @Getter
    @Section
    @SuppressWarnings({"FieldMayBeFinal"})
    public static class Limits {

        @Key("default")
        @Comment("Mannequins every player may place. -1 for no limit. Permissions hmccmannequins.limit.<n> raise it.")
        private int defaultAmount = 3;

        @Comment("true adds the permission limits to the default, false only uses the highest one.")
        private boolean stack = false;
    }

    @Getter
    @Section
    @SuppressWarnings({"FieldMayBeFinal"})
    public static class Storage {

        @Comment("H2 (local file, no setup) or MARIADB (uses the fields below).")
        private StorageMethod method = StorageMethod.H2;

        private String host = "localhost";

        private int port = 3306;

        @Comment("Name of the database, also the name of the H2 file.")
        private String database = "hmccmannequins";

        private String username = "root";

        private String password = "";

        public enum StorageMethod {
            H2,
            MARIADB
        }
    }
}