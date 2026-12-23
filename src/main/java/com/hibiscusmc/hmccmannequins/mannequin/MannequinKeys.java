package com.hibiscusmc.hmccmannequins.mannequin;

import lombok.Getter;
import org.bukkit.NamespacedKey;
import org.bukkit.plugin.Plugin;
import team.unnamed.inject.Inject;
import team.unnamed.inject.Singleton;

/**
 * The persistent data keys. The base entity carries {@link #baseType}, {@link #owner}, {@link #trusted},
 * {@link #equipped}, {@link #skin} and {@link #entities}, the entities that belong to it carry {@link #ownedBy}, {@link #role}
 * and {@link #ownedLocation}, and the placeable item carries {@link #itemType}.
 */
@Getter
@Singleton
public final class MannequinKeys {
    private final NamespacedKey baseType;
    private final NamespacedKey owner;
    private final NamespacedKey trusted;
    private final NamespacedKey equipped;
    private final NamespacedKey skin;
    private final NamespacedKey entities;
    private final NamespacedKey ownedBy;
    private final NamespacedKey ownedLocation;
    private final NamespacedKey role;
    private final NamespacedKey itemType;

    @Inject
    public MannequinKeys(Plugin plugin) {
        this.baseType = new NamespacedKey(plugin, "base_type");
        this.owner = new NamespacedKey(plugin, "owner");
        this.trusted = new NamespacedKey(plugin, "trusted");
        this.equipped = new NamespacedKey(plugin, "equipped");
        this.skin = new NamespacedKey(plugin, "skin");
        this.entities = new NamespacedKey(plugin, "entities");
        this.ownedBy = new NamespacedKey(plugin, "owned_by");
        this.ownedLocation = new NamespacedKey(plugin, "owned_location");
        this.role = new NamespacedKey(plugin, "role");
        this.itemType = new NamespacedKey(plugin, "item_type");
    }
}