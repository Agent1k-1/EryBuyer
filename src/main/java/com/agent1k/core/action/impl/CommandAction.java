package com.agent1k.core.action.impl;

import com.agent1k.core.EryBuyer;
import com.agent1k.core.action.Action;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class CommandAction implements Action {

    @Override
    public void execute(@NotNull String actionLine, @NotNull EryBuyer plugin, @NotNull Player player) {
        String command = parseArgument(actionLine);
        if (command.isEmpty()) return;
        plugin.getServer().dispatchCommand(player, command);
        reopenMenu(plugin, player);
    }

    private void reopenMenu(@NotNull EryBuyer plugin, @NotNull Player player) {
        String menuName = plugin.getBuyerGUI().getMenuId(player.getOpenInventory().getTopInventory());
        if (menuName == null) return;
        plugin.getScheduler().runForPlayerLater(player,
                () -> player.openInventory(plugin.getBuyerGUI().createInventory(player, menuName)), 1L);
    }
}
