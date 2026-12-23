package com.hibiscusmc.hmccmannequins.mannequin;

import org.bukkit.entity.ItemDisplay;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Set;
import java.util.UUID;

/**
 * A snapshot of a placed mannequin read from its base entity: the model {@link ItemDisplay} that holds the
 * persistent state. The type is null when it was removed from {@code mannequins.yml}.
 */
public record PlacedMannequin(
        @NotNull ItemDisplay base,
        @NotNull String typeId,
        @Nullable MannequinType type,
        @Nullable UUID owner,
        @NotNull Set<UUID> trusted
) {

    public @NotNull UUID baseId() {
        return base.getUniqueId();
    }

    public boolean isServerOwned() {
        return owner == null;
    }

    public boolean isOwnedBy(@NotNull UUID player) {
        return player.equals(owner);
    }

    public boolean isTrusted(@NotNull UUID player) {
        return trusted.contains(player);
    }
}