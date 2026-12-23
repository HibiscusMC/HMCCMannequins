package com.hibiscusmc.hmccmannequins.mannequin;

import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Plain snapshot of an HMCCosmetics cosmetic so the renderer needs no HMCCosmetics types.
 * The balloon part is only present for balloon cosmetics.
 */
public record CosmeticView(
        @NotNull String id,
        @NotNull String slot,
        boolean dyeable,
        @Nullable ItemStack item,
        @Nullable Balloon balloon
) {
    /**
     * @param offset      world-axis offset from the wearer, HMCCosmetics' balloon-offset
     * @param showLead    whether HMCCosmetics draws a lead from the balloon to the wearer
     * @param modelEngine whether HMCCosmetics would render this balloon as a ModelEngine model
     */
    public record Balloon(@NotNull MannequinOffset offset, boolean showLead, boolean modelEngine) {
    }
}