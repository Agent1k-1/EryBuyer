package com.agent1k.core.action.impl;

import com.agent1k.core.EryBuyer;
import com.agent1k.core.action.Action;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class CloseAction implements Action {

    @Override
    public void execute(@NotNull String actionLine, @NotNull EryBuyer plugin, @NotNull Player player) {
        player.closeInventory();
    }
}
