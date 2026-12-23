package com.hibiscusmc.hmccmannequins.command.argument;

import com.hibiscusmc.hmccmannequins.mannequin.MannequinTypes;
import org.jetbrains.annotations.NotNull;
import team.hypox.command.core.suggestion.SuggestionContext;
import team.hypox.command.core.suggestion.SuggestionProvider;
import team.hypox.command.core.suggestion.SuggestionSink;
import team.unnamed.inject.Inject;

public class SkinIdSuggestions implements SuggestionProvider {

    @Inject
    private MannequinTypes types;

    @Override
    public void provideSuggestions(@NotNull SuggestionContext context, @NotNull SuggestionSink sink) {
        types.listSkinIds().forEach(sink::suggest);
    }
}