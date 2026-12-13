package com.agent1k.core.listeners;

import com.agent1k.core.EryBuyer;
import com.agent1k.core.action.ActionType;
import com.agent1k.api.event.PlayerSellEvent;
import com.agent1k.core.buyer.boosters.PlayerBooster;
import com.agent1k.core.gui.entry.Entry;
import com.agent1k.core.papi.Placeholders;
import com.agent1k.core.utils.inventory.InventoryUtils;
import java.util.List;
import java.util.stream.Collectors;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.jetbrains.annotations.NotNull;

public class InventoryListener implements Listener {

    private final EryBuyer plugin;

    public InventoryListener(@NotNull EryBuyer plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onInventoryClick(@NotNull InventoryClickEvent e) {
        String menuId = plugin.getBuyerGUI().getMenuId(e.getView().getTopInventory());
        if (menuId == null) return;
        e.setCancelled(true);

        int slot = e.getRawSlot();
        if (slot < 0 || slot >= e.getView().getTopInventory().getSize()) return;
        if (!(e.getWhoClicked() instanceof Player)) return;
        Player p = (Player) e.getWhoClicked();

        if (e.getClick() == org.bukkit.event.inventory.ClickType.DROP) {
            toggleAutoBuyer(p, menuId, slot);
            return;
        }
        List<String> actions = plugin.getBuyerGUI().getActions(menuId, slot, e.getClick());
        if (actions == null) return;
        for (String raw : actions) {
            String line = raw.trim();
            if (line.regionMatches(true, 0, "[sell]", 0, 6)) {
                sell(p, menuId, slot, line.substring(6).trim());
            } else {
                ActionType.dispatch(plugin, p, raw);
            }
        }
    }

    private void toggleAutoBuyer(Player p, String menuId, int slot) {
        if (plugin.getBestManager() != null && plugin.getBestManager().isBestMenu(menuId)) return;
        Entry entry = plugin.getBuyerGUI().getEntry(menuId, slot);
        if (entry == null || entry.priceX1 <= 0 || !p.hasPermission("erybuyer.autobuyer")) return;
        plugin.getAutoBuyerSettings().runForPlayer(p, () -> {
            plugin.getAutoBuyerSettings().setItemEnabled(p.getUniqueId(), entry.material,
                    !plugin.getAutoBuyerSettings().isItemEnabled(p.getUniqueId(), entry.material));
            plugin.getAutoBuyerManager().markDirty(p);
            plugin.getBuyerGUI().refreshOpenInventory(p);
        });
    }

    private void sell(Player p, String menuId, int slot, String argument) {
        if (plugin.getAutoBuyerManager().isAutobuyerEnabled(p)) return;
        int amount;
        if (argument.equalsIgnoreCase("all")) {
            amount = -1;
        } else {
            try {
                amount = Integer.parseInt(argument);
            } catch (NumberFormatException ex) {
                return;
            }
            if (amount <= 0) return;
        }
        if (plugin.getBestManager() != null && plugin.getBestManager().isBestMenu(menuId)
                && plugin.getBestManager().getActiveBySlot(slot) != null) {
            plugin.getBestManager().sell(p, slot, amount);
            return;
        }
        Entry entry = plugin.getBuyerGUI().getEntry(menuId, slot);
        if (entry == null || entry.priceX1 <= 0) return;
        int count = InventoryUtils.count(p, entry);
        int requested = amount == -1 ? count : amount;
        if (requested == 0 || count < requested) {
            List<String> lines = plugin.getMessagesConfig().getMessageNoItem().stream()
                    .map(line -> Placeholders.apply(line, p, entry, requested))
                    .collect(Collectors.toList());
            ActionType.dispatchAll(plugin, p, lines);
            playNoItemSound(p);
            return;
        }
        processSale(p, entry, requested, entry.priceX1);
    }

    @EventHandler
    public void onInventoryDrag(org.bukkit.event.inventory.InventoryDragEvent event) {
        if (plugin.getBuyerGUI().getMenuId(event.getView().getTopInventory()) != null) event.setCancelled(true);
    }

    private void processSale(@NotNull Player p, @NotNull Entry entry, int requestedAmount, double unitPrice) {
        int actualAmount = InventoryUtils.remove(p, entry, requestedAmount);

        if (actualAmount == 0) {
            List<String> lines = plugin.getMessagesConfig().getMessageNoItem().stream()
                    .map(line -> Placeholders.apply(line, p, entry, requestedAmount))
                    .collect(Collectors.toList());
            ActionType.dispatchAll(plugin, p,lines);
            playNoItemSound(p);
            return;
        }

        PlayerBooster booster = plugin.getDataBase().getPlayerData(p.getUniqueId());
        double basePrice = unitPrice * actualAmount;
        double multiplier = plugin.getBoosterManager().getMoneyMultiplier(booster);
        double totalPrice = basePrice * multiplier;

        Economy econ = plugin.getEconomyManager().getEconomy();
        if (econ != null) econ.depositPlayer(p, totalPrice);

        long pointsEarned = (long) entry.pointsX1 * actualAmount;
        plugin.getBoosterManager().addPointsAndCheckLevelUp(p, booster, pointsEarned);

        int tokensEarned = entry.tokensX1 * actualAmount;
        if (tokensEarned > 0) plugin.getDataBase().addTokens(p.getUniqueId(), tokensEarned);

        plugin.getScheduler().runAsync(() -> plugin.getDataBase().save(booster));

        Bukkit.getPluginManager().callEvent(
                new PlayerSellEvent(p, entry.material, actualAmount, totalPrice, pointsEarned));

        List<String> lines = plugin.getMessagesConfig().getMessageSuccessfullyBuyer().stream()
                .map(line -> Placeholders.apply(line, p, entry, actualAmount, totalPrice))
                .collect(Collectors.toList());
        ActionType.dispatchAll(plugin, p,lines);
        playExchangeSound(p);
    }

    private void playSound(@NotNull Player p, @NotNull String soundName, float volume, float pitch, boolean enabled) {
        if (!enabled) return;
        try {
            Sound sound = Sound.valueOf(soundName);
            p.playSound(p.getLocation(), sound, volume, pitch);
        } catch (IllegalArgumentException ignored) {
        }
    }

    private void playNoItemSound(@NotNull Player p) {
        playSound(p, plugin.getConfigManager().getSoundNoItem(),
                plugin.getConfigManager().getSoundNoItemVolume(),
                plugin.getConfigManager().getSoundNoItemPitch(),
                plugin.getConfigManager().isSoundNoItemEnabled());
    }

    private void playExchangeSound(@NotNull Player p) {
        playSound(p, plugin.getConfigManager().getSoundExchange(),
                plugin.getConfigManager().getSoundExchangeVolume(),
                plugin.getConfigManager().getSoundExchangePitch(),
                plugin.getConfigManager().isSoundExchangeEnabled());
    }
}