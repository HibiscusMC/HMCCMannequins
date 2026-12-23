package com.hibiscusmc.hmccmannequins.mannequin;

import com.hibiscusmc.hmccmannequins.config.Mannequins;
import com.hibiscusmc.hmccmannequins.util.Logger;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import team.hypox.config.core.ConfigHolder;
import team.unnamed.inject.Inject;
import team.unnamed.inject.Singleton;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/**
 * The validated mannequin types and skins. Rebuilt by {@link #reloadTypes()}, which warns once about every value
 * it had to skip or replace with a default.
 */
@Singleton
public final class MannequinTypes {
    private static final Mannequins.Entry DEFAULTS = new Mannequins.Entry();

    private final Set<String> reportedMissingTypes
            = Collections.synchronizedSet(new LinkedHashSet<>());

    private volatile Map<String, MannequinType> types = Map.of();

    private volatile Map<String, MannequinSkin> skins = Map.of();

    @Inject
    private ConfigHolder<Mannequins> mannequins;

    public void reloadTypes() {
        Map<String, MannequinType> built = new LinkedHashMap<>();

        skins = resolveSkins(
                mannequins.get().skins(),
                id -> Logger.warning("Skin '{}' is not a player name, texture value or texture URL, skipping it.", id)
        );

        mannequins.get().mannequins().forEach((id, entry) -> {
            String normalizedId = id.toLowerCase(Locale.ROOT);

            built.put(normalizedId, buildType(normalizedId, entry));
        });

        types = built;
        reportedMissingTypes.clear();
    }

    public @Nullable MannequinType findType(@Nullable String id) {
        if (id == null) {
            return null;
        }

        return types.get(id.toLowerCase(Locale.ROOT));
    }

    public @NotNull Collection<MannequinType> listTypes() {
        return types.values();
    }

    public @NotNull Collection<String> listSkinIds() {
        return skins.keySet();
    }

    /**
     * @return the form to store on a mannequin, null when the input is neither a skin id nor a skin
     */
    public @Nullable String encodeSkinChoice(@NotNull String input) {
        return MannequinSkin.encodeChoice(input, skins);
    }

    /**
     * @return the skin a mannequin wears, null for the owner's skin
     */
    public @Nullable MannequinSkin findWornSkin(@Nullable String choice, @NotNull MannequinType type) {
        return MannequinSkin.chooseSkin(choice, skins, type.model().skin());
    }

    /**
     * Logs once per reload that mannequins of the type exist but the type is not configured anymore.
     */
    public void reportMissingType(@NotNull String typeId) {
        if (reportedMissingTypes.add(typeId)) {
            Logger.warning("Mannequins of type '{}' exist but the type is not in mannequins.yml. They can't be edited and only admins can pick them up.", typeId);
        }
    }

    /**
     * Canonical slot names of the list. Unknown names go to {@code onUnknown}. A list with names but none valid
     * gives every slot.
     */
    public static @NotNull Set<String> resolveSlots(@NotNull List<String> names, @NotNull Consumer<String> onUnknown) {
        Set<String> slots = new LinkedHashSet<>();

        for (String name : names) {
            String slot = MannequinEquipment.normalizeSlot(name);

            if (slot == null) {
                onUnknown.accept(name);
                continue;
            }

            slots.add(slot);
        }

        if (slots.isEmpty() && !names.isEmpty()) {
            return new LinkedHashSet<>(MannequinEquipment.ALL_SLOTS);
        }

        return slots;
    }

    /**
     * The valid skins by lower case id. Ids of invalid ones go to {@code onInvalid}.
     */
    public static @NotNull Map<String, MannequinSkin> resolveSkins(@NotNull Map<String, String> raw, @NotNull Consumer<String> onInvalid) {
        Map<String, MannequinSkin> resolved = new LinkedHashMap<>();

        raw.forEach((id, value) -> {
            MannequinSkin skin = MannequinSkin.parseSkin(value);

            if (skin == null) {
                onInvalid.accept(id);
                return;
            }

            resolved.put(id.toLowerCase(Locale.ROOT), skin);
        });

        return Collections.unmodifiableMap(resolved);
    }

    /**
     * The skin with that id, otherwise the text read as a skin itself. Null when blank or invalid, invalid text goes
     * to {@code onInvalid}.
     */
    public static @Nullable MannequinSkin resolveSkin(
            @Nullable String raw,
            @NotNull Map<String, MannequinSkin> skins,
            @NotNull Consumer<String> onInvalid
    ) {
        if (raw == null || raw.isBlank()) {
            return null;
        }

        MannequinSkin named = skins.get(raw.trim().toLowerCase(Locale.ROOT));

        if (named != null) {
            return named;
        }

        MannequinSkin parsed = MannequinSkin.parseSkin(raw);

        if (parsed == null) {
            onInvalid.accept(raw);
        }

        return parsed;
    }

    private MannequinType buildType(String id, Mannequins.Entry entry) {
        String where = "Mannequin type '" + id + "': ";
        Mannequins.Item item = entry.item();
        Mannequins.Model model = entry.model();
        Mannequins.Cosmetics cosmetics = entry.cosmetics();

        Set<String> slots = resolveSlots(
                entry.allowedSlots(),
                name -> Logger.warning("{}unknown slot '{}' in allowed-slots, ignoring it.", where, name)
        );

        boolean noValidSlot = !entry.allowedSlots().isEmpty()
                && entry.allowedSlots().stream().noneMatch(name -> MannequinEquipment.normalizeSlot(name) != null);

        if (noValidSlot) {
            Logger.warning("{}allowed-slots has no valid slot, allowing every slot.", where);
        }

        MannequinType.ItemSpec itemSpec = new MannequinType.ItemSpec(
                resolveMaterial(item.material(), where + "item.material"),
                item.name(),
                List.copyOf(item.lore()),
                resolveKey(item.itemModel(), where + "item.item-model"),
                Math.max(0, item.customModelData())
        );

        MannequinSkin skin = resolveSkin(
                model.skin(),
                skins,
                value -> Logger.warning("{}model.skin '{}' is not a skin id, player name, texture value or texture URL, using the owner's skin.", where, value)
        );

        MannequinType.ModelSpec modelSpec = new MannequinType.ModelSpec(
                model.type() == null ? Mannequins.Model.ModelType.ITEM : model.type(),
                skin,
                resolveMaterial(model.material(), where + "model.material"),
                resolveKey(model.itemModel(), where + "model.item-model"),
                Math.max(0, model.customModelData()),
                positive(model.scale(), DEFAULTS.model().scale(), where + "model.scale"),
                resolveOffset(model.offset(), DEFAULTS.model().offset(), where + "model.offset")
        );

        MannequinType.HitboxSpec hitboxSpec = new MannequinType.HitboxSpec(
                (float) positive(entry.hitbox().width(), DEFAULTS.hitbox().width(), where + "hitbox.width"),
                (float) positive(entry.hitbox().height(), DEFAULTS.hitbox().height(), where + "hitbox.height")
        );

        MannequinType.CosmeticsSpec cosmeticsSpec = new MannequinType.CosmeticsSpec(
                positive(cosmetics.scale(), DEFAULTS.cosmetics().scale(), where + "cosmetics.scale"),
                cosmetics.yawOffset(),
                resolveOffset(cosmetics.offset(), DEFAULTS.cosmetics().offset(), where + "cosmetics.offset"),
                resolveOffset(cosmetics.backpackOffset(), DEFAULTS.cosmetics().backpackOffset(), where + "cosmetics.backpack-offset"),
                resolveOffset(cosmetics.balloonOffset(), DEFAULTS.cosmetics().balloonOffset(), where + "cosmetics.balloon-offset"),
                positive(cosmetics.balloonScale(), DEFAULTS.cosmetics().balloonScale(), where + "cosmetics.balloon-scale")
        );

        return new MannequinType(
                id,
                entry.enabled(),
                itemSpec,
                modelSpec,
                hitboxSpec,
                slots,
                entry.maxCosmetics(),
                entry.menu() == null ? "" : entry.menu().trim(),
                cosmeticsSpec
        );
    }

    private Material resolveMaterial(String raw, String key) {
        Material material = raw == null ? null : Material.matchMaterial(raw.trim());

        if (material == null || material.isAir() || !material.isItem()) {
            Logger.warning("{} '{}' is not an item material, using ARMOR_STAND.", key, raw);

            return Material.ARMOR_STAND;
        }

        return material;
    }

    private @Nullable NamespacedKey resolveKey(String raw, String key) {
        if (raw == null || raw.isBlank()) {
            return null;
        }

        NamespacedKey namespacedKey = NamespacedKey.fromString(raw.trim().toLowerCase(Locale.ROOT));

        if (namespacedKey == null) {
            Logger.warning("{} '{}' is not a namespace:key, ignoring it.", key, raw);
        }

        return namespacedKey;
    }

    private MannequinOffset resolveOffset(String raw, String defaultRaw, String key) {
        MannequinOffset parsed = MannequinOffset.tryParseOffset(raw);

        if (parsed != null) {
            return parsed;
        }

        Logger.warning("{} '{}' is not three numbers like \"0 1 0\", using {}.", key, raw, defaultRaw);

        return MannequinOffset.parseOffset(defaultRaw, MannequinOffset.ZERO);
    }

    private double positive(double value, double defaultValue, String key) {
        if (value > 0 && Double.isFinite(value)) {
            return value;
        }

        Logger.warning("{} must be above 0, using {}.", key, defaultValue);

        return defaultValue;
    }
}