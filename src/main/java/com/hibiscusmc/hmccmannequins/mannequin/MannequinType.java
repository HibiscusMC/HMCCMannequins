package com.hibiscusmc.hmccmannequins.mannequin;

import com.hibiscusmc.hmccmannequins.config.Mannequins;
import lombok.Getter;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Set;

/**
 * A mannequin type from {@code mannequins.yml} with every value validated and parsed.
 */
@Getter
public final class MannequinType {
    public static final String PERMISSION_PREFIX = "hmccmannequins.type.";

    private final String id;
    private final boolean enabled;
    private final ItemSpec item;
    private final ModelSpec model;
    private final HitboxSpec hitbox;
    private final Set<String> allowedSlots;
    private final int maxCosmetics;
    private final String menu;
    private final CosmeticsSpec cosmetics;

    public MannequinType(
            String id,
            boolean enabled,
            ItemSpec item,
            ModelSpec model,
            HitboxSpec hitbox,
            Set<String> allowedSlots,
            int maxCosmetics,
            String menu,
            CosmeticsSpec cosmetics
    ) {
        this.id = id;
        this.enabled = enabled;
        this.item = item;
        this.model = model;
        this.hitbox = hitbox;
        this.allowedSlots = allowedSlots;
        this.maxCosmetics = maxCosmetics;
        this.menu = menu;
        this.cosmetics = cosmetics;
    }

    public static @NotNull String permissionOf(@NotNull String typeId) {
        return PERMISSION_PREFIX + typeId;
    }

    public @NotNull String permission() {
        return permissionOf(id);
    }

    public boolean allowsSlot(@Nullable String slotName) {
        String slot = MannequinEquipment.normalizeSlot(slotName);

        return slot != null && allowedSlots.contains(slot);
    }

    public record ItemSpec(
            Material material,
            String name,
            List<String> lore,
            @Nullable NamespacedKey itemModel,
            int customModelData
    ) {
    }

    public record ModelSpec(
            Mannequins.Model.ModelType type,
            @Nullable MannequinSkin skin,
            Material material,
            @Nullable NamespacedKey itemModel,
            int customModelData,
            double scale,
            MannequinOffset offset
    ) {
    }

    public record HitboxSpec(float width, float height) {
    }

    public record CosmeticsSpec(
            double scale,
            float yawOffset,
            MannequinOffset offset,
            MannequinOffset backpackOffset,
            MannequinOffset balloonOffset,
            double balloonScale
    ) {
    }
}