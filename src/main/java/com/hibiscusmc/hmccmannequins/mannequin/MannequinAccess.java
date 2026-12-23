package com.hibiscusmc.hmccmannequins.mannequin;

import com.hibiscusmc.hmccmannequins.config.Messages;
import com.hibiscusmc.hmccmannequins.config.Settings;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import team.hypox.config.core.ConfigHolder;
import team.unnamed.inject.Inject;
import team.unnamed.inject.Singleton;

/**
 * Decides who may change a mannequin. Admins always may. Everyone else needs the use permission and the permission
 * of the type, and must own the mannequin or be trusted on it. Mannequins of the server are for admins only.
 * Call from the main thread only.
 */
@Singleton
public final class MannequinAccess {

    @Inject
    private ConfigHolder<Settings> settings;

    @Inject
    private ConfigHolder<Messages> messages;

    public boolean isAdmin(@NotNull Player player) {
        return player.hasPermission(MannequinPermissions.ADMIN);
    }

    public boolean isWithinEditDistance(@NotNull Player player, @NotNull ItemDisplay base) {
        if (!player.getWorld().equals(base.getWorld())) {
            return false;
        }

        double maxDistance = settings.get().maxEditDistance();

        return player.getLocation().distanceSquared(base.getLocation()) <= maxDistance * maxDistance;
    }

    /**
     * Whether the player may change the mannequin right now: it still exists, the player is close enough and
     * {@link #resolveEditDenial} finds nothing against it.
     */
    public boolean canEdit(@NotNull Player player, @NotNull PlacedMannequin mannequin) {
        ItemDisplay base = mannequin.base();

        return base.isValid()
                && isWithinEditDistance(player, base)
                && resolveEditDenial(player, mannequin) == null;
    }

    /**
     * @return null when the player may edit the mannequin, otherwise the message saying why not
     */
    public @Nullable String resolveEditDenial(@NotNull Player player, @NotNull PlacedMannequin mannequin) {
        Messages texts = messages.get();
        MannequinType type = mannequin.type();

        if (type == null) {
            return texts.typeRemoved();
        }

        if (isAdmin(player)) {
            return null;
        }

        if (!player.hasPermission(MannequinPermissions.USE)) {
            return texts.notAllowed();
        }

        if (!player.hasPermission(type.permission())) {
            return texts.noTypePermission();
        }

        if (mannequin.isServerOwned()) {
            return texts.adminOnly();
        }

        boolean allowed = mannequin.isOwnedBy(player.getUniqueId()) || mannequin.isTrusted(player.getUniqueId());

        return allowed ? null : texts.notAllowed();
    }

    /**
     * Only the owner and admins can pick a mannequin up, trusted players can't.
     */
    public boolean canPickUp(@NotNull Player player, @NotNull PlacedMannequin mannequin) {
        return isAdmin(player) || mannequin.isOwnedBy(player.getUniqueId());
    }

    public boolean canManageTrust(@NotNull Player player, @NotNull PlacedMannequin mannequin) {
        return canPickUp(player, mannequin);
    }
}