package com.hibiscusmc.hmccmannequins.module;

import com.hibiscusmc.hmccmannequins.command.CommandClass;
import com.hibiscusmc.hmccmannequins.command.MannequinsCommand;
import team.unnamed.inject.AbstractModule;

public class CommandModule extends AbstractModule {

    @Override
    protected void configure() {
        multibind(CommandClass.class)
                .asSet()
                .to(MannequinsCommand.class);
    }
}