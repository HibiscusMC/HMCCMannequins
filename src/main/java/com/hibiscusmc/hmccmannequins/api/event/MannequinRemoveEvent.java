package com.hibiscusmc.hmccmannequins.api.event;

import com.hibiscusmc.hmccmannequins.mannequin.PlacedMannequin;
import lombok.AccessLevel;
import lombok.Getter;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Called before a mannequin is picked up or removed through the plugin. Cancel it to keep the mannequin.
 */
@Getter
public final class MannequinRemoveEvent extends Event implements Cancellable {
    private static final HandlerList HANDLERS = new HandlerList();

    private final Player player;
    private final PlacedMannequin mannequin;
    private final Reason reason;
    @Getter(AccessLevel.NONE)
    private boolean cancelled;

    /**
     * @param player the player who removes it, null when the API did
     */
    public MannequinRemoveEvent(@Nullable Player player, @NotNull PlacedMannequin mannequin, @NotNull Reason reason) {
        this.player = player;
        this.mannequin = mannequin;
        this.reason = reason;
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

    public enum Reason {
        PICKUP,
        COMMAND,
        API
    }
}