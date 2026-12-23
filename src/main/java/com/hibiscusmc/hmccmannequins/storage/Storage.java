package com.hibiscusmc.hmccmannequins.storage;

import com.hibiscusmc.hmccmannequins.config.Settings;
import com.hibiscusmc.hmccmannequins.storage.repository.MannequinRepository;
import org.jetbrains.annotations.NotNull;

/**
 * The plugin's data persistence.
 */
public interface Storage {

    /**
     * The display name of the implementation, e.g. "H2".
     */
    @NotNull
    String name();

    /**
     * Connects and prepares the tables.
     *
     * @throws Exception if the connection or setup fails
     */
    void initialize(@NotNull Settings.Storage storage) throws Exception;

    /**
     * Finishes pending writes and closes the connections.
     */
    void close();

    @NotNull
    MannequinRepository mannequins();
}