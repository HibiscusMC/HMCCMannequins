package com.hibiscusmc.hmccmannequins.mannequin;

import com.hibiscusmc.hmccmannequins.hook.hmccosmetics.CosmeticsHook;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import team.unnamed.inject.Inject;
import team.unnamed.inject.Singleton;

/**
 * Builds the item shown for a cosmetic on a mannequin, the player-less counterpart of
 * HMCCosmetics' CosmeticUser#getUserCosmeticItem.
 */
@Singleton
public final class CosmeticItemBuilder {

    @Inject
    private CosmeticsHook cosmeticsHook;

    public @Nullable ItemStack buildDisplayedItem(@NotNull CosmeticView cosmetic, @Nullable String colorHex) {
        ItemStack item = cosmetic.item();

        if (item == null || item.getType() == Material.AIR) {
            return null;
        }

        ItemStack displayed = item.clone();

        if (cosmetic.dyeable() && colorHex != null) {
            return cosmeticsHook.applyColor(displayed, Color.fromRGB(Integer.parseInt(colorHex, 16)));
        }

        return displayed;
    }
}