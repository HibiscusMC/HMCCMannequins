package com.hibiscusmc.hmccmannequins.storage.repository;

import com.hibiscusmc.hmccmannequins.storage.StoredMannequin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Asynchronous index of the placed mannequins. What a mannequin wears lives on its entity, not here.
 */
public interface MannequinRepository {

    /**
     * Adds the mannequin, or updates its row when it already exists.
     *
     * @return a future completing with true when a new row was added
     */
    @NotNull
    CompletableFuture<Boolean> insert(@NotNull StoredMannequin mannequin);

    /**
     * @return a future completing with true when a row was deleted
     */
    @NotNull
    CompletableFuture<Boolean> delete(@NotNull UUID id);

    @NotNull
    CompletableFuture<Integer> countByOwner(@NotNull UUID owner);

    @NotNull
    CompletableFuture<List<StoredMannequin>> listByOwner(@NotNull UUID owner);

    @NotNull
    CompletableFuture<@Nullable StoredMannequin> find(@NotNull UUID id);
}