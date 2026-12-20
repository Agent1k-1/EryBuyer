package com.agent1k.core.buyer.autobuyer.task;

import com.agent1k.core.EryBuyer;
import com.agent1k.core.action.ActionType;
import com.agent1k.api.event.PlayerSellEvent;
import com.agent1k.core.buyer.autobuyer.AutoBuyerManager;
import com.agent1k.core.folia.task.SchedulerTask;
import com.agent1k.core.gui.entry.Entry;
import com.agent1k.core.papi.Placeholders;
import com.agent1k.core.utils.inventory.InventoryUtils;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class AutoBuyerTask {

    private final EryBuyer plugin;
    private final AutoBuyerManager manager;
    private final Set<UUID> dirty = ConcurrentHashMap.newKeySet();

    private SchedulerTask task;

    public AutoBuyerTask(@NotNull EryBuyer plugin, @NotNull AutoBuyerManager manager) {
        this.plugin = plugin;
        this.manager = manager;
    }

    public void start() {
        if (task != null) return;
        long period = Math.max(1L, plugin.getConfigManager().getAutobuyerTime());
        task = plugin.getScheduler().runGlobalTimer(this::processDirtyPlayers, period, period);
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
        dirty.clear();
    }

    public void markDirty(@NotNull UUID uuid) {
        dirty.add(uuid);
    }

    public void forget(@NotNull UUID uuid) {
        dirty.remove(uuid);
    }

    private void processDirtyPlayers() {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            if (manager.isAutobuyerEnabled(player)) {
                dirty.add(player.getUniqueId());
            }
        }

        if (dirty.isEmpty()) return;

        Collection<Entry> entries = plugin.getBuyerGUI().getBuyableEntries();
        if (entries.isEmpty()) return;

        Iterator<UUID> it = dirty.iterator();
        while (it.hasNext()) {
            UUID uuid = it.next();
            it.remove();

            Player player = plugin.getServer().getPlayer(uuid);
            if (player == null || !player.isOnline()) continue;

            plugin.getScheduler().runForPlayer(player, () -> {
                if (player.isOnline()) processPlayer(player, entries);
            });
        }
    }

    private void processPlayer(@NotNull Player player, @NotNull Collection<Entry> entries) {
        if (!manager.isAutobuyerEnabled(player)) return;
        if (!plugin.getAutoBuyerSettings().isLoaded(player.getUniqueId())) {
            plugin.getAutoBuyerSettings().load(player.getUniqueId()).whenComplete((ignored, error) -> {
                if (error == null && plugin.isEnabled()) markDirty(player.getUniqueId());
            });
            return;
        }
        for (Entry entry : entries) {
            if (!isSellable(entry)) continue;
            if (!plugin.getAutoBuyerSettings().isItemEnabled(player.getUniqueId(), entry.material)) continue;

            int count = InventoryUtils.count(player, entry);
            if (count == 0) continue;
            if (!plugin.getCategoryManager().preparePlayer(player.getUniqueId())) return;
            String categoryId = plugin.getCategoryManager().getResolver().forEntry(entry);
            double multiplier = plugin.getCategoryManager().getMultiplier(player.getUniqueId(), categoryId);
            int amount = InventoryUtils.remove(player, entry, count);
            if (amount == 0) continue;

            sell(player, entry, amount, categoryId, multiplier);
        }
    }

    private boolean isSellable(@Nullable Entry entry) {
        return entry != null && entry.material != null && entry.priceX1 > 0;
    }

    private void sell(@NotNull Player player, @NotNull Entry entry, int amount, String categoryId, double multiplier) {

        double basePrice = entry.priceX1 * amount;
        double totalPrice = basePrice * multiplier;

        Economy economy = plugin.getEconomyManager().getEconomy();
        if (economy != null) {
            economy.depositPlayer(player, totalPrice);
        }

        long pointsEarned = (long) entry.pointsX1 * amount;
        plugin.getCategoryManager().addPoints(player, categoryId, pointsEarned);

        int tokensEarned = entry.tokensX1 * amount;
        if (tokensEarned > 0) plugin.getDataBase().addTokens(player.getUniqueId(), tokensEarned);


        Bukkit.getPluginManager().callEvent(
                new PlayerSellEvent(player, entry.material, amount, totalPrice, pointsEarned));

        List<String> lines = plugin.getMessagesConfig().getMessageAutoBuyer().stream()
                .map(line -> Placeholders.apply(line, player, entry, amount, totalPrice))
                .collect(Collectors.toList());
        ActionType.dispatchAll(plugin, player, lines);

        playSellSound(player);
    }

    private void playSellSound(@NotNull Player player) {
        if (!plugin.getConfigManager().isSoundAutobuyerEnabled()) return;

        try {
            Sound sound = Sound.valueOf(plugin.getConfigManager().getSoundAutobuyer());
            float volume = plugin.getConfigManager().getSoundAutobuyerVolume();
            float pitch = plugin.getConfigManager().getSoundAutobuyerPitch();
            player.playSound(player.getLocation(), sound, volume, pitch);
        } catch (IllegalArgumentException ignored) {
        }
    }
}
