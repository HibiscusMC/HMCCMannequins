package com.hibiscusmc.hmccmannequins.service;

import com.hibiscusmc.hmccmannequins.config.ConfigRegistry;
import com.hibiscusmc.hmccmannequins.mannequin.MannequinTypes;
import team.unnamed.inject.Inject;

public class ConfigService implements Service {

    @Inject
    private ConfigRegistry configRegistry;

    @Inject
    private MannequinTypes types;

    @Override
    public void start() {
        types.reloadTypes();
    }

    @Override
    public void reload() {
        configRegistry.reloadAll();
        types.reloadTypes();
    }

    @Override
    public void stop() {
    }
}