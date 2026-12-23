package com.hibiscusmc.hmccmannequins.service;

import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;
import team.unnamed.inject.Inject;

import java.util.Set;

public class ListenerService implements Service {

    @Inject
    private Set<Listener> listeners;

    @Inject
    private Plugin plugin;

    @Override
    public void start() {
        for (Listener listener : listeners) {
            plugin.getServer().getPluginManager().registerEvents(listener, plugin);
        }
    }

    @Override
    public void reload() {
    }

    @Override
    public void stop() {
        HandlerList.unregisterAll(plugin);
    }
}