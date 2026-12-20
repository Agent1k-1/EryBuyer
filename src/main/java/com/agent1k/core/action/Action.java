package com.agent1k.core.action;

import com.agent1k.core.EryBuyer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public interface Action {

    void execute(@NotNull String actionLine, @NotNull EryBuyer plugin, @NotNull Player player);

    default void execute(@NotNull String actionLine, @NotNull EryBuyer plugin, @NotNull Player player,
                         String menuId, int slot) {
        execute(actionLine, plugin, player);
    }

    @NotNull
    default String parseArgument(@NotNull String actionLine) {
        String[] parts = actionLine.split("\\s+", 2);
        return parts.length > 1 ? parts[1].trim() : "";
    }
}
