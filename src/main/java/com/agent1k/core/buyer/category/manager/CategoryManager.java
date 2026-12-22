package com.agent1k.core.buyer.category.manager;

import com.agent1k.api.event.PlayerLevelUpEvent;
import com.agent1k.core.EryBuyer;
import com.agent1k.core.action.ActionType;
import com.agent1k.core.buyer.category.resolver.CategoryResolver;
import com.agent1k.core.buyer.category.config.CategoryConfig;
import com.agent1k.core.buyer.category.definition.CategoryDefinition;
import com.agent1k.core.buyer.category.progress.CategoryProgressStore;
import com.agent1k.core.folia.task.SchedulerTask;
import com.agent1k.core.papi.Placeholders;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public class CategoryManager {
    private final EryBuyer plugin;
    private final CategoryResolver resolver;
    private final CategoryProgressStore progress;
    private volatile CategoryConfig config;
    private SchedulerTask saveTask;

    public CategoryManager(EryBuyer plugin) {
        this.plugin = plugin;
        resolver = new CategoryResolver(plugin);
        progress = new CategoryProgressStore(plugin);
        config = new CategoryConfig(plugin);
    }

    public boolean enable() {
        if (!reload()) return false;
        saveTask = plugin.getScheduler().runGlobalTimer(progress::flush, 100L, 100L);
        return true;
    }

    public synchronized boolean reload() {
        CategoryConfig loaded = new CategoryConfig(plugin);
        if (!loaded.load() || !resolver.reload(loaded.getCategories())) return false;
        config = loaded;
        return true;
    }

    public CategoryConfig getConfig() { return config; }
    public CategoryResolver getResolver() { return resolver; }
    public CategoryDefinition getCategory(String id) { return id == null ? null : config.getCategories().get(id); }
    public boolean preparePlayer(UUID uuid) { return progress.prepare(uuid); }
    public long getTotalPoints(UUID uuid) { return progress.getTotalPoints(uuid); }
    public void flush() { progress.flush(); }
    public void evict(UUID uuid) { progress.evict(uuid); }

    public long getPoints(UUID uuid, String id) {
        return getCategory(id) == null ? 0 : progress.getPoints(uuid, id);
    }

    public int getLevel(UUID uuid, String id) {
        CategoryDefinition category = getCategory(id);
        return category == null ? 0 : category.getLevel(getPoints(uuid, id)).getLevel();
    }

    public double getMultiplier(UUID uuid, String id) {
        CategoryDefinition category = getCategory(id);
        return category == null ? 1 : category.getLevel(getPoints(uuid, id)).getMultiplier();
    }

    public int getHighestLevel(UUID uuid) {
        int highest = 0;
        for (String id : config.getCategories().keySet()) highest = Math.max(highest, getLevel(uuid, id));
        return highest;
    }

    public double getHighestMultiplier(UUID uuid) {
        return config.getCategories().keySet().stream().mapToDouble(id -> getMultiplier(uuid, id)).max().orElse(1);
    }

    public void addPoints(Player player, String id, long amount) {
        CategoryDefinition category = getCategory(id);
        if (category == null || amount <= 0) return;
        long before = progress.addPoints(player.getUniqueId(), id, amount);
        if (before < 0) return;
        int oldLevel = category.getLevel(before).getLevel();
        int newLevel = category.getLevel(before + Math.min(amount, Long.MAX_VALUE - before)).getLevel();
        if (newLevel == oldLevel) return;
        List<String> actions = new ArrayList<>();
        for (String line : plugin.getMessagesConfig().getMessageCategoryLevelUp()) {
            actions.add(Placeholders.applyCategory(line, player, id));
        }
        ActionType.dispatchAll(plugin, player, actions);
        Bukkit.getPluginManager().callEvent(new PlayerLevelUpEvent(player, oldLevel, newLevel));
        plugin.getScheduler().runForPlayer(player, () -> {
            if (player.isOnline()) plugin.getBuyerGUI().refreshOpenInventory(player);
        });
    }

    public void addPoints(Player player, long amount) {
        addPoints(player, resolver.forPlayer(player), amount);
    }

    public void close() {
        if (saveTask != null) saveTask.cancel();
        progress.close();
    }
}
