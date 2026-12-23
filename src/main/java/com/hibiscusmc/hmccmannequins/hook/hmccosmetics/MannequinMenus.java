package com.hibiscusmc.hmccmannequins.hook.hmccosmetics;

import com.hibiscusmc.hmccmannequins.config.Messages;
import com.hibiscusmc.hmccmannequins.config.Settings;
import com.hibiscusmc.hmccmannequins.mannequin.MannequinAccess;
import com.hibiscusmc.hmccmannequins.mannequin.MannequinService;
import com.hibiscusmc.hmccmannequins.mannequin.PlacedMannequin;
import com.hibiscusmc.hmccmannequins.util.TextUtil;
import com.hibiscusmc.hmccosmetics.gui.Menu;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import team.hypox.config.core.ConfigHolder;
import team.unnamed.inject.Inject;
import team.unnamed.inject.Singleton;

/**
 * Opens the HMCCosmetics menus for a mannequin. The menu's own equip, unequip and dye clicks act on a
 * {@link MannequinCosmeticHolder} bound to the mannequin and the viewer.
 */
@Singleton
public final class MannequinMenus {

    @Inject
    private MannequinService service;

    @Inject
    private MannequinAccess access;

    @Inject
    private CosmeticsHook cosmeticsHook;

    @Inject
    private ConfigHolder<Settings> settings;

    @Inject
    private ConfigHolder<Messages> messages;

    @Inject
    private TextUtil text;

    /**
     * Opens the menu of the mannequin's type, else the default menu of the config, else HMCCosmetics' default one.
     */
    public void openMenu(@NotNull Player viewer, @NotNull PlacedMannequin mannequin) {
        Menu menu = resolveMenu(mannequin);

        if (menu == null) {
            text.send(viewer, messages.get().menuMissing());
            return;
        }

        menu.openMenu(viewer, new MannequinCosmeticHolder(mannequin, viewer, service, access, cosmeticsHook, settings));
    }

    private Menu resolveMenu(PlacedMannequin mannequin) {
        String typeMenu = mannequin.type() == null ? "" : mannequin.type().menu();

        if (!typeMenu.isEmpty()) {
            Menu menu = cosmeticsHook.findMenu(typeMenu);

            if (menu != null) {
                return menu;
            }
        }

        String configured = settings.get().defaultMenu();

        if (!configured.isEmpty()) {
            Menu menu = cosmeticsHook.findMenu(configured);

            if (menu != null) {
                return menu;
            }
        }

        return cosmeticsHook.findDefaultMenu();
    }
}