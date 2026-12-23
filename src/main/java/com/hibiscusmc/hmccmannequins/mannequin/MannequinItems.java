package com.hibiscusmc.hmccmannequins.mannequin;

import com.hibiscusmc.hmccmannequins.util.TextUtil;
import net.kyori.adventure.text.Component;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import team.unnamed.inject.Inject;
import team.unnamed.inject.Singleton;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Builds the item that places a mannequin type and recognizes it again. The type id is stored in the item's
 * persistent data, so any material can be used.
 */
@Singleton
public final class MannequinItems {

    @Inject
    private MannequinKeys keys;

    @Inject
    private TextUtil text;

    public @NotNull ItemStack buildItem(@NotNull MannequinType type, int amount) {
        MannequinType.ItemSpec spec = type.item();
        ItemStack item = new ItemStack(spec.material(), amount);
        ItemMeta meta = item.getItemMeta();

        meta.itemName(text.renderItemText(spec.name(), Map.of()));

        List<Component> lore = new ArrayList<>();

        for (String line : spec.lore()) {
            lore.add(text.renderItemText(line, Map.of()));
        }

        meta.lore(lore);

        if (spec.itemModel() != null) {
            meta.setItemModel(spec.itemModel());
        }

        if (spec.customModelData() > 0) {
            meta.setCustomModelData(spec.customModelData());
        }

        meta.getPersistentDataContainer().set(keys.itemType(), PersistentDataType.STRING, type.id());
        item.setItemMeta(meta);

        return item;
    }

    /**
     * @return the type id stored on the item, null when it is not a mannequin item
     */
    public @Nullable String readTypeId(@Nullable ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return null;
        }

        return item.getItemMeta().getPersistentDataContainer().get(keys.itemType(), PersistentDataType.STRING);
    }
}