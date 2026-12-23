package com.hibiscusmc.hmccmannequins.util;

import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import team.unnamed.inject.Inject;
import team.unnamed.inject.Singleton;

/**
 * Runs tasks on the main thread or off it through the Bukkit scheduler.
 */
@Singleton
public final class SchedulerUtil {

    @Inject
    private Plugin plugin;

    /**
     * Runs the task on the main thread: right away when already there, otherwise on the next tick.
     */
    public void runSync(@NotNull Runnable task) {
        if (Bukkit.isPrimaryThread()) {
            task.run();
            return;
        }

        Bukkit.getScheduler().runTask(plugin, task);
    }

    public void runSyncLater(@NotNull Runnable task, long delayTicks) {
        Bukkit.getScheduler().runTaskLater(plugin, task, delayTicks);
    }

    public void runAsync(@NotNull Runnable task) {
        Bukkit.getScheduler().runTaskAsynchronously(plugin, task);
    }
}