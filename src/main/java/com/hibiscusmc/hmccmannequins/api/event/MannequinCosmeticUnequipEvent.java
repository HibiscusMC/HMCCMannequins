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
 * Called before a cosmetic is taken off a mannequin. Cancel it to leave the mannequin as it is.
 */
@Getter
public final class MannequinCosmeticUnequipEvent extends Event implements Cancellable {
    private static final HandlerList HANDLERS = new HandlerList();

    private final Player player;
    private final PlacedMannequin mannequin;
    private final String cosmeticId;
    private final String slot;
    @Getter(AccessLevel.NONE)
    private boolean cancelled;

    /**
     * @param player the player who changes it, null when the API did
     * @param slot   the canonical slot name, e.g. HELMET
     */
    public MannequinCosmeticUnequipEvent(@Nullable Player player, @NotNull PlacedMannequin mannequin, @NotNull String cosmeticId, @NotNull String slot) {
        this.player = player;
        this.mannequin = mannequin;
        this.cosmeticId = cosmeticId;
        this.slot = slot;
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