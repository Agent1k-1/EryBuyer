package com.agent1k.core.commands.sub;

import com.agent1k.core.EryBuyer;
import com.agent1k.core.commands.AdbuyerCommand;
import com.agent1k.core.commands.subcommand;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class ReloadCMD implements subcommand {

    private final EryBuyer plugin;
    private final AdbuyerCommand root;

    public ReloadCMD(@NotNull EryBuyer plugin, @NotNull AdbuyerCommand root) {
        this.plugin = plugin;
        this.root = root;
    }

    @Override
    public @NotNull String getName() {
        return "reload";
    }

    @Override
    public @NotNull String getPermission() {
        return "erybuyer.adbuyer";
    }

    @Override
    public void execute(@NotNull Player player, @NotNull String[] args) {
        plugin.getConfigManager().reloadConfig();
        plugin.getMessagesConfig().reloadMessages();
        plugin.getBestManager().reload();
        plugin.getBuyerGUI().reloadMenus();
        plugin.getCategoryManager().reload();
        plugin.getAutoBuyerManager().reload();
        plugin.getShopManager().reload();

        root.send(player, plugin.getMessagesConfig().getMessageConfigReload());
    }
}
