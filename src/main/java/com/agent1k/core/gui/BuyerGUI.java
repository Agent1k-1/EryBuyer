package com.agent1k.core.gui;

import com.agent1k.core.EryBuyer;
import com.agent1k.core.config.Configs;
import com.agent1k.core.gui.button.ButtonConfig;
import com.agent1k.core.gui.button.ButtonLoader;
import com.agent1k.core.gui.entry.Entry;
import com.agent1k.core.gui.holder.MenuHolder;
import com.agent1k.core.gui.loader.MenuLoader;
import com.agent1k.core.gui.service.ItemStackService;
import com.agent1k.core.gui.service.MenuLoaderService;
import com.agent1k.core.utils.HexUtils;
import com.agent1k.core.utils.head.SkullUtils;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class BuyerGUI {

    private final EryBuyer plugin;
    private final MenuLoader menuLoader;
    private final MenuLoaderService menuLoaderService;
    private final ItemStackService itemStackFactory;

    private final Map<Integer, Entry> combinedSlotMap = new ConcurrentHashMap<>();
    private final Map<String, Map<Integer, Entry>> entriesByMenu = new ConcurrentHashMap<>();
    private final Map<String, Map<Integer, Entry>> templateByMenu = new ConcurrentHashMap<>();
    private final Map<String, Map<Integer, Map<ClickType, List<String>>>> actionsByMenu =
            new ConcurrentHashMap<>();

    public BuyerGUI(@NotNull EryBuyer plugin,
                    @NotNull Configs configManager,
                    @NotNull MenuLoader menuLoader) {
        this.plugin = plugin;
        this.menuLoader = menuLoader;
        this.itemStackFactory = new ItemStackService(plugin);
        this.menuLoaderService = new MenuLoaderService(
                plugin, combinedSlotMap, entriesByMenu, actionsByMenu
        );
        menuLoaderService.loadAllMenus();
    }

    @NotNull
    public Inventory createInventory(@NotNull Player player) {
        return createInventory(player, "menu");
    }

    @NotNull
    public Inventory createInventory(@NotNull Player player, @NotNull String menuName) {
        if (!plugin.getAutoBuyerSettings().isLoaded(player.getUniqueId())) {
            plugin.getAutoBuyerSettings().runForPlayer(
                    player, () -> refreshOpenInventory(player)
            );
        }

        boolean best = isBestMenu(menuName);

        if (best && !plugin.getBestManager().isEnabledInConfig()) {
            menuName = "menu";
            best = false;
        }

        FileConfiguration cfg = menuLoader.getMenuConfig(menuName);
        int size = cfg.getInt("size");
        String title = HexUtils.colorize(cfg.getString("name", menuName));

        MenuHolder holder = new MenuHolder(menuName);
        Inventory inventory = Bukkit.createInventory(holder, size, title);
        holder.bind(inventory);

        itemStackFactory.addPanels(inventory, cfg, size);

        Map<Integer, Entry> entries = getTemplate(cfg, menuName, size, best);
        entriesByMenu.put(menuName, entries);

        renderEntries(inventory, player, entries.values(), menuName);

        if (best) {
            plugin.getBestManager().populate(inventory, player);
        }

        return inventory;
    }

    public void refreshOpenInventory(@NotNull Player player) {
        Inventory inventory = player.getOpenInventory().getTopInventory();
        String menuName = getMenuId(inventory);
        if (menuName == null) return;

        Map<Integer, Entry> entries = entriesByMenu.get(menuName);
        if (entries == null) return;

        renderEntries(inventory, player, entries.values(), menuName);

        if (isBestMenu(menuName)) {
            plugin.getBestManager().populate(inventory, player);
        }
    }

    private void renderEntries(Inventory inventory, Player player,
                               Collection<Entry> entries, String menuName) {
        int size = inventory.getSize();

        for (Entry entry : entries) {
            if (entry.slot < size) {
                org.bukkit.inventory.ItemStack item = itemStackFactory.createItemStack(entry, player, plugin.getCategoryManager().getResolver().forMenu(menuName));
                if (!item.equals(inventory.getItem(entry.slot))) inventory.setItem(entry.slot, item);
            }
        }
    }

    private boolean isBestMenu(String menuName) {
        return plugin.getBestManager() != null
                && plugin.getBestManager().isBestMenu(menuName);
    }

    @NotNull
    private Map<Integer, Entry> getTemplate(FileConfiguration cfg, String menuName,
                                            int size, boolean best) {
        Map<Integer, Entry> cached = templateByMenu.get(menuName);
        if (cached != null) return cached;

        Map<Integer, Entry> entries = MenuLoaderService.loadItemSettings(cfg, null);

        Set<Integer> bestSlots = best
                ? new HashSet<>(plugin.getBestManager().getBestConfig().getSlots())
                : Collections.emptySet();

        entries.keySet().removeAll(bestSlots);

        for (ButtonConfig button : ButtonLoader.load(cfg).values()) {
            int slot = button.getSlot();
            if (slot >= size || bestSlots.contains(slot)) continue;

            entries.put(slot, toEntry(cfg, button));
        }

        templateByMenu.put(menuName, entries);
        return entries;
    }

    private Entry toEntry(FileConfiguration cfg, ButtonConfig button) {
        return new Entry(
                button.getId(),
                button.getMaterial(),
                button.getMaterialStr(),
                button.getName(),
                button.getLore(),
                button.getPriceX1(),
                button.getPriceX64(),
                button.getPointsX1(),
                button.getTokensX1(),
                button.getSlot(),
                cfg.getString("menu-settings." + button.getId() + ".message-name"),
                button.getCustomModelData()
        );
    }

    @Nullable
    public Entry getEntry(@NotNull String menuId, int slot) {
        Map<Integer, Entry> entries = entriesByMenu.get(menuId);
        return entries == null ? null : entries.get(slot);
    }

    @Nullable
    public List<String> getActions(@NotNull String menuId, int slot, ClickType click) {
        Map<Integer, Map<ClickType, List<String>>> menuActions = actionsByMenu.get(menuId);
        if (menuActions == null) return null;

        Map<ClickType, List<String>> slotActions = menuActions.get(slot);
        return slotActions == null ? null : slotActions.get(click);
    }

    @Nullable
    public String getMenuId(@NotNull Inventory inventory) {
        if (inventory.getHolder() instanceof MenuHolder) {
            return ((MenuHolder) inventory.getHolder()).getMenuId();
        }
        return null;
    }

    @NotNull
    public Map<Integer, Entry> getSlotMap() {
        return combinedSlotMap;
    }

    @NotNull
    public Collection<Entry> getBuyableEntries() {
        return combinedSlotMap.values();
    }

    @NotNull
    public Collection<Entry> getAllEntries() {
        List<Entry> entries = new ArrayList<>();

        for (Map<Integer, Entry> menuEntries : entriesByMenu.values()) {
            entries.addAll(menuEntries.values());
        }

        return entries;
    }

    public void reloadMenus() {
        menuLoader.reload();
        combinedSlotMap.clear();
        entriesByMenu.clear();
        actionsByMenu.clear();
        templateByMenu.clear();
        itemStackFactory.clearCache();
        menuLoaderService.loadAllMenus();
        SkullUtils.clearCache();
    }
}
