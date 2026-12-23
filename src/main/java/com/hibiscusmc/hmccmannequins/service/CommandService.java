package com.hibiscusmc.hmccmannequins.service;

import com.hibiscusmc.hmccmannequins.command.CommandClass;
import com.hibiscusmc.hmccmannequins.command.CommandMessages;
import com.hibiscusmc.hmccmannequins.command.argument.CosmeticId;
import com.hibiscusmc.hmccmannequins.hook.hmccosmetics.CosmeticsHook;
import com.hibiscusmc.hmccmannequins.mannequin.MannequinType;
import com.hibiscusmc.hmccmannequins.mannequin.MannequinTypes;
import org.bukkit.plugin.Plugin;
import team.hypox.command.core.argument.ArgumentParsers;
import team.hypox.command.paper.PaperCommandManager;
import team.unnamed.inject.Inject;
import team.unnamed.inject.Injector;

import java.util.Set;

public class CommandService implements Service {

    @Inject
    private Plugin plugin;

    @Inject
    private Injector moduleInjector;

    @Inject
    private Set<CommandClass> commands;

    @Inject
    private CommandMessages commandMessages;

    @Inject
    private MannequinTypes types;

    @Inject
    private CosmeticsHook cosmeticsHook;

    @Override
    public void start() {
        PaperCommandManager manager = PaperCommandManager.builder(plugin)
                .messages(commandMessages)
                .instances(moduleInjector::getInstance)
                .arguments(registry -> registry
                        .bindParser(MannequinType.class, ArgumentParsers.keyed("type", types::listTypes, MannequinType::id))
                        .bindQualifiedParser(String.class, CosmeticId.class, ArgumentParsers.keyed("cosmetic", cosmeticsHook::listCosmeticIds, id -> id)))
                .build();

        for (CommandClass command : commands) {
            manager.registerAnnotated(command);
        }
    }

    @Override
    public void reload() {
    }

    @Override
    public void stop() {
    }
}