package com.hibiscusmc.hmccmannequins.module;

import com.hibiscusmc.hmccmannequins.listener.MannequinEntityListener;
import com.hibiscusmc.hmccmannequins.listener.MannequinPlaceListener;
import com.hibiscusmc.hmccmannequins.listener.PlayerDataListener;
import org.bukkit.event.Listener;
import team.unnamed.inject.AbstractModule;

public class ListenerModule extends AbstractModule {

    @Override
    protected void configure() {
        multibind(Listener.class)
                .asSet()
                .to(MannequinPlaceListener.class)
                .to(MannequinEntityListener.class)
                .to(PlayerDataListener.class);
    }
}