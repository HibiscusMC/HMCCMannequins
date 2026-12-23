package com.hibiscusmc.hmccmannequins.mannequin;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import team.unnamed.inject.Singleton;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Keeps a held right-click, which the client repeats, from placing and picking up in a loop. Call from the main
 * thread only.
 */
@Singleton
public final class MannequinClickCooldown {
    private static final int COOLDOWN_TICKS = 10;

    private final Map<Player, Integer> lastClickTicks
            = new WeakHashMap<>();

    /**
     * Starts the cooldown after a click that placed or picked up a mannequin.
     */
    public void startCooldown(@NotNull Player player) {
        lastClickTicks.put(player, Bukkit.getCurrentTick());
    }

    /**
     * @return true when the click has to be ignored, which also restarts the cooldown so a held button stays ignored
     */
    public boolean absorbRepeatedClick(@NotNull Player player) {
        Integer lastTick = lastClickTicks.get(player);

        if (lastTick == null || Bukkit.getCurrentTick() - lastTick > COOLDOWN_TICKS) {
            return false;
        }

        startCooldown(player);

        return true;
    }
}