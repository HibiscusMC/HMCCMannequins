package com.hibiscusmc.hmccmannequins.listener;

import com.hibiscusmc.hmccmannequins.mannequin.MannequinRegistry;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import team.unnamed.inject.Inject;
import team.unnamed.inject.Singleton;

@Singleton
public final class PlayerDataListener implements Listener {

    @Inject
    private MannequinRegistry registry;

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        registry.loadCount(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        registry.dropCount(event.getPlayer().getUniqueId());
    }
}