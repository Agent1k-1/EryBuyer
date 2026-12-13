package com.agent1k.core.commands;

import com.agent1k.core.EryBuyer;
import com.agent1k.core.action.ActionType;
import com.agent1k.core.papi.Placeholders;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.stream.Collectors;

public class AutoBuyerCommand implements CommandExecutor {

    private final EryBuyer plugin;

    public AutoBuyerCommand(@NotNull EryBuyer plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player)) return true;
        Player player = (Player) sender;

        if (!player.hasPermission("erybuyer.autobuyer")) {
            ActionType.dispatchAll(plugin, player,plugin.getMessagesConfig().getMessageNoPermission());
            return true;
        }

        plugin.getAutoBuyerManager().toggleAutobuyer(player);

        List<String> lines = plugin.getMessagesConfig().getMessageAutoBuyerStatus().stream()
                .map(line -> Placeholders.apply(line, player))
                .collect(Collectors.toList());
        ActionType.dispatchAll(plugin, player,lines);
        return true;
    }
}