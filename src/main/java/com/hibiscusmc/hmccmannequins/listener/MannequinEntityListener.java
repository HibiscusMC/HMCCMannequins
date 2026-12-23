package com.hibiscusmc.hmccmannequins.listener;

import com.hibiscusmc.hmccmannequins.config.Messages;
import com.hibiscusmc.hmccmannequins.hook.hmccosmetics.MannequinMenus;
import com.hibiscusmc.hmccmannequins.mannequin.MannequinAccess;
import com.hibiscusmc.hmccmannequins.mannequin.MannequinClickCooldown;
import com.hibiscusmc.hmccmannequins.mannequin.MannequinEntityStore;
import com.hibiscusmc.hmccmannequins.mannequin.MannequinEntitySync;
import com.hibiscusmc.hmccmannequins.mannequin.MannequinPlacer;
import com.hibiscusmc.hmccmannequins.mannequin.MannequinService;
import com.hibiscusmc.hmccmannequins.mannequin.PlacedMannequin;
import com.hibiscusmc.hmccmannequins.util.SchedulerUtil;
import com.hibiscusmc.hmccmannequins.util.TextUtil;
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.PufferFish;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityKnockbackEvent;
import org.bukkit.event.entity.EntityRemoveEvent;
import org.bukkit.event.entity.EntityUnleashEvent;
import org.bukkit.event.entity.PlayerLeashEntityEvent;
import org.bukkit.event.player.PlayerArmorStandManipulateEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerUnleashEntityEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.inventory.EquipmentSlot;
import team.hypox.config.core.ConfigHolder;
import team.unnamed.inject.Inject;
import team.unnamed.inject.Singleton;

import java.util.List;
import java.util.UUID;

/**
 * Opens the menu on right-click, picks the mannequin up on a sneaking right-click and protects every entity of a
 * mannequin from punches, damage, knockback, leashing and armor stand manipulation.
 */
@Singleton
public final class MannequinEntityListener implements Listener {
    @Inject
    private MannequinEntityStore entityStore;

    @Inject
    private MannequinEntitySync entitySync;

    @Inject
    private MannequinService service;

    @Inject
    private MannequinAccess access;

    @Inject
    private MannequinPlacer placer;

    @Inject
    private MannequinClickCooldown clickCooldown;

    @Inject
    private MannequinMenus menus;

    @Inject
    private SchedulerUtil scheduler;

    @Inject
    private TextUtil text;

    @Inject
    private ConfigHolder<Messages> messages;

    @EventHandler(priority = EventPriority.HIGH)
    public void onInteractEntity(PlayerInteractEntityEvent event) {
        if (!entityStore.isMannequinPart(event.getRightClicked())) {
            return;
        }

        event.setCancelled(true);

        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }

        service.findMannequin(event.getRightClicked()).ifPresent(mannequin -> handleMannequinClick(event.getPlayer(), mannequin));
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInteractAtEntity(PlayerInteractAtEntityEvent event) {
        if (entityStore.isMannequinPart(event.getRightClicked())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDamage(EntityDamageEvent event) {
        if (!entityStore.isMannequinPart(event.getEntity())) {
            return;
        }

        event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlayerAttack(PrePlayerAttackEntityEvent event) {
        if (entityStore.isMannequinPart(event.getAttacked())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onArmorStandManipulate(PlayerArmorStandManipulateEvent event) {
        if (entityStore.isMannequinPart(event.getRightClicked())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onKnockback(EntityKnockbackEvent event) {
        if (entityStore.isMannequinPart(event.getEntity())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlayerLeash(PlayerLeashEntityEvent event) {
        if (entityStore.isMannequinPart(event.getEntity())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlayerUnleash(PlayerUnleashEntityEvent event) {
        if (entityStore.isMannequinPart(event.getEntity())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onUnleash(EntityUnleashEvent event) {
        if (!(event.getEntity() instanceof PufferFish lead) || !entityStore.isOwnedEntity(lead)) {
            return;
        }

        event.setDropLeash(false);

        UUID baseId = entityStore.readBaseId(lead);

        scheduler.runSync(() -> entitySync.restoreLead(baseId));
    }

    @EventHandler
    public void onEntitiesLoad(EntitiesLoadEvent event) {
        List<Entity> relevant = event.getEntities().stream().filter(entityStore::isMannequinPart).toList();

        if (relevant.isEmpty()) {
            return;
        }

        entitySync.queueLoadedEntities(relevant);
    }

    @EventHandler
    public void onEntityRemove(EntityRemoveEvent event) {
        EntityRemoveEvent.Cause cause = event.getCause();

        if (cause == EntityRemoveEvent.Cause.UNLOAD || cause == EntityRemoveEvent.Cause.PLAYER_QUIT) {
            return;
        }

        if (event.getEntity() instanceof ItemDisplay base && entityStore.isBase(base)) {
            entitySync.checkRemovedBase(base, base.getWorld());
        }
    }

    private void handleMannequinClick(Player player, PlacedMannequin mannequin) {
        if (clickCooldown.absorbRepeatedClick(player)) {
            return;
        }

        if (player.isSneaking()) {
            pickUpOnSneakClick(player, mannequin);
            return;
        }

        openMenu(player, mannequin);
    }

    private void pickUpOnSneakClick(Player player, PlacedMannequin mannequin) {
        Messages texts = messages.get();

        if (!access.canPickUp(player, mannequin)) {
            text.send(player, texts.cannotPickUp());
            return;
        }

        if (!access.isWithinEditDistance(player, mannequin.base())) {
            text.send(player, texts.tooFar());
            return;
        }

        if (placer.pickUp(player, mannequin)) {
            clickCooldown.startCooldown(player);
        }
    }

    private void openMenu(Player player, PlacedMannequin mannequin) {
        String denial = access.resolveEditDenial(player, mannequin);

        if (denial != null) {
            text.send(player, denial);
            return;
        }

        if (!access.isWithinEditDistance(player, mannequin.base())) {
            text.send(player, messages.get().tooFar());
            return;
        }

        menus.openMenu(player, mannequin);
    }
}