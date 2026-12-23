package com.hibiscusmc.hmccmannequins.command;

import com.hibiscusmc.hmccmannequins.config.Messages;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.jetbrains.annotations.NotNull;
import team.hypox.command.core.feedback.MessageKey;
import team.hypox.command.core.feedback.MessageProvider;
import team.hypox.config.core.ConfigHolder;
import team.unnamed.inject.Inject;
import team.unnamed.inject.Singleton;

@Singleton
public class CommandMessages implements MessageProvider<CommandSourceStack> {

    @Inject
    private ConfigHolder<Messages> messagesHolder;

    @NotNull
    @Override
    public Component renderMessage(@NotNull CommandSourceStack source, @NotNull MessageKey key, @NotNull TagResolver placeholders) {
        Messages messages = messagesHolder.get();
        String template = messages.commands().getOrDefault(key.key(), key.defaultMiniMessage());

        return MiniMessage.miniMessage().deserialize(template, TagResolver.resolver(
                Placeholder.parsed("prefix", messages.prefix()),
                placeholders
        ));
    }
}