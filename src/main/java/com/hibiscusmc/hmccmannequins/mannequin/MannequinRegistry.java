package com.hibiscusmc.hmccmannequins.mannequin;

import com.hibiscusmc.hmccmannequins.storage.StorageHolder;
import com.hibiscusmc.hmccmannequins.storage.StoredMannequin;
import com.hibiscusmc.hmccmannequins.storage.repository.MannequinRepository;
import com.hibiscusmc.hmccmannequins.util.Logger;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import team.unnamed.inject.Inject;
import team.unnamed.inject.Singleton;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The database index of the placed mannequins and the per-owner counts that make the placement limit a
 * synchronous check. Counts are loaded for online players only. The entity data stays the source of truth.
 */
@Singleton
public final class MannequinRegistry {
    private final Map<UUID, Integer> counts
            = new ConcurrentHashMap<>();

    @Inject
    private StorageHolder storage;

    public void loadCount(@NotNull UUID owner) {
        repository().countByOwner(owner)
                .thenAccept(count -> counts.put(owner, count))
                .exceptionally(throwable -> logFailure("load the mannequin count of " + owner, throwable));
    }

    public void dropCount(@NotNull UUID owner) {
        counts.remove(owner);
    }

    /**
     * @return the number of mannequins of the player, empty while it is still loading
     */
    public @NotNull Optional<Integer> findCount(@NotNull UUID owner) {
        return Optional.ofNullable(counts.get(owner));
    }

    public @NotNull CompletableFuture<List<StoredMannequin>> listByOwner(@NotNull UUID owner) {
        return repository().listByOwner(owner);
    }

    /**
     * Counts the mannequin right away and saves its row in the background.
     */
    public void recordPlaced(@NotNull PlacedMannequin mannequin) {
        Location location = mannequin.base().getLocation();
        UUID owner = mannequin.owner();

        StoredMannequin row = new StoredMannequin(
                mannequin.baseId(),
                owner,
                mannequin.typeId(),
                location.getWorld().getName(),
                location.getX(),
                location.getY(),
                location.getZ(),
                Instant.now()
        );

        adjustCount(owner, 1);

        repository().insert(row).exceptionally(throwable -> {
            adjustCount(owner, -1);
            logFailure("save mannequin " + row.id(), throwable);

            return false;
        });
    }

    /**
     * Deletes the row in the background and lowers the count when there was one. Safe to call twice.
     */
    public void recordRemoved(@NotNull UUID baseId, @Nullable UUID owner) {
        repository().delete(baseId)
                .thenAccept(deleted -> {
                    if (deleted) {
                        adjustCount(owner, -1);
                    }
                })
                .exceptionally(throwable -> logFailure("delete mannequin " + baseId, throwable));
    }

    /**
     * Adds the row of a mannequin that has none, e.g. one that was restored from a backup.
     */
    public void reconcilePlaced(@NotNull PlacedMannequin mannequin) {
        Location location = mannequin.base().getLocation();
        UUID owner = mannequin.owner();

        StoredMannequin row = new StoredMannequin(
                mannequin.baseId(),
                owner,
                mannequin.typeId(),
                location.getWorld().getName(),
                location.getX(),
                location.getY(),
                location.getZ(),
                Instant.now()
        );

        repository().find(row.id())
                .thenCompose(existing -> existing == null ? repository().insert(row) : CompletableFuture.completedFuture(false))
                .thenAccept(inserted -> {
                    if (inserted) {
                        adjustCount(owner, 1);
                    }
                })
                .exceptionally(throwable -> logFailure("reconcile mannequin " + row.id(), throwable));
    }

    /**
     * Keeps the rows whose mannequin still exists and deletes the rows whose chunk is loaded with its entities but
     * has no such mannequin. Rows in unloaded chunks are kept. Call from the main thread.
     */
    public @NotNull List<StoredMannequin> removeStaleRows(@NotNull List<StoredMannequin> rows) {
        List<StoredMannequin> alive = new ArrayList<>();

        for (StoredMannequin row : rows) {
            if (isStale(row)) {
                recordRemoved(row.id(), row.owner());
                continue;
            }

            alive.add(row);
        }

        return alive;
    }

    private boolean isStale(StoredMannequin row) {
        World world = Bukkit.getWorld(row.world());

        if (world == null) {
            return false;
        }

        int chunkX = (int) Math.floor(row.x()) >> 4;
        int chunkZ = (int) Math.floor(row.z()) >> 4;
        boolean loaded = world.isChunkLoaded(chunkX, chunkZ) && world.getChunkAt(chunkX, chunkZ).isEntitiesLoaded();

        return loaded && Bukkit.getEntity(row.id()) == null;
    }

    private void adjustCount(@Nullable UUID owner, int delta) {
        if (owner == null) {
            return;
        }

        counts.computeIfPresent(owner, (key, count) -> Math.max(0, count + delta));
    }

    private MannequinRepository repository() {
        return storage.get().mannequins();
    }


    private Void logFailure(String action, Throwable throwable) {
        Logger.error("Couldn't " + action, throwable);

        return null;
    }
}