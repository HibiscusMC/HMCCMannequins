package com.hibiscusmc.hmccmannequins.mannequin;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.PufferFish;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import team.unnamed.inject.Inject;
import team.unnamed.inject.Singleton;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Finds, spawns and removes the entities of a mannequin: the hitbox, the figure (a mannequin or armor stand with
 * the humanoid role), the backpack and balloon armor stands and the balloon lead pufferfish. The base entity keeps
 * their UUIDs in its persistent data, and each of them is tagged with the UUID of the base.
 */
@Singleton
public final class MannequinEntityStore {
    public static final String HITBOX_ROLE = "hitbox";
    public static final String HUMANOID_ROLE = "humanoid";
    public static final String BACKPACK_ROLE = "backpack";
    public static final String BALLOON_ROLE = "balloon";
    public static final String BALLOON_LEAD_ROLE = "balloon_lead";

    @Inject
    private MannequinKeys keys;

    public boolean isBase(@NotNull Entity entity) {
        return entity instanceof ItemDisplay
                && entity.getPersistentDataContainer().has(keys.baseType(), PersistentDataType.STRING);
    }

    public boolean isOwnedEntity(@NotNull Entity entity) {
        return isTaggableType(entity)
                && entity.getPersistentDataContainer().has(keys.ownedBy(), PersistentDataType.STRING);
    }

    public boolean isMannequinPart(@NotNull Entity entity) {
        return isBase(entity) || isOwnedEntity(entity);
    }

    /**
     * The UUID of the base entity of a mannequin part: the entity itself for a base, the tagged owner otherwise.
     */
    public @Nullable UUID readBaseId(@NotNull Entity entity) {
        if (isBase(entity)) {
            return entity.getUniqueId();
        }

        String owner = readOwnedBy(entity);

        if (owner == null) {
            return null;
        }

        try {
            return UUID.fromString(owner);
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    public @Nullable ItemDisplay findBase(@Nullable UUID baseId) {
        if (baseId == null) {
            return null;
        }

        Entity entity = Bukkit.getEntity(baseId);

        return entity instanceof ItemDisplay display && isBase(display) ? display : null;
    }

    public @NotNull List<Entity> findOwnedEntities(@NotNull ItemDisplay base) {
        List<String> stored = base.getPersistentDataContainer().get(keys.entities(), PersistentDataType.LIST.strings());
        List<Entity> owned = new ArrayList<>();

        if (stored == null) {
            return owned;
        }

        String owner = base.getUniqueId().toString();

        for (String uuid : stored) {
            Entity entity = findEntity(uuid);

            if (entity != null && entity.isValid() && owner.equals(readOwnedBy(entity))) {
                owned.add(entity);
            }
        }

        return owned;
    }

    public <T extends Entity> @Nullable T findByRole(@NotNull List<Entity> owned, @NotNull String role, @NotNull Class<T> type) {
        return owned.stream()
                .filter(entity -> role.equals(readRole(entity)))
                .filter(type::isInstance)
                .map(type::cast)
                .findFirst()
                .orElse(null);
    }

    public @NotNull List<String> readStoredEntityUuids(@NotNull ItemDisplay base) {
        List<String> stored = base.getPersistentDataContainer().get(keys.entities(), PersistentDataType.LIST.strings());

        return stored == null ? List.of() : stored;
    }

    /**
     * Removes the listed entities that are still tagged as belonging to the base.
     */
    public void removeLeftoverEntities(@NotNull UUID baseId, @NotNull List<String> uuids) {
        String owner = baseId.toString();

        for (String uuid : uuids) {
            Entity entity = findEntity(uuid);

            if (entity != null && entity.isValid() && owner.equals(readOwnedBy(entity))) {
                entity.remove();
            }
        }
    }

    public void removeOwnedEntity(@NotNull ItemDisplay base, @Nullable Entity entity) {
        if (entity == null) {
            return;
        }

        entity.remove();
        writeOwnedList(base, findOwnedEntities(base));
    }

    /**
     * Removes every entity of the base except the ones with the kept role. The figure goes last so the balloon
     * lead is gone before the leash holder.
     */
    public void removeOwnedEntitiesExcept(@NotNull ItemDisplay base, @Nullable String keptRole) {
        List<Entity> owned = findOwnedEntities(base);
        List<Entity> kept = new ArrayList<>();
        List<Entity> removed = new ArrayList<>();

        for (Entity entity : owned) {
            if (keptRole != null && keptRole.equals(readRole(entity))) {
                kept.add(entity);
                continue;
            }

            removed.add(entity);
        }

        removed.stream().filter(entity -> !HUMANOID_ROLE.equals(readRole(entity))).forEach(Entity::remove);
        removed.stream().filter(entity -> HUMANOID_ROLE.equals(readRole(entity))).forEach(Entity::remove);

        writeOwnedList(base, kept);
    }

    public <T extends Entity> @NotNull T spawnOwned(
            @NotNull ItemDisplay base,
            @NotNull Location location,
            @NotNull String role,
            @NotNull Class<T> type,
            @NotNull Consumer<T> setup
    ) {
        T spawned = location.getWorld().spawn(location, type, entity -> {
            tagOwnedEntity(entity, base, role);
            setup.accept(entity);
        });

        appendOwnedEntity(base, spawned);

        return spawned;
    }

    public void attachBalloonLead(@NotNull PufferFish lead, @NotNull LivingEntity figure) {
        if (lead.isLeashed() && lead.getLeashHolder().equals(figure)) {
            return;
        }

        lead.setLeashHolder(figure);
    }

    public void restoreBalloonLead(@NotNull ItemDisplay base) {
        List<Entity> owned = findOwnedEntities(base);
        LivingEntity figure = findByRole(owned, HUMANOID_ROLE, LivingEntity.class);
        PufferFish lead = findByRole(owned, BALLOON_LEAD_ROLE, PufferFish.class);

        if (figure != null && lead != null) {
            attachBalloonLead(lead, figure);
        }
    }

    public @Nullable String readOwnedLocation(@NotNull Entity entity) {
        return entity.getPersistentDataContainer().get(keys.ownedLocation(), PersistentDataType.STRING);
    }

    public @Nullable String readRole(@NotNull Entity entity) {
        return entity.getPersistentDataContainer().get(keys.role(), PersistentDataType.STRING);
    }

    private boolean isTaggableType(Entity entity) {
        return entity instanceof Interaction
                || entity instanceof Mannequin
                || entity instanceof ArmorStand
                || entity instanceof PufferFish;
    }

    private @Nullable String readOwnedBy(Entity entity) {
        return entity.getPersistentDataContainer().get(keys.ownedBy(), PersistentDataType.STRING);
    }

    private @Nullable Entity findEntity(String uuid) {
        try {
            return Bukkit.getEntity(UUID.fromString(uuid));
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    private void appendOwnedEntity(ItemDisplay base, Entity spawned) {
        List<String> stored = new ArrayList<>(readStoredEntityUuids(base));
        String uuid = spawned.getUniqueId().toString();

        if (stored.contains(uuid)) {
            return;
        }

        stored.add(uuid);
        base.getPersistentDataContainer().set(keys.entities(), PersistentDataType.LIST.strings(), stored);
    }

    private void writeOwnedList(ItemDisplay base, List<Entity> owned) {
        List<String> uuids = owned.stream()
                .filter(Entity::isValid)
                .map(entity -> entity.getUniqueId().toString())
                .toList();

        base.getPersistentDataContainer().set(keys.entities(), PersistentDataType.LIST.strings(), uuids);
    }

    private void tagOwnedEntity(Entity entity, ItemDisplay base, String role) {
        Location location = base.getLocation();
        PersistentDataContainer container = entity.getPersistentDataContainer();

        container.set(keys.ownedBy(), PersistentDataType.STRING, base.getUniqueId().toString());
        container.set(keys.ownedLocation(), PersistentDataType.STRING,
                location.getBlockX() + "," + location.getBlockY() + "," + location.getBlockZ());
        container.set(keys.role(), PersistentDataType.STRING, role);
    }
}