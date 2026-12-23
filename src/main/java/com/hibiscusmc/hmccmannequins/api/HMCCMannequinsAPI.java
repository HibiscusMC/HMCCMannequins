package com.hibiscusmc.hmccmannequins.api;

import com.hibiscusmc.hmccmannequins.mannequin.MannequinEquipment;
import com.hibiscusmc.hmccmannequins.mannequin.MannequinPlacer;
import com.hibiscusmc.hmccmannequins.mannequin.MannequinService;
import com.hibiscusmc.hmccmannequins.mannequin.MannequinType;
import com.hibiscusmc.hmccmannequins.mannequin.MannequinTypes;
import com.hibiscusmc.hmccmannequins.mannequin.PlacedMannequin;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import team.unnamed.inject.Inject;
import team.unnamed.inject.Singleton;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * The public API of HMCCMannequins. Use {@link #instance()} while the plugin is enabled and call everything from
 * the main thread.
 */
@Singleton
public final class HMCCMannequinsAPI {
    private static HMCCMannequinsAPI instance;

    @Inject
    private MannequinService service;

    @Inject
    private MannequinPlacer placer;

    @Inject
    private MannequinTypes types;

    /**
     * @throws IllegalStateException if the plugin is not enabled
     */
    public static @NotNull HMCCMannequinsAPI instance() {
        if (instance == null) {
            throw new IllegalStateException("HMCCMannequins is not enabled.");
        }

        return instance;
    }

    /**
     * Set by the plugin when it enables and cleared with null when it disables.
     */
    public static void instance(@Nullable HMCCMannequinsAPI api) {
        instance = api;
    }

    /**
     * @param entity any entity of a mannequin: the base display, the hitbox, the figure or a cosmetic entity
     * @return the mannequin the entity belongs to, empty for other entities
     */
    public @NotNull Optional<PlacedMannequin> findMannequin(@Nullable Entity entity) {
        return service.findMannequin(entity);
    }

    public @NotNull Optional<PlacedMannequin> findMannequin(@NotNull UUID baseId) {
        return service.findMannequin(baseId);
    }

    /**
     * @return the worn cosmetic ids by canonical slot name, e.g. HELMET
     */
    public @NotNull Map<String, String> readCosmetics(@NotNull PlacedMannequin mannequin) {
        Map<String, String> worn = new LinkedHashMap<>();

        for (Map.Entry<String, MannequinEquipment.Entry> entry : service.readEquipment(mannequin).entries().entrySet()) {
            worn.put(entry.getKey(), entry.getValue().cosmeticId());
        }

        return worn;
    }

    /**
     * Puts a cosmetic on the mannequin without checking who owns it.
     *
     * @param player  the player to report in the event, may be null
     * @param colorHex the dye as RRGGBB, null for none
     * @return false when the slot is unknown or not allowed for the type, the mannequin is full or an event was cancelled
     */
    public boolean equipCosmetic(@Nullable Player player, @NotNull PlacedMannequin mannequin, @NotNull String slot, @NotNull String cosmeticId, @Nullable String colorHex) {
        return service.equipCosmetic(player, mannequin, slot, cosmeticId, colorHex);
    }

    /**
     * @return false when the slot is empty or an event was cancelled
     */
    public boolean unequipCosmetic(@Nullable Player player, @NotNull PlacedMannequin mannequin, @NotNull String slot) {
        return service.unequipSlot(player, mannequin, slot);
    }

    public @NotNull List<String> listTypeIds() {
        return types.listTypes().stream().map(MannequinType::id).toList();
    }

    /**
     * Gives the player the item of the type, dropping what doesn't fit.
     *
     * @return false when the type doesn't exist
     */
    public boolean giveItem(@NotNull Player player, @NotNull String typeId, int amount) {
        MannequinType type = types.findType(typeId);

        if (type == null) {
            return false;
        }

        placer.giveItem(player, type, amount);

        return true;
    }
}