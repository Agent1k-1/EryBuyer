package com.agent1k.core.folia.impl.factory;

import com.agent1k.core.folia.FoliaDetector;
import com.agent1k.core.folia.Scheduler;
import com.agent1k.core.folia.impl.bukkit.BukkitSchedulerImpl;
import com.agent1k.core.folia.impl.FoliaSchedulerImpl;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

public final class SchedulerFactory {

    private SchedulerFactory() {
    }

    @NotNull
    public static Scheduler create(@NotNull Plugin plugin) {
        return FoliaDetector.isFolia() ? new FoliaSchedulerImpl(plugin) : new BukkitSchedulerImpl(plugin);
    }
}
