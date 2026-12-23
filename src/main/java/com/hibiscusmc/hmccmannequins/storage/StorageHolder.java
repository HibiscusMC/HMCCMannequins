package com.hibiscusmc.hmccmannequins.storage;

import com.hibiscusmc.hmccmannequins.config.Settings;
import com.hibiscusmc.hmccmannequins.util.Logger;
import org.checkerframework.checker.nullness.qual.MonotonicNonNull;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import team.unnamed.inject.Singleton;

/**
 * Holds the active storage implementation and its lifecycle.
 */
@Singleton
public class StorageHolder {

    @MonotonicNonNull
    private Storage implementation;

    /**
     * @throws IllegalStateException if the storage has not been set yet
     */
    @NotNull
    @Contract(pure = true)
    public Storage get() {
        if (implementation == null) {
            throw new IllegalStateException("Storage has not been initialized yet.");
        }

        return implementation;
    }

    public void update(@NotNull Storage implementation) {
        this.implementation = implementation;
    }

    /**
     * Connects the storage set with {@link #update(Storage)}.
     *
     * @throws RuntimeException if the storage fails to initialize
     */
    public void initialize(@NotNull Settings.Storage config) {
        try {
            get().initialize(config);
        } catch (Exception exception) {
            throw new RuntimeException("Couldn't initialize " + get().name() + " storage", exception);
        }
    }

    public boolean isAvailable() {
        return implementation != null;
    }

    public void close() {
        if (implementation == null) {
            return;
        }

        try {
            implementation.close();
        } catch (RuntimeException exception) {
            Logger.error("Couldn't close the " + implementation.name() + " storage", exception);
        }
    }
}