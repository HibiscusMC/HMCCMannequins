package com.hibiscusmc.hmccmannequins.hook.hmccosmetics;

import com.google.common.collect.ImmutableCollection;
import com.google.common.collect.ImmutableList;
import com.hibiscusmc.hmccmannequins.config.Settings;
import com.hibiscusmc.hmccmannequins.mannequin.MannequinAccess;
import com.hibiscusmc.hmccmannequins.mannequin.MannequinEquipment;
import com.hibiscusmc.hmccmannequins.mannequin.MannequinService;
import com.hibiscusmc.hmccmannequins.mannequin.PlacedMannequin;
import com.hibiscusmc.hmccosmetics.api.HMCCosmeticsAPI;
import com.hibiscusmc.hmccosmetics.cosmetic.Cosmetic;
import com.hibiscusmc.hmccosmetics.cosmetic.CosmeticHolder;
import com.hibiscusmc.hmccosmetics.cosmetic.CosmeticSlot;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import team.hypox.config.core.ConfigHolder;

/**
 * Lets the HMCCosmetics menus treat a mannequin like a cosmetic holder for one viewer. Every change is checked
 * against the viewer again, so a menu that stays open after the viewer lost access or walked away does nothing.
 * It never sends messages, because HMCCosmetics asks {@link #canEquipCosmetic} while it draws the menu.
 */
final class MannequinCosmeticHolder implements CosmeticHolder {
    private final PlacedMannequin mannequin;
    private final Player viewer;
    private final MannequinService service;
    private final MannequinAccess access;
    private final CosmeticsHook cosmeticsHook;
    private final ConfigHolder<Settings> settings;

    MannequinCosmeticHolder(
            PlacedMannequin mannequin,
            Player viewer,
            MannequinService service,
            MannequinAccess access,
            CosmeticsHook cosmeticsHook,
            ConfigHolder<Settings> settings
    ) {
        this.mannequin = mannequin;
        this.viewer = viewer;
        this.service = service;
        this.access = access;
        this.cosmeticsHook = cosmeticsHook;
        this.settings = settings;
    }

    @Override
    public @Nullable Cosmetic getCosmetic(@NotNull CosmeticSlot slot) {
        MannequinEquipment.Entry entry = service.readEquipment(mannequin).findEntry(slot.toString());

        return entry == null ? null : HMCCosmeticsAPI.getCosmetic(entry.cosmeticId());
    }

    @Override
    public @NotNull ImmutableCollection<Cosmetic> getCosmetics() {
        ImmutableList.Builder<Cosmetic> cosmetics = ImmutableList.builder();

        service.readEquipment(mannequin).entries().values().forEach(entry -> {
            Cosmetic cosmetic = HMCCosmeticsAPI.getCosmetic(entry.cosmeticId());

            if (cosmetic != null) {
                cosmetics.add(cosmetic);
            }
        });

        return cosmetics.build();
    }

    @Override
    public void addCosmetic(@NotNull Cosmetic cosmetic, @Nullable Color color) {
        if (!canViewerEdit() || !canEquipCosmetic(cosmetic, false)) {
            return;
        }

        if (color != null && !viewer.hasPermission(settings.get().dyePermission())) {
            return;
        }

        String colorHex = color == null ? null : MannequinEquipment.formatColor(color.asRGB());

        service.equipCosmetic(viewer, mannequin, cosmetic.getSlot().toString(), cosmetic.getId(), colorHex);
    }

    @Override
    public void removeCosmeticSlot(@NotNull CosmeticSlot slot) {
        if (canViewerEdit()) {
            service.unequipSlot(viewer, mannequin, slot.toString());
        }
    }

    @Override
    public boolean canEquipCosmetic(@NotNull Cosmetic cosmetic, boolean ignoreWardrobe) {
        return canViewerEdit()
                && cosmeticsHook.canPlayerEquip(viewer, cosmetic)
                && service.canEquip(mannequin, cosmetic.getSlot().toString());
    }

    @Override
    public boolean updateCosmetic(@NotNull CosmeticSlot slot) {
        if (!canViewerEdit()) {
            return false;
        }

        service.refreshMannequin(mannequin);

        return true;
    }

    @Override
    public boolean updateMovementCosmetic(@NotNull CosmeticSlot slot, Location from, Location to) {
        return false;
    }

    private boolean canViewerEdit() {
        return viewer.isOnline() && access.canEdit(viewer, mannequin);
    }
}