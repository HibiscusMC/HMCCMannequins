package com.hibiscusmc.hmccmannequins.module;

import com.hibiscusmc.hmccmannequins.config.ConfigRegistry;
import com.hibiscusmc.hmccmannequins.config.Mannequins;
import com.hibiscusmc.hmccmannequins.config.Messages;
import com.hibiscusmc.hmccmannequins.config.Settings;
import org.bukkit.plugin.Plugin;
import team.hypox.config.core.ConfigHolder;
import team.hypox.config.core.ConfigLoader;
import team.hypox.config.yaml.YamlFormat;
import team.unnamed.inject.AbstractModule;
import team.unnamed.inject.key.TypeReference;

import java.util.ArrayList;
import java.util.List;

public class ConfigModule extends AbstractModule {
    private final Plugin plugin;

    private final List<ConfigHolder<?>> holders = new ArrayList<>();

    private ConfigLoader loader;

    public ConfigModule(Plugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public void configure() {
        loader = ConfigLoader.builder()
                .format(YamlFormat.create())
                .directory(plugin.getDataFolder().toPath())
                .build();

        load(Settings.class, "config.yml");
        load(Messages.class, "messages.yml");
        load(Mannequins.class, "mannequins.yml");

        bind(ConfigRegistry.class).toInstance(new ConfigRegistry(holders));
    }

    private <T> void load(Class<T> type, String file) {
        ConfigHolder<T> holder = loader.load(type, file);

        holders.add(holder);

        bind(TypeReference.<ConfigHolder<T>>of(ConfigHolder.class, type)).toInstance(holder);
    }
}