package com.hibiscusmc.hmccmannequins.mannequin;

import com.hibiscusmc.hmccmannequins.config.Settings;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionAttachmentInfo;
import org.jetbrains.annotations.NotNull;
import team.hypox.config.core.ConfigHolder;
import team.unnamed.inject.Inject;
import team.unnamed.inject.Singleton;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * How many mannequins a player may place. -1 means unlimited.
 */
@Singleton
public final class MannequinLimits {
    public static final int UNLIMITED = -1;

    @Inject
    private ConfigHolder<Settings> settings;

    /**
     * Without stacking the highest of the default and every permission value counts. With stacking the default and
     * all permission values are added. An unlimited default or an unlimited permission makes the result unlimited.
     */
    public static int resolveLimit(int defaultLimit, boolean stack, Collection<Integer> permissionLimits, boolean unlimitedPermission) {
        if (unlimitedPermission || defaultLimit < 0) {
            return UNLIMITED;
        }

        long result = defaultLimit;

        for (int permissionLimit : permissionLimits) {
            if (permissionLimit < 0) {
                continue;
            }

            result = stack ? result + permissionLimit : Math.max(result, permissionLimit);
        }

        return (int) Math.min(result, Integer.MAX_VALUE);
    }

    public static boolean isReached(int limit, int placed) {
        return limit != UNLIMITED && placed >= limit;
    }

    /**
     * Reads the limit from the config and the effective permissions of the player. Admins have no limit.
     */
    public int findLimit(@NotNull Player player) {
        Settings.Limits limits = settings.get().limits();

        if (player.hasPermission(MannequinPermissions.ADMIN)) {
            return UNLIMITED;
        }

        List<Integer> permissionLimits = new ArrayList<>();
        boolean unlimited = player.hasPermission(MannequinPermissions.LIMIT_UNLIMITED);

        for (PermissionAttachmentInfo info : player.getEffectivePermissions()) {
            String permission = info.getPermission();

            if (!info.getValue() || !permission.startsWith(MannequinPermissions.LIMIT_PREFIX)) {
                continue;
            }

            try {
                permissionLimits.add(Integer.parseInt(permission.substring(MannequinPermissions.LIMIT_PREFIX.length())));
            } catch (NumberFormatException exception) {
                continue;
            }
        }

        return resolveLimit(limits.defaultAmount(), limits.stack(), permissionLimits, unlimited);
    }
}