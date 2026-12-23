package com.hibiscusmc.hmccmannequins.storage.impl.remote;

import com.hibiscusmc.hmccmannequins.config.Settings;
import com.hibiscusmc.hmccmannequins.storage.impl.HikariStorage;
import com.zaxxer.hikari.HikariConfig;
import org.jetbrains.annotations.NotNull;

public class MariaDBStorage extends HikariStorage {

    @Override
    public @NotNull String name() {
        return "MariaDB";
    }

    @Override
    protected String dataSourceClassName() {
        return "org.mariadb.jdbc.MariaDbDataSource";
    }

    @Override
    protected void configureConnection(@NotNull HikariConfig config, @NotNull Settings.Storage storage) {
        config.addDataSourceProperty("url", "jdbc:mariadb://" + storage.host() + ":" + storage.port() + "/" + storage.database());
        config.addDataSourceProperty("user", storage.username());
        config.addDataSourceProperty("password", storage.password());
    }

    @Override
    protected void setup() {
        executeSchemaScript("mariadb");
    }
}