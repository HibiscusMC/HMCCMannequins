package com.hibiscusmc.hmccmannequins.api.event;

import com.hibiscusmc.hmccmannequins.mannequin.MannequinType;
import lombok.AccessLevel;
import lombok.Getter;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Called before a mannequin is placed, after the built-in checks passed. Cancel it to stop the placement.
 */
@Getter
public final class MannequinPlaceEvent extends Event implements Cancellable {
    private static final HandlerList HANDLERS = new HandlerList();

    private final Player player;
    private final MannequinType type;
    private final Location location;
    private final UUID owner;
    @Getter(AccessLevel.NONE)
    private boolean cancelled;

    /**
     * @param player the player who places it, null when the API placed it
     * @param owner  the owner of the mannequin, null for a mannequin of the server
     */
    public MannequinPlaceEvent(@Nullable Player player, @NotNull MannequinType type, @NotNull Location location, @Nullable UUID owner) {
        this.player = player;
        this.type = type;
        this.location = location;
        this.owner = owner;
    }

    public static @NotNull HandlerList getHandlerList() {
        return HANDLERS;
    }

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Override
    public void setCancelled(boolean cancelled) {
        this.cancelled = cancelled;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }
}