package com.hibiscusmc.hmccmannequins.storage.impl;

import com.hibiscusmc.hmccmannequins.config.Settings;
import com.hibiscusmc.hmccmannequins.storage.Storage;
import com.hibiscusmc.hmccmannequins.storage.repository.MannequinRepository;
import com.hibiscusmc.hmccmannequins.storage.repository.sql.SQLMannequinRepository;
import com.hibiscusmc.hmccmannequins.util.Logger;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * An SQL storage on a HikariCP connection pool. Queries run on a dedicated executor, off the main thread.
 */
public abstract class HikariStorage implements Storage {
    private static final long CLOSE_TIMEOUT_SECONDS = 30;

    private ExecutorService executor;

    private HikariDataSource dataSource;

    private MannequinRepository mannequins;

    /**
     * The fully qualified class name of the driver's data source.
     */
    protected abstract String dataSourceClassName();

    /**
     * Sets the connection URL and credentials on the pool.
     */
    protected abstract void configureConnection(@NotNull HikariConfig config, @NotNull Settings.Storage storage);

    /**
     * Creates the tables, called once the pool exists.
     */
    protected abstract void setup();

    public Connection getConnection() throws SQLException {
        if (dataSource == null) {
            throw new SQLException("DataSource not initialized.");
        }

        return dataSource.getConnection();
    }

    @Override
    public void initialize(@NotNull Settings.Storage storage) {
        HikariConfig config = new HikariConfig();

        config.setPoolName("hmccmannequins-storage");
        config.setDataSourceClassName(dataSourceClassName());
        config.setConnectionTimeout(TimeUnit.SECONDS.toMillis(5));
        config.setMaxLifetime(TimeUnit.MINUTES.toMillis(30));
        config.setMaximumPoolSize(6);
        config.setMinimumIdle(2);

        configureConnection(config, storage);

        this.dataSource = new HikariDataSource(config);

        setup();

        this.executor = Executors.newFixedThreadPool(4, task -> {
            Thread thread = new Thread(task, "hmccmannequins-storage");

            thread.setDaemon(true);

            return thread;
        });
        this.mannequins = new SQLMannequinRepository(this, executor);
    }

    @Override
    public void close() {
        if (executor != null) {
            executor.shutdown();

            try {
                if (!executor.awaitTermination(CLOSE_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                    Logger.warning("Pending database writes didn't finish within {}s, closing the connection pool anyway.", CLOSE_TIMEOUT_SECONDS);
                }
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
            }
        }

        if (dataSource != null) {
            dataSource.close();
        }
    }

    @NotNull
    @Override
    public MannequinRepository mannequins() {
        return mannequins;
    }

    /**
     * Runs the statements of {@code schemas/<name>.sql}, separated by semicolons.
     */
    protected void executeSchemaScript(@NotNull String schemaName) {
        String schema;

        try (InputStream raw = getClass().getClassLoader().getResourceAsStream("schemas/" + schemaName + ".sql")) {
            if (raw == null) {
                throw new IllegalStateException("Schema not found for database " + schemaName);
            }

            schema = new String(raw.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }

        try (Connection connection = getConnection()) {
            for (String rawStatement : schema.split(";")) {
                String statement = rawStatement.trim().replaceAll("\\s+", " ");

                if (statement.isEmpty()) {
                    continue;
                }

                try (PreparedStatement prepared = connection.prepareStatement(statement)) {
                    prepared.executeUpdate();
                }
            }
        } catch (SQLException exception) {
            throw new RuntimeException(exception);
        }
    }
}