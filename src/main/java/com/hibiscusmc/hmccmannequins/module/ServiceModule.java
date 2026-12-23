package com.hibiscusmc.hmccmannequins.module;

import com.hibiscusmc.hmccmannequins.service.CommandService;
import com.hibiscusmc.hmccmannequins.service.ConfigService;
import com.hibiscusmc.hmccmannequins.service.ListenerService;
import com.hibiscusmc.hmccmannequins.service.Service;
import com.hibiscusmc.hmccmannequins.service.StorageService;
import team.unnamed.inject.AbstractModule;

public class ServiceModule extends AbstractModule {

    @Override
    protected void configure() {
        multibind(Service.class)
                .asSet()
                .to(ConfigService.class)
                .to(StorageService.class)
                .to(CommandService.class)
                .to(ListenerService.class);
    }
}