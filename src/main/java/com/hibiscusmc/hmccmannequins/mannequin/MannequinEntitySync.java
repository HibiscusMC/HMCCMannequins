package com.hibiscusmc.hmccmannequins.mannequin;

import com.hibiscusmc.hmccmannequins.util.SchedulerUtil;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.jetbrains.annotations.Nullable;
import team.unnamed.inject.Inject;
import team.unnamed.inject.Singleton;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Keeps the entities of a mannequin and its database row in step across chunk loads and removals.
 * Call from the main thread only.
 */
@Singleton
public final class MannequinEntitySync {
    private static final long LOAD_PROCESS_DELAY_TICKS = 20L;

    @Inject
    private MannequinEntityStore entityStore;

    @Inject
    private MannequinService service;

    @Inject
    private MannequinTypes types;

    @Inject
    private MannequinRegistry registry;

    @Inject
    private SchedulerUtil scheduler;

    /**
     * Shortly after the entities of a chunk load, every mannequin among them is redrawn once so config and
     * cosmetic changes apply and a missing figure is recreated from the equipment. Entities whose base is gone
     * are removed, and a base without a database row gets one.
     */
    public void queueLoadedEntities(List<Entity> entities) {
        scheduler.runSyncLater(() -> processLoadedEntities(entities), LOAD_PROCESS_DELAY_TICKS);
    }

    /**
     * A base that disappeared without the plugin (a /kill, WorldEdit) leaves its entities and its row behind. The
     * check runs a tick later: when the chunk is still loaded the base is really gone, while chunk unloads and
     * shutdown leave the chunk unloaded.
     */
    public void checkRemovedBase(ItemDisplay base, World world) {
        List<String> stored = entityStore.readStoredEntityUuids(base);
        UUID baseId = base.getUniqueId();
        UUID owner = service.describe(base).owner();
        int chunkX = base.getLocation().getBlockX() >> 4;
        int chunkZ = base.getLocation().getBlockZ() >> 4;

        scheduler.runSync(() -> {
            boolean chunkLoaded = world.isChunkLoaded(chunkX, chunkZ) && world.getChunkAt(chunkX, chunkZ).isEntitiesLoaded();

            if (!chunkLoaded || Bukkit.getEntity(baseId) != null) {
                return;
            }

            entityStore.removeLeftoverEntities(baseId, stored);
            registry.recordRemoved(baseId, owner);
        });
    }

    public void restoreLead(@Nullable UUID baseId) {
        ItemDisplay base = entityStore.findBase(baseId);

        if (base != null) {
            entityStore.restoreBalloonLead(base);
        }
    }

    private void processLoadedEntities(List<Entity> entities) {
        Set<UUID> refreshed = new HashSet<>();

        for (Entity entity : entities) {
            if (!entity.isValid()) {
                continue;
            }

            UUID baseId = entityStore.readBaseId(entity);
            ItemDisplay base = entityStore.findBase(baseId);

            if (base == null) {
                removeIfOrphaned(entity);
                continue;
            }

            if (refreshed.add(base.getUniqueId())) {
                refreshAndReconcile(base);
            }
        }
    }

    private void refreshAndReconcile(ItemDisplay base) {
        PlacedMannequin mannequin = service.describe(base);

        if (mannequin.type() == null) {
            types.reportMissingType(mannequin.typeId());
        }

        service.refreshMannequin(mannequin);
        registry.reconcilePlaced(mannequin);
    }

    private void removeIfOrphaned(Entity entity) {
        if (!entityStore.isOwnedEntity(entity) || !isBaseChunkLoaded(entity)) {
            return;
        }

        entity.remove();
    }

    private boolean isBaseChunkLoaded(Entity entity) {
        String stored = entityStore.readOwnedLocation(entity);

        if (stored == null) {
            return false;
        }

        String[] coordinates = stored.split(",");

        if (coordinates.length != 3) {
            return false;
        }

        try {
            World world = entity.getWorld();
            int chunkX = Integer.parseInt(coordinates[0]) >> 4;
            int chunkZ = Integer.parseInt(coordinates[2]) >> 4;

            return world.isChunkLoaded(chunkX, chunkZ) && world.getChunkAt(chunkX, chunkZ).isEntitiesLoaded();
        } catch (NumberFormatException exception) {
            return false;
        }
    }
}