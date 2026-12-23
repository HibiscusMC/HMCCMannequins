package com.hibiscusmc.hmccmannequins.util;

import com.hibiscusmc.hmccmannequins.config.Messages;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;
import team.hypox.config.core.ConfigHolder;
import team.unnamed.inject.Inject;
import team.unnamed.inject.Singleton;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Parses MiniMessage strings and delivers them.
 */
@Singleton
public final class TextUtil {
    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();

    @Inject
    private ConfigHolder<Messages> messages;

    public void send(@NotNull CommandSender sender, @NotNull String message) {
        send(sender, message, Map.of());
    }

    public void send(@NotNull CommandSender sender, @NotNull String message, @NotNull Map<String, String> placeholders) {
        if (message.isEmpty()) {
            return;
        }

        sender.sendMessage(render(message, placeholders));
    }

    public @NotNull Component render(@NotNull String message, @NotNull Map<String, String> placeholders) {
        List<TagResolver> resolvers = new ArrayList<>();

        resolvers.add(Placeholder.parsed("prefix", messages.get().prefix()));
        placeholders.forEach((key, value) -> resolvers.add(Placeholder.unparsed(key, value)));

        return MINI_MESSAGE.deserialize(message, TagResolver.resolver(resolvers));
    }

    /**
     * Renders text for an item name or lore line, which the client italicizes unless told otherwise.
     */
    public @NotNull Component renderItemText(@NotNull String message, @NotNull Map<String, String> placeholders) {
        return render(message, placeholders).decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }
}