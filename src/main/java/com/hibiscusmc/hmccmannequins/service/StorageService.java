package com.hibiscusmc.hmccmannequins.service;

import com.hibiscusmc.hmccmannequins.config.Settings;
import com.hibiscusmc.hmccmannequins.mannequin.MannequinRegistry;
import com.hibiscusmc.hmccmannequins.storage.Storage;
import com.hibiscusmc.hmccmannequins.storage.StorageHolder;
import com.hibiscusmc.hmccmannequins.storage.impl.local.H2Storage;
import com.hibiscusmc.hmccmannequins.storage.impl.remote.MariaDBStorage;
import com.hibiscusmc.hmccmannequins.util.Logger;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import team.hypox.config.core.ConfigHolder;
import team.unnamed.inject.Inject;
import team.unnamed.inject.Injector;

public class StorageService implements Service {

    @Inject
    private ConfigHolder<Settings> settings;

    @Inject
    private StorageHolder holder;

    @Inject
    private Injector injector;

    @Inject
    private MannequinRegistry registry;

    @Override
    public void start() {
        Settings.Storage storage = settings.get().storage();
        Storage implementation = switch (storage.method()) {
            case H2 -> injector.getInstance(H2Storage.class);
            case MARIADB -> injector.getInstance(MariaDBStorage.class);
        };

        holder.update(implementation);
        Logger.log("Using {} for storage.", implementation.name());
        holder.initialize(storage);

        for (Player player : Bukkit.getOnlinePlayers()) {
            registry.loadCount(player.getUniqueId());
        }
    }

    @Override
    public void reload() {
    }

    @Override
    public void stop() {
        holder.close();
    }
}