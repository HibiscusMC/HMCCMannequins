package com.hibiscusmc.hmccmannequins.mannequin;

import com.hibiscusmc.hmccmannequins.config.Settings;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.util.RayTraceResult;
import org.jetbrains.annotations.NotNull;
import team.hypox.config.core.ConfigHolder;
import team.unnamed.inject.Inject;
import team.unnamed.inject.Singleton;

import java.util.Optional;

/**
 * Finds the mannequin a player is looking at.
 */
@Singleton
public final class MannequinLookup {
    private static final double RAY_SIZE = 0.1;

    @Inject
    private ConfigHolder<Settings> settings;

    @Inject
    private MannequinEntityStore entityStore;

    @Inject
    private MannequinService service;

    /**
     * Traces from the eyes of the player up to the maximum edit distance and returns the first mannequin part it hits.
     */
    public @NotNull Optional<PlacedMannequin> findLookedAt(@NotNull Player player) {
        Location eyes = player.getEyeLocation();
        RayTraceResult result = player.getWorld().rayTrace(
                eyes,
                eyes.getDirection(),
                settings.get().maxEditDistance(),
                FluidCollisionMode.NEVER,
                true,
                RAY_SIZE,
                entity -> !entity.equals(player) && entityStore.isMannequinPart(entity)
        );

        Entity hit = result == null ? null : result.getHitEntity();

        return service.findMannequin(hit);
    }
}