package com.agent1k.core.action.impl;

import com.agent1k.core.EryBuyer;
import com.agent1k.core.action.ActionType;
import com.agent1k.core.action.Action;
import com.agent1k.api.event.PlayerSellEvent;
import com.agent1k.core.gui.entry.Entry;
import com.agent1k.core.papi.Placeholders;
import com.agent1k.core.utils.inventory.InventoryUtils;
import java.util.List;
import java.util.stream.Collectors;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public final class SellAction implements Action {
    @Override
    public void execute(@NotNull String actionLine, @NotNull EryBuyer plugin, @NotNull Player player) {
    }

    @Override
    public void execute(@NotNull String actionLine, @NotNull EryBuyer plugin, @NotNull Player player,
                        String menuId, int slot) {
        if (menuId == null || slot < 0) return;
        sell(plugin, player, menuId, slot, actionLine.substring(6).trim());
    }

    private void sell(EryBuyer plugin, Player p, String menuId, int slot, String argument) {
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
            Entry offer = plugin.getPriceManager().preview(p, entry);
            List<String> lines = plugin.getMessagesConfig().getMessageNoItem().stream()
                    .map(line -> Placeholders.apply(line, p, offer, requested))
                    .collect(Collectors.toList());
            ActionType.dispatchAll(plugin, p, lines);
            playNoItemSound(plugin, p);
            return;
        }
        processSale(plugin, p, entry, requested);
    }

    private void processSale(EryBuyer plugin, @NotNull Player p, @NotNull Entry entry, int requestedAmount) {
        if (!plugin.getCategoryManager().preparePlayer(p.getUniqueId())) return;
        String categoryId = plugin.getCategoryManager().getResolver().forEntry(entry);
        Entry offer = plugin.getPriceManager().quote(p, entry, categoryId);
        if (offer.priceX1 <= 0 || !Double.isFinite(offer.priceX1 * requestedAmount)) return;
        int actualAmount = InventoryUtils.remove(p, entry, requestedAmount);

        if (actualAmount == 0) {
            List<String> lines = plugin.getMessagesConfig().getMessageNoItem().stream()
                    .map(line -> Placeholders.apply(line, p, offer, requestedAmount))
                    .collect(Collectors.toList());
            ActionType.dispatchAll(plugin, p,lines);
            playNoItemSound(plugin, p);
            return;
        }

        double totalPrice = offer.priceX1 * actualAmount;

        Economy econ = plugin.getEconomyManager().getEconomy();
        if (econ != null) econ.depositPlayer(p, totalPrice);

        long pointsEarned = (long) entry.pointsX1 * actualAmount;
        plugin.getCategoryManager().addPoints(p, categoryId, pointsEarned);

        int tokensEarned = entry.tokensX1 * actualAmount;
        if (tokensEarned > 0) plugin.getDataBase().addTokens(p.getUniqueId(), tokensEarned);


        Bukkit.getPluginManager().callEvent(
                new PlayerSellEvent(p, entry.material, actualAmount, totalPrice, pointsEarned));

        List<String> lines = plugin.getMessagesConfig().getMessageSuccessfullyBuyer().stream()
                .map(line -> Placeholders.apply(line, p, offer, actualAmount, totalPrice))
                .collect(Collectors.toList());
        ActionType.dispatchAll(plugin, p,lines);
        playExchangeSound(plugin, p);
    }

    private void playSound(@NotNull Player p, @NotNull String soundName, float volume, float pitch, boolean enabled) {
        if (!enabled) return;
        try {
            Sound sound = Sound.valueOf(soundName);
            p.playSound(p.getLocation(), sound, volume, pitch);
        } catch (IllegalArgumentException ignored) {
        }
    }

    private void playNoItemSound(EryBuyer plugin, @NotNull Player p) {
        playSound(p, plugin.getConfigManager().getSoundNoItem(),
                plugin.getConfigManager().getSoundNoItemVolume(),
                plugin.getConfigManager().getSoundNoItemPitch(),
                plugin.getConfigManager().isSoundNoItemEnabled());
    }

    private void playExchangeSound(EryBuyer plugin, @NotNull Player p) {
        playSound(p, plugin.getConfigManager().getSoundExchange(),
                plugin.getConfigManager().getSoundExchangeVolume(),
                plugin.getConfigManager().getSoundExchangePitch(),
                plugin.getConfigManager().isSoundExchangeEnabled());
    }
}
