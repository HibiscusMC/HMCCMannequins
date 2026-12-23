package com.hibiscusmc.hmccmannequins.storage;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Instant;
import java.util.UUID;

/**
 * A row of a placed mannequin. The owner is null for mannequins that belong to the server.
 */
public record StoredMannequin(
        @NotNull UUID id,
        @Nullable UUID owner,
        @NotNull String typeId,
        @NotNull String world,
        double x,
        double y,
        double z,
        @NotNull Instant placedAt
) {
}