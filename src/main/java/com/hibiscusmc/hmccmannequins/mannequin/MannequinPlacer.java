package com.hibiscusmc.hmccmannequins.mannequin;

import com.hibiscusmc.hmccmannequins.api.event.MannequinPlaceEvent;
import com.hibiscusmc.hmccmannequins.api.event.MannequinRemoveEvent;
import com.hibiscusmc.hmccmannequins.config.Messages;
import com.hibiscusmc.hmccmannequins.config.Settings;
import com.hibiscusmc.hmccmannequins.util.TextUtil;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import team.hypox.config.core.ConfigHolder;
import team.unnamed.inject.Inject;
import team.unnamed.inject.Singleton;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Places mannequins from their items and picks them up or removes them. Call from the main thread only.
 */
@Singleton
public final class MannequinPlacer {

    @Inject
    private ConfigHolder<Settings> settings;

    @Inject
    private ConfigHolder<Messages> messages;

    @Inject
    private MannequinTypes types;

    @Inject
    private MannequinLimits limits;

    @Inject
    private MannequinRegistry registry;

    @Inject
    private MannequinService service;

    @Inject
    private MannequinEntityStore entityStore;

    @Inject
    private MannequinItems items;

    @Inject
    private MannequinAccess access;

    @Inject
    private MannequinKeys keys;

    @Inject
    private TextUtil text;

    /**
     * Runs the placement rules for a player who right-clicked a block with a mannequin item. Every refusal sends
     * its own message to the player.
     *
     * @return true when a mannequin was placed and the item consumed
     */
    public boolean placeFromItem(@NotNull Player player, @NotNull String typeId, @NotNull EquipmentSlot hand, @NotNull Block clicked, @NotNull BlockFace face) {
        Messages texts = messages.get();

        if (!player.hasPermission(MannequinPermissions.PLACE)) {
            text.send(player, texts.noPlacePermission());
            return false;
        }

        if (!player.hasPermission(MannequinType.permissionOf(typeId))) {
            text.send(player, texts.noTypePermission());
            return false;
        }

        MannequinType type = types.findType(typeId);

        if (type == null) {
            text.send(player, texts.unknownType());
            return false;
        }

        if (!type.enabled()) {
            text.send(player, texts.typeDisabled());
            return false;
        }

        Block target = clicked.getRelative(face);

        if (settings.get().disabledWorlds().contains(target.getWorld().getName())) {
            text.send(player, texts.worldDisabled());
            return false;
        }

        if (!hasSpace(target, type)) {
            text.send(player, texts.noSpace());
            return false;
        }

        int limit = limits.findLimit(player);

        if (limit != MannequinLimits.UNLIMITED) {
            Optional<Integer> placed = registry.findCount(player.getUniqueId());

            if (placed.isEmpty()) {
                text.send(player, texts.dataLoading());
                return false;
            }

            if (MannequinLimits.isReached(limit, placed.get())) {
                text.send(player, texts.limitReached(), Map.of("limit", String.valueOf(limit)));
                return false;
            }
        }

        Location location = target.getLocation().add(0.5, 0.0, 0.5);

        location.setYaw(MannequinRotation.snapPlacementYaw(player.getLocation().getYaw(), settings.get().rotationStep()));

        Optional<PlacedMannequin> mannequin = placeMannequin(player, type, location, player.getUniqueId());

        if (mannequin.isEmpty()) {
            text.send(player, texts.placeCancelled());
            return false;
        }

        consumeItem(player, hand);
        text.send(player, texts.placed());

        return true;
    }

    /**
     * Spawns a mannequin without any permission, world or limit checks, but with the cancellable place event.
     *
     * @param player the placing player, null for the API
     * @param owner  the owner, null for a mannequin of the server
     * @return the mannequin, empty when the event was cancelled
     */
    public @NotNull Optional<PlacedMannequin> placeMannequin(@Nullable Player player, @NotNull MannequinType type, @NotNull Location location, @Nullable UUID owner) {
        MannequinPlaceEvent event = new MannequinPlaceEvent(player, type, location, owner);

        Bukkit.getPluginManager().callEvent(event);

        if (event.isCancelled()) {
            return Optional.empty();
        }

        ItemDisplay base = location.getWorld().spawn(location, ItemDisplay.class, display -> {
            display.setPersistent(true);
            display.setInvulnerable(true);
            display.getPersistentDataContainer().set(keys.baseType(), PersistentDataType.STRING, type.id());
            display.getPersistentDataContainer().set(keys.equipped(), PersistentDataType.STRING, "");

            if (owner != null) {
                display.getPersistentDataContainer().set(keys.owner(), PersistentDataType.STRING, owner.toString());
            }
        });

        PlacedMannequin mannequin = service.describe(base);

        service.refreshMannequin(mannequin);
        registry.recordPlaced(mannequin);

        return Optional.of(mannequin);
    }

    /**
     * Removes the mannequin and gives its item to the player, or drops it at their feet when the inventory is full.
     * Mannequins whose type no longer exists are removed without an item.
     *
     * @return false when the remove event was cancelled
     */
    public boolean pickUp(@NotNull Player player, @NotNull PlacedMannequin mannequin) {
        if (!removeMannequin(player, mannequin, MannequinRemoveEvent.Reason.PICKUP)) {
            return false;
        }

        MannequinType type = mannequin.type();

        if (type == null) {
            text.send(player, messages.get().removedWithoutItem());
            return true;
        }

        giveItem(player, type, 1);
        text.send(player, messages.get().pickedUp());

        return true;
    }

    /**
     * Removes the mannequin and all its entities and deletes its row.
     *
     * @param player the player who removes it, null for the API
     * @return false when the remove event was cancelled
     */
    public boolean removeMannequin(@Nullable Player player, @NotNull PlacedMannequin mannequin, @NotNull MannequinRemoveEvent.Reason reason) {
        MannequinRemoveEvent event = new MannequinRemoveEvent(player, mannequin, reason);

        Bukkit.getPluginManager().callEvent(event);

        if (event.isCancelled()) {
            return false;
        }

        removeEntities(mannequin.base());
        registry.recordRemoved(mannequin.baseId(), mannequin.owner());

        return true;
    }

    /**
     * Removes the base entity and everything that belongs to it without touching the database.
     */
    public void removeEntities(@NotNull ItemDisplay base) {
        entityStore.removeOwnedEntitiesExcept(base, null);
        base.remove();
    }

    public void giveItem(@NotNull Player player, @NotNull MannequinType type, int amount) {
        ItemStack stack = items.buildItem(type, amount);
        Map<Integer, ItemStack> leftover = player.getInventory().addItem(stack);

        for (ItemStack rest : leftover.values()) {
            player.getWorld().dropItemNaturally(player.getLocation(), rest);
        }
    }

    private boolean hasSpace(Block target, MannequinType type) {
        int blocksHigh = Math.max(1, (int) Math.ceil(type.hitbox().height()));

        for (int offset = 0; offset < blocksHigh; offset++) {
            if (!target.getRelative(BlockFace.UP, offset).isPassable()) {
                return false;
            }
        }

        return true;
    }

    private void consumeItem(Player player, EquipmentSlot hand) {
        if (player.getGameMode() == GameMode.CREATIVE) {
            return;
        }

        ItemStack held = player.getInventory().getItem(hand);

        if (held == null) {
            return;
        }

        if (held.getAmount() <= 1) {
            player.getInventory().setItem(hand, null);
            return;
        }

        held.setAmount(held.getAmount() - 1);
        player.getInventory().setItem(hand, held);
    }
}