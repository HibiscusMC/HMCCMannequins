package com.hibiscusmc.hmccmannequins.storage.impl.local;

import com.hibiscusmc.hmccmannequins.config.Settings;
import com.hibiscusmc.hmccmannequins.storage.impl.HikariStorage;
import com.zaxxer.hikari.HikariConfig;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import team.unnamed.inject.Inject;

public class H2Storage extends HikariStorage {

    @Inject
    private Plugin plugin;

    @Override
    public @NotNull String name() {
        return "H2";
    }

    @Override
    protected String dataSourceClassName() {
        return "org.h2.jdbcx.JdbcDataSource";
    }

    @Override
    protected void configureConnection(@NotNull HikariConfig config, @NotNull Settings.Storage storage) {
        String path = plugin.getDataFolder().toPath().resolve(storage.database() + "-h2").toAbsolutePath().toString();

        config.addDataSourceProperty("URL", "jdbc:h2:" + path + ";MODE=MySQL;DATABASE_TO_LOWER=TRUE;CASE_INSENSITIVE_IDENTIFIERS=TRUE");
        config.addDataSourceProperty("user", "sa");
        config.addDataSourceProperty("password", "");
    }

    @Override
    protected void setup() {
        executeSchemaScript("h2");
    }
}