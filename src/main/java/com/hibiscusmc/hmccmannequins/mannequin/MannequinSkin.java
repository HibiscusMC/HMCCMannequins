package com.hibiscusmc.hmccmannequins.mannequin;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * A predefined NPC skin. Exactly one of the two is set.
 *
 * @param playerName   player whose current skin is worn
 * @param textureValue base64 value of a {@code textures} profile property
 */
public record MannequinSkin(@Nullable String playerName, @Nullable String textureValue) {
    private static final String CUSTOM_PREFIX = "custom:";
    private static final Pattern PLAYER_NAME = Pattern.compile("[A-Za-z0-9_]{1,16}");
    private static final Pattern TEXTURE_URL = Pattern.compile("https?://textures\\.minecraft\\.net/texture/[A-Za-z0-9]+");

    /**
     * @param raw a player name, a texture value or a textures.minecraft.net URL
     * @return null when the text is none of them
     */
    public static @Nullable MannequinSkin parseSkin(@Nullable String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }

        String value = raw.trim();

        if (PLAYER_NAME.matcher(value).matches()) {
            return new MannequinSkin(value, null);
        }

        if (TEXTURE_URL.matcher(value).matches()) {
            return new MannequinSkin(null, encodeTextureUrl(value));
        }

        return isTextureValue(value) ? new MannequinSkin(null, value) : null;
    }

    /**
     * The form in which a choice is stored on a mannequin: a configured id in lower case, or the trimmed text of a
     * skin behind a prefix, which keeps the case of texture values.
     *
     * @return null when the input is neither a configured id nor a skin
     */
    public static @Nullable String encodeChoice(@NotNull String input, @NotNull Map<String, MannequinSkin> skins) {
        String value = input.trim();
        String id = value.toLowerCase(Locale.ROOT);

        if (skins.containsKey(id)) {
            return id;
        }

        return parseSkin(value) == null ? null : CUSTOM_PREFIX + value;
    }

    /**
     * Whether the stored choice is a texture value or URL given directly, which is too long to show to players.
     */
    public static boolean isDirectTexture(@NotNull String choice) {
        if (!choice.startsWith(CUSTOM_PREFIX)) {
            return false;
        }

        MannequinSkin skin = parseSkin(choice.substring(CUSTOM_PREFIX.length()));

        return skin != null && skin.textureValue() != null;
    }

    /**
     * The skin chosen on a mannequin while it still resolves, otherwise the skin of the type. A removed id is never
     * read as a player name.
     *
     * @param choice the stored form from {@link #encodeChoice}
     * @return null when the owner's skin should be worn
     */
    public static @Nullable MannequinSkin chooseSkin(
            @Nullable String choice,
            @NotNull Map<String, MannequinSkin> skins,
            @Nullable MannequinSkin typeSkin
    ) {
        if (choice == null) {
            return typeSkin;
        }

        MannequinSkin chosen = choice.startsWith(CUSTOM_PREFIX)
                ? parseSkin(choice.substring(CUSTOM_PREFIX.length()))
                : skins.get(choice.toLowerCase(Locale.ROOT));

        return chosen == null ? typeSkin : chosen;
    }

    private static String encodeTextureUrl(String url) {
        String json = "{\"textures\":{\"SKIN\":{\"url\":\"" + url + "\"}}}";

        return Base64.getEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8));
    }

    private static boolean isTextureValue(String value) {
        try {
            String json = new String(Base64.getDecoder().decode(value), StandardCharsets.UTF_8);
            JsonElement url = findMember(findMember(findMember(JsonParser.parseString(json), "textures"), "SKIN"), "url");

            return url != null
                    && url.isJsonPrimitive()
                    && TEXTURE_URL.matcher(url.getAsString()).matches();
        } catch (IllegalArgumentException | JsonParseException exception) {
            return false;
        }
    }

    private static @Nullable JsonElement findMember(@Nullable JsonElement element, String name) {
        if (!(element instanceof JsonObject object)) {
            return null;
        }

        return object.get(name);
    }
}