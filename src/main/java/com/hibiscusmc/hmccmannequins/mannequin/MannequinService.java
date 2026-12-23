package com.hibiscusmc.hmccmannequins.mannequin;

import com.hibiscusmc.hmccmannequins.api.event.MannequinCosmeticEquipEvent;
import com.hibiscusmc.hmccmannequins.api.event.MannequinCosmeticUnequipEvent;
import com.hibiscusmc.hmccmannequins.hook.hmccosmetics.CosmeticsHook;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import team.unnamed.inject.Inject;
import team.unnamed.inject.Singleton;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Reads and changes mannequins. The base entity's persistent data is the source of truth.
 * Call from the main thread only.
 */
@Singleton
public final class MannequinService {

    @Inject
    private MannequinEntityStore entityStore;

    @Inject
    private MannequinRenderer renderer;

    @Inject
    private MannequinTypes types;

    @Inject
    private MannequinKeys keys;

    @Inject
    private CosmeticsHook cosmeticsHook;

    /**
     * @return the mannequin the entity belongs to, empty when it is no part of one or the base is gone
     */
    public @NotNull Optional<PlacedMannequin> findMannequin(@Nullable Entity entity) {
        if (entity == null) {
            return Optional.empty();
        }

        return findMannequin(entityStore.readBaseId(entity));
    }

    public @NotNull Optional<PlacedMannequin> findMannequin(@Nullable UUID baseId) {
        ItemDisplay base = entityStore.findBase(baseId);

        return base == null ? Optional.empty() : Optional.of(describe(base));
    }

    public @NotNull PlacedMannequin describe(@NotNull ItemDisplay base) {
        PersistentDataContainer container = base.getPersistentDataContainer();
        String typeId = container.getOrDefault(keys.baseType(), PersistentDataType.STRING, "");
        String owner = container.get(keys.owner(), PersistentDataType.STRING);
        List<String> trusted = container.get(keys.trusted(), PersistentDataType.LIST.strings());

        return new PlacedMannequin(base, typeId, types.findType(typeId), parseUuid(owner), parseUuids(trusted));
    }

    public @NotNull MannequinEquipment readEquipment(@NotNull PlacedMannequin mannequin) {
        String encoded = mannequin.base().getPersistentDataContainer().get(keys.equipped(), PersistentDataType.STRING);

        return MannequinEquipment.decodeEquipment(encoded);
    }

    /**
     * Cosmetics that no longer exist in HMCCosmetics don't count toward the type's limit.
     */
    public boolean canEquip(@NotNull PlacedMannequin mannequin, @Nullable String slotName) {
        MannequinType type = mannequin.type();
        String slot = MannequinEquipment.normalizeSlot(slotName);

        if (type == null || slot == null || !type.allowsSlot(slot)) {
            return false;
        }

        return readEquipment(mannequin).canEquip(slot, type.maxCosmetics(), this::isKnownCosmetic);
    }

    /**
     * Puts a cosmetic on the mannequin. This does not check ownership or access, callers do that.
     *
     * @param player the player who does it, null for the API
     * @return false when the slot is unknown or not allowed, the mannequin is full, the base is gone or an event was cancelled
     */
    public boolean equipCosmetic(@Nullable Player player, @NotNull PlacedMannequin mannequin, @Nullable String slotName, @NotNull String cosmeticId, @Nullable String colorHex) {
        String slot = MannequinEquipment.normalizeSlot(slotName);

        if (slot == null || !mannequin.base().isValid() || !canEquip(mannequin, slot)) {
            return false;
        }

        MannequinCosmeticEquipEvent event = new MannequinCosmeticEquipEvent(player, mannequin, cosmeticId, slot);

        Bukkit.getPluginManager().callEvent(event);

        if (event.isCancelled()) {
            return false;
        }

        MannequinEquipment equipment = readEquipment(mannequin);

        equipment.equipSlot(slot, cosmeticId, colorHex);
        writeEquipment(mannequin.base(), equipment);
        renderer.renderMannequin(mannequin, equipment);

        return true;
    }

    /**
     * @return false when the slot is unknown or empty, the base is gone or the event was cancelled
     */
    public boolean unequipSlot(@Nullable Player player, @NotNull PlacedMannequin mannequin, @Nullable String slotName) {
        String slot = MannequinEquipment.normalizeSlot(slotName);

        if (slot == null || !mannequin.base().isValid()) {
            return false;
        }

        MannequinEquipment equipment = readEquipment(mannequin);
        MannequinEquipment.Entry entry = equipment.findEntry(slot);

        if (entry == null) {
            return false;
        }

        MannequinCosmeticUnequipEvent event = new MannequinCosmeticUnequipEvent(player, mannequin, entry.cosmeticId(), slot);

        Bukkit.getPluginManager().callEvent(event);

        if (event.isCancelled()) {
            return false;
        }

        equipment.clearSlot(slot);
        writeEquipment(mannequin.base(), equipment);
        renderer.renderMannequin(mannequin, equipment);

        return true;
    }

    /**
     * Stores the skin an NPC mannequin wears instead of its type's and redraws it.
     *
     * @param choice from {@link MannequinTypes#encodeSkinChoice}, null to go back to the skin of the type
     */
    public void applySkinChoice(@NotNull PlacedMannequin mannequin, @Nullable String choice) {
        if (!mannequin.base().isValid()) {
            return;
        }

        PersistentDataContainer container = mannequin.base().getPersistentDataContainer();

        if (choice == null) {
            container.remove(keys.skin());
        } else {
            container.set(keys.skin(), PersistentDataType.STRING, choice);
        }

        refreshMannequin(mannequin);
    }

    /**
     * Applies the type's model and redraws every entity from the stored equipment.
     */
    public void refreshMannequin(@NotNull PlacedMannequin mannequin) {
        if (!mannequin.base().isValid() || mannequin.type() == null) {
            return;
        }

        renderer.renderBase(mannequin);
        renderer.renderMannequin(mannequin, readEquipment(mannequin));
    }

    /**
     * Redraws every mannequin in the loaded chunks, e.g. after the config was reloaded.
     */
    public void refreshLoadedMannequins() {
        for (World world : Bukkit.getWorlds()) {
            for (ItemDisplay display : world.getEntitiesByClass(ItemDisplay.class)) {
                if (entityStore.isBase(display)) {
                    refreshMannequin(describe(display));
                }
            }
        }
    }

    /**
     * @return false when the player is already trusted
     */
    public boolean addTrusted(@NotNull PlacedMannequin mannequin, @NotNull UUID player) {
        Set<UUID> trusted = new LinkedHashSet<>(mannequin.trusted());

        if (!trusted.add(player)) {
            return false;
        }

        writeTrusted(mannequin.base(), trusted);

        return true;
    }

    /**
     * @return false when the player was not trusted
     */
    public boolean removeTrusted(@NotNull PlacedMannequin mannequin, @NotNull UUID player) {
        Set<UUID> trusted = new LinkedHashSet<>(mannequin.trusted());

        if (!trusted.remove(player)) {
            return false;
        }

        writeTrusted(mannequin.base(), trusted);

        return true;
    }

    private boolean isKnownCosmetic(MannequinEquipment.Entry entry) {
        return cosmeticsHook.findCosmetic(entry.cosmeticId()) != null;
    }

    private void writeEquipment(ItemDisplay base, MannequinEquipment equipment) {
        base.getPersistentDataContainer().set(keys.equipped(), PersistentDataType.STRING, equipment.encodeEquipment());
    }

    private void writeTrusted(ItemDisplay base, Set<UUID> trusted) {
        List<String> values = trusted.stream().map(UUID::toString).toList();

        base.getPersistentDataContainer().set(keys.trusted(), PersistentDataType.LIST.strings(), values);
    }

    private @Nullable UUID parseUuid(@Nullable String value) {
        if (value == null) {
            return null;
        }

        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    private Set<UUID> parseUuids(@Nullable List<String> values) {
        Set<UUID> result = new LinkedHashSet<>();

        if (values == null) {
            return result;
        }

        for (String value : new ArrayList<>(values)) {
            UUID uuid = parseUuid(value);

            if (uuid != null) {
                result.add(uuid);
            }
        }

        return result;
    }
}