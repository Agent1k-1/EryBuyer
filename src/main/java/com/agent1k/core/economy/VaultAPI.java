package com.agent1k.core.economy;

import com.agent1k.core.utils.HexUtils;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class VaultAPI {

    private final JavaPlugin plugin;
    private Economy economy;
    private final boolean enabled;

    public VaultAPI(@NotNull JavaPlugin plugin) {
        this.plugin = plugin;
        this.enabled = setup();
    }

    private boolean setup() {
        if (plugin.getServer().getPluginManager().getPlugin("Vault") == null) return false;

        RegisteredServiceProvider<Economy> rsp = plugin.getServer().getServicesManager().getRegistration(Economy.class);
        if (rsp == null) return false;

        economy = rsp.getProvider();
        return economy != null;
    }

    public boolean isEnabled() {
        return enabled;
    }

    @NotNull
    public String getStatus() {
        if (enabled) {
            return HexUtils.colorize("&fVault: &aподключен");
        } else {
            return HexUtils.colorize("&fVault: &cне удалось подключить");
        }
    }

    @Nullable
    public Economy getEconomy() {
        return economy;
    }
}