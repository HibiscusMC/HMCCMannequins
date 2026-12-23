package com.hibiscusmc.hmccmannequins.listener;

import com.hibiscusmc.hmccmannequins.mannequin.MannequinClickCooldown;
import com.hibiscusmc.hmccmannequins.mannequin.MannequinItems;
import com.hibiscusmc.hmccmannequins.mannequin.MannequinPlacer;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEvent;
import team.unnamed.inject.Inject;
import team.unnamed.inject.Singleton;

@Singleton
public final class MannequinPlaceListener implements Listener {

    @Inject
    private MannequinItems items;

    @Inject
    private MannequinPlacer placer;

    @Inject
    private MannequinClickCooldown clickCooldown;

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getHand() == null) {
            return;
        }

        String typeId = items.readTypeId(event.getItem());
        Block clicked = event.getClickedBlock();
        Player player = event.getPlayer();

        if (typeId == null || clicked == null) {
            return;
        }

        if (clicked.getType().isInteractable() && !player.isSneaking()) {
            return;
        }

        event.setCancelled(true);

        if (clickCooldown.absorbRepeatedClick(player)) {
            return;
        }

        if (placer.placeFromItem(player, typeId, event.getHand(), clicked, event.getBlockFace())) {
            clickCooldown.startCooldown(player);
        }
    }
}