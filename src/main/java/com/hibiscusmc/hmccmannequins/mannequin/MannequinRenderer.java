package com.hibiscusmc.hmccmannequins.mannequin;

import com.destroystokyo.paper.profile.ProfileProperty;
import com.hibiscusmc.hmccmannequins.config.Mannequins;
import com.hibiscusmc.hmccmannequins.hook.hmccosmetics.CosmeticsHook;
import com.hibiscusmc.hmccmannequins.util.Logger;
import io.papermc.paper.datacomponent.item.ResolvableProfile;
import org.bukkit.Location;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.PufferFish;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Transformation;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;
import team.unnamed.inject.Inject;
import team.unnamed.inject.Singleton;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Makes the entities of a mannequin match its type and equipment. The base item display carries the data and, for
 * item types, shows the model. An interaction entity is the click hitbox, and the figure wears armor and hand items:
 * an invisible mannequin over an item model, or a visible mannequin or armor stand. Armor stands and a pufferfish
 * hold the backpack, the balloon and its lead. Cosmetics are authored for HMCCosmetics' armor stand head rig, so the
 * stands copy its flags and offsets.
 */
@Singleton
public final class MannequinRenderer {
    private static final Map<String, EquipmentSlot> WORN_SLOTS = Map.of(
            "HELMET", EquipmentSlot.HEAD,
            "CHESTPLATE", EquipmentSlot.CHEST,
            "LEGGINGS", EquipmentSlot.LEGS,
            "BOOTS", EquipmentSlot.FEET,
            "MAINHAND", EquipmentSlot.HAND,
            "OFFHAND", EquipmentSlot.OFF_HAND
    );
    private static final String BACKPACK_SLOT = "BACKPACK";
    private static final String BALLOON_SLOT = "BALLOON";

    private final Set<String> reportedUnshowableBalloons
            = ConcurrentHashMap.newKeySet();

    @Inject
    private MannequinEntityStore entityStore;

    @Inject
    private CosmeticItemBuilder itemBuilder;

    @Inject
    private CosmeticsHook cosmeticsHook;

    @Inject
    private MannequinTypes types;

    @Inject
    private MannequinKeys keys;

    /**
     * Applies the model of the type to the base entity and makes sure the hitbox exists and has the right size.
     */
    public void renderBase(@NotNull PlacedMannequin mannequin) {
        MannequinType type = mannequin.type();

        if (type == null) {
            return;
        }

        ItemDisplay base = mannequin.base();
        MannequinType.ModelSpec model = type.model();

        base.setItemStack(model.type() == Mannequins.Model.ModelType.ITEM ? buildModelItem(model) : null);
        base.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
        base.setBillboard(Display.Billboard.FIXED);
        base.setInvulnerable(true);
        base.setPersistent(true);
        base.setTransformation(new Transformation(
                new Vector3f((float) model.offset().x(), (float) model.offset().y(), (float) model.offset().z()),
                new AxisAngle4f(),
                new Vector3f((float) model.scale(), (float) model.scale(), (float) model.scale()),
                new AxisAngle4f()
        ));

        renderHitbox(mannequin, type);
    }

    /**
     * Makes the figure and cosmetic entities match the equipment. Without equipment an item type keeps only the
     * hitbox, while the other types keep their bare figure too.
     */
    public void renderMannequin(@NotNull PlacedMannequin mannequin, @NotNull MannequinEquipment equipment) {
        ItemDisplay base = mannequin.base();
        MannequinType type = mannequin.type();
        boolean itemType = type == null || type.model().type() == Mannequins.Model.ModelType.ITEM;

        if (equipment.isEmpty() && itemType) {
            entityStore.removeOwnedEntitiesExcept(base, MannequinEntityStore.HITBOX_ROLE);
            return;
        }

        if (type == null) {
            return;
        }

        Location figureLocation = resolveFigureLocation(base, type);
        List<Entity> owned = entityStore.findOwnedEntities(base);
        LivingEntity figure = resolveFigure(base, type, owned, figureLocation);

        applyFigureState(mannequin, type, figure, figureLocation, equipment);

        renderBackpack(base, type, owned, equipment, figureLocation);
        renderBalloon(base, type, figure, owned, equipment, figureLocation);
    }

    private LivingEntity resolveFigure(ItemDisplay base, MannequinType type, List<Entity> owned, Location figureLocation) {
        boolean armorStand = type.model().type() == Mannequins.Model.ModelType.ARMOR_STAND;
        Class<? extends LivingEntity> figureClass = armorStand ? ArmorStand.class : Mannequin.class;
        LivingEntity existing = entityStore.findByRole(owned, MannequinEntityStore.HUMANOID_ROLE, LivingEntity.class);

        if (figureClass.isInstance(existing)) {
            return existing;
        }

        entityStore.removeOwnedEntity(base, existing);

        if (armorStand) {
            return entityStore.spawnOwned(base, figureLocation, MannequinEntityStore.HUMANOID_ROLE,
                    ArmorStand.class, this::configureFigureStand);
        }

        return entityStore.spawnOwned(base, figureLocation, MannequinEntityStore.HUMANOID_ROLE,
                Mannequin.class, this::configureHumanoid);
    }

    private ItemStack buildModelItem(MannequinType.ModelSpec model) {
        ItemStack item = new ItemStack(model.material());
        ItemMeta meta = item.getItemMeta();

        if (model.itemModel() != null) {
            meta.setItemModel(model.itemModel());
        }

        if (model.customModelData() > 0) {
            meta.setCustomModelData(model.customModelData());
        }

        item.setItemMeta(meta);

        return item;
    }

    private void renderHitbox(PlacedMannequin mannequin, MannequinType type) {
        ItemDisplay base = mannequin.base();
        List<Entity> owned = entityStore.findOwnedEntities(base);
        Interaction hitbox = entityStore.findByRole(owned, MannequinEntityStore.HITBOX_ROLE, Interaction.class);

        if (hitbox == null) {
            hitbox = entityStore.spawnOwned(base, base.getLocation(), MannequinEntityStore.HITBOX_ROLE,
                    Interaction.class, this::configureHitbox);
        }

        hitbox.setInteractionWidth(type.hitbox().width());
        hitbox.setInteractionHeight(type.hitbox().height());
        teleportIfMoved(hitbox, base.getLocation());
    }

    private Location resolveFigureLocation(ItemDisplay base, MannequinType type) {
        Location location = base.getLocation();
        MannequinType.CosmeticsSpec cosmetics = type.cosmetics();
        float yaw = location.getYaw() + cosmetics.yawOffset();
        MannequinOffset offset = cosmetics.offset().rotatedByYaw(yaw);
        Location figure = location.clone().add(offset.x(), offset.y(), offset.z());

        figure.setYaw(yaw);
        figure.setPitch(0.0f);

        return figure;
    }

    private void configureHitbox(Interaction hitbox) {
        hitbox.setResponsive(true);
        hitbox.setInvulnerable(true);
        hitbox.setPersistent(true);
    }

    private void configureHumanoid(Mannequin humanoid) {
        humanoid.setInvulnerable(true);
        humanoid.setSilent(true);
        humanoid.setAI(false);
        humanoid.setGravity(false);
        humanoid.setCollidable(false);
        humanoid.setCustomNameVisible(false);
        humanoid.setRemoveWhenFarAway(false);
        humanoid.setPersistent(true);
        humanoid.setImmovable(true);
        humanoid.setDescription(null);
    }

    /**
     * A marker, so that clicks go through to the hitbox.
     */
    private void configureFigureStand(ArmorStand stand) {
        stand.setMarker(true);
        stand.setArms(true);
        stand.setBasePlate(true);
        stand.setGravity(false);
        stand.setSilent(true);
        stand.setInvulnerable(true);
        stand.setCollidable(false);
        stand.setPersistent(true);
    }

    private void applyFigureState(
            PlacedMannequin mannequin,
            MannequinType type,
            LivingEntity figure,
            Location figureLocation,
            MannequinEquipment equipment
    ) {
        teleportIfMoved(figure, figureLocation);
        applyScale(figure, type.cosmetics().scale());
        figure.setInvisible(type.model().type() == Mannequins.Model.ModelType.ITEM);

        if (type.model().type() == Mannequins.Model.ModelType.NPC && figure instanceof Mannequin npc) {
            String chosenSkin = mannequin.base().getPersistentDataContainer().get(keys.skin(), PersistentDataType.STRING);

            applySkin(npc, types.findWornSkin(chosenSkin, type), mannequin.owner());
        }

        Set<EquipmentSlot> filled = new HashSet<>();

        equipment.entries().forEach((slot, entry) -> {
            EquipmentSlot equipmentSlot = WORN_SLOTS.get(slot);
            CosmeticView cosmetic = equipmentSlot == null ? null : cosmeticsHook.findCosmetic(entry.cosmeticId());
            ItemStack item = cosmetic == null ? null : itemBuilder.buildDisplayedItem(cosmetic, entry.colorHex());

            if (item != null) {
                figure.getEquipment().setItem(equipmentSlot, item, true);
                filled.add(equipmentSlot);
            }
        });

        WORN_SLOTS.values().stream()
                .filter(slot -> !filled.contains(slot))
                .forEach(slot -> figure.getEquipment().setItem(slot, null, true));
    }

    private void applySkin(Mannequin npc, @Nullable MannequinSkin skin, @Nullable UUID owner) {
        ResolvableProfile profile = buildSkinProfile(skin, owner);

        if (!profile.equals(npc.getProfile())) {
            npc.setProfile(profile);
        }
    }

    private ResolvableProfile buildSkinProfile(@Nullable MannequinSkin skin, @Nullable UUID owner) {
        if (skin != null && skin.textureValue() != null) {
            return ResolvableProfile.resolvableProfile()
                    .addProperty(new ProfileProperty("textures", skin.textureValue()))
                    .build();
        }

        if (skin != null) {
            return ResolvableProfile.resolvableProfile().name(skin.playerName()).build();
        }

        if (owner != null) {
            return ResolvableProfile.resolvableProfile().uuid(owner).build();
        }

        return Mannequin.defaultProfile();
    }

    private void renderBackpack(
            ItemDisplay base,
            MannequinType type,
            List<Entity> owned,
            MannequinEquipment equipment,
            Location figureLocation
    ) {
        ArmorStand existing = entityStore.findByRole(owned, MannequinEntityStore.BACKPACK_ROLE, ArmorStand.class);
        MannequinEquipment.Entry entry = equipment.findEntry(BACKPACK_SLOT);
        CosmeticView cosmetic = entry == null ? null : cosmeticsHook.findCosmetic(entry.cosmeticId());
        ItemStack item = cosmetic == null ? null : itemBuilder.buildDisplayedItem(cosmetic, entry.colorHex());

        if (item == null) {
            entityStore.removeOwnedEntity(base, existing);
            return;
        }

        double scale = type.cosmetics().scale();
        MannequinOffset placed = type.cosmetics().backpackOffset().scaledBy(scale).rotatedByYaw(figureLocation.getYaw());
        Location location = figureLocation.clone().add(placed.x(), placed.y(), placed.z());

        ArmorStand stand = existing != null
                ? existing
                : entityStore.spawnOwned(base, location, MannequinEntityStore.BACKPACK_ROLE,
                        ArmorStand.class, this::configureBackpackStand);

        teleportIfMoved(stand, location);
        applyScale(stand, scale);
        stand.getEquipment().setHelmet(item, true);
    }

    private void renderBalloon(
            ItemDisplay base,
            MannequinType type,
            LivingEntity figure,
            List<Entity> owned,
            MannequinEquipment equipment,
            Location figureLocation
    ) {
        ArmorStand existingStand = entityStore.findByRole(owned, MannequinEntityStore.BALLOON_ROLE, ArmorStand.class);
        PufferFish existingLead = entityStore.findByRole(owned, MannequinEntityStore.BALLOON_LEAD_ROLE, PufferFish.class);
        MannequinEquipment.Entry entry = equipment.findEntry(BALLOON_SLOT);
        CosmeticView cosmetic = entry == null ? null : cosmeticsHook.findCosmetic(entry.cosmeticId());
        ItemStack item = cosmetic == null || cosmetic.balloon() == null ? null : buildBalloonItem(cosmetic, entry.colorHex());

        if (item == null) {
            entityStore.removeOwnedEntity(base, existingStand);
            entityStore.removeOwnedEntity(base, existingLead);
            return;
        }

        MannequinType.CosmeticsSpec cosmetics = type.cosmetics();
        double scale = cosmetics.scale();
        MannequinOffset adjustment = cosmetics.balloonOffset().rotatedByYaw(figureLocation.getYaw());
        MannequinOffset placed = cosmetic.balloon().offset().translatedBy(adjustment).scaledBy(scale);
        Location location = figureLocation.clone().add(placed.x(), placed.y(), placed.z());

        ArmorStand stand = existingStand != null
                ? existingStand
                : entityStore.spawnOwned(base, location, MannequinEntityStore.BALLOON_ROLE,
                        ArmorStand.class, this::configureBalloonStand);

        teleportIfMoved(stand, location);
        applyScale(stand, scale * cosmetics.balloonScale());
        stand.getEquipment().setHelmet(item, true);

        if (!cosmetic.balloon().showLead()) {
            entityStore.removeOwnedEntity(base, existingLead);
            return;
        }

        PufferFish lead = existingLead != null
                ? existingLead
                : entityStore.spawnOwned(base, location, MannequinEntityStore.BALLOON_LEAD_ROLE,
                        PufferFish.class, this::configureBalloonLead);

        teleportIfMoved(lead, location);
        entityStore.attachBalloonLead(lead, figure);
    }

    private @Nullable ItemStack buildBalloonItem(CosmeticView cosmetic, @Nullable String colorHex) {
        if (cosmetic.balloon().modelEngine()) {
            reportUnshowableBalloon(cosmetic.id(), "uses a ModelEngine model");
            return null;
        }

        ItemStack item = itemBuilder.buildDisplayedItem(cosmetic, colorHex);

        if (item == null) {
            reportUnshowableBalloon(cosmetic.id(), "has no item");
        }

        return item;
    }

    private void reportUnshowableBalloon(String cosmeticId, String reason) {
        if (reportedUnshowableBalloons.add(cosmeticId)) {
            Logger.log("Balloon {} {} and cannot be shown on mannequins.", cosmeticId, reason);
        }
    }

    private void teleportIfMoved(Entity entity, Location target) {
        Location current = entity.getLocation();

        if (current.distanceSquared(target) > 1.0E-4 || current.getYaw() != target.getYaw()) {
            entity.teleport(target);
        }
    }

    private void applyScale(LivingEntity entity, double scale) {
        AttributeInstance attribute = entity.getAttribute(Attribute.SCALE);

        if (attribute != null) {
            attribute.setBaseValue(scale);
        }
    }

    private void configureInvisibleStand(ArmorStand stand) {
        stand.setInvisible(true);
        stand.setMarker(true);
        stand.setGravity(false);
        stand.setSilent(true);
        stand.setInvulnerable(true);
        stand.setCollidable(false);
        stand.setPersistent(true);
    }

    private void configureBackpackStand(ArmorStand stand) {
        configureInvisibleStand(stand);
        stand.setVisualFire(true);
    }

    private void configureBalloonStand(ArmorStand stand) {
        configureInvisibleStand(stand);
        stand.setSmall(true);
    }

    private void configureBalloonLead(PufferFish lead) {
        lead.setInvisible(true);
        lead.setSilent(true);
        lead.setInvulnerable(true);
        lead.setAI(false);
        lead.setGravity(false);
        lead.setCollidable(false);
        lead.setRemoveWhenFarAway(false);
        lead.setPersistent(true);
    }
}