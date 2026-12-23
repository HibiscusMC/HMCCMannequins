package com.hibiscusmc.hmccmannequins.hook.hmccosmetics;

import com.hibiscusmc.hmccmannequins.mannequin.CosmeticView;
import com.hibiscusmc.hmccmannequins.mannequin.MannequinOffset;
import com.hibiscusmc.hmccosmetics.api.HMCCosmeticsAPI;
import com.hibiscusmc.hmccosmetics.cosmetic.Cosmetic;
import com.hibiscusmc.hmccosmetics.cosmetic.Cosmetics;
import com.hibiscusmc.hmccosmetics.cosmetic.types.CosmeticBalloonType;
import com.hibiscusmc.hmccosmetics.gui.Menu;
import com.hibiscusmc.hmccosmetics.gui.Menus;
import com.hibiscusmc.hmccosmetics.user.CosmeticUser;
import me.lojosho.hibiscuscommons.hooks.Hooks;
import me.lojosho.hibiscuscommons.nms.NMSHandlers;
import org.bukkit.Color;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import team.unnamed.inject.Singleton;

import java.util.List;

/**
 * Every lookup into HMCCosmetics and HibiscusCommons that needs no mannequin.
 */
@Singleton
public final class CosmeticsHook {

    public @Nullable CosmeticView findCosmetic(@NotNull String cosmeticId) {
        Cosmetic cosmetic = HMCCosmeticsAPI.getCosmetic(cosmeticId);

        if (cosmetic == null) {
            return null;
        }

        CosmeticView.Balloon balloon = cosmetic instanceof CosmeticBalloonType balloonType ? describeBalloon(balloonType) : null;

        return new CosmeticView(cosmetic.getId(), cosmetic.getSlot().toString(), cosmetic.isDyeable(), cosmetic.getItem(), balloon);
    }

    public @NotNull List<String> listCosmeticIds() {
        return Cosmetics.keys().stream().sorted().toList();
    }

    public @NotNull ItemStack applyColor(@NotNull ItemStack item, @NotNull Color color) {
        return NMSHandlers.getHandler().getUtilHandler().setColor(item, color);
    }

    /**
     * Whether the player could wear the cosmetic themselves, which covers ownership and permission.
     */
    public boolean canPlayerEquip(@NotNull Player player, @NotNull Cosmetic cosmetic) {
        CosmeticUser user = HMCCosmeticsAPI.getUser(player.getUniqueId());

        return user != null && user.canEquipCosmetic(cosmetic, true);
    }

    /**
     * @return the menu with the id, null when it doesn't exist
     */
    public @Nullable Menu findMenu(@NotNull String menuId) {
        return Menus.getMenu(menuId);
    }

    public @Nullable Menu findDefaultMenu() {
        return Menus.getDefaultMenu();
    }

    private CosmeticView.Balloon describeBalloon(CosmeticBalloonType balloon) {
        Vector offset = balloon.getBalloonOffset();
        boolean modelEngine = balloon.getModelName() != null && Hooks.isActiveHook("ModelEngine");

        return new CosmeticView.Balloon(
                new MannequinOffset(offset.getX(), offset.getY(), offset.getZ()),
                balloon.isShowLead(),
                modelEngine
        );
    }
}