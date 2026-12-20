package com.agent1k.core.gui.service;

import com.agent1k.core.EryBuyer;
import com.agent1k.core.gui.click.ClickActions;
import com.agent1k.core.gui.entry.Entry;
import com.agent1k.core.utils.head.MaterialHeadParser;
import com.agent1k.core.utils.head.ParsedMaterial;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.inventory.ClickType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MenuLoaderService {

    private final EryBuyer plugin;
    private final Map<Integer, Entry> combinedSlotMap;
    private final Map<String, Map<Integer, Entry>> entriesByMenu;
    private final Map<String, Map<Integer, Map<ClickType, List<String>>>> actionsByMenu;

    public MenuLoaderService(
            @NotNull EryBuyer plugin,
            @NotNull Map<Integer, Entry> combinedSlotMap,
            @NotNull Map<String, Map<Integer, Entry>> entriesByMenu,
            @NotNull Map<String, Map<Integer, Map<ClickType, List<String>>>> actionsByMenu) {
        this.plugin = plugin;
        this.combinedSlotMap = combinedSlotMap;
        this.entriesByMenu = entriesByMenu;
        this.actionsByMenu = actionsByMenu;
    }

    public void loadAllMenus() {
        List<String> paths = plugin.getConfigManager().getRegisterMenu();
        if (paths == null) return;

        for (String path : paths) {
            if (path == null || path.trim().isEmpty()) continue;

            File file = new File(plugin.getDataFolder(), path);
            if (file.exists()) loadMenu(file);
        }
    }

    private void loadMenu(File file) {
        FileConfiguration cfg = YamlConfiguration.loadConfiguration(file);
        String name = file.getName().replace(".yml", "");

        Map<Integer, Entry> entries = loadItemSettings(cfg, combinedSlotMap);
        Map<Integer, Map<ClickType, List<String>>> actions = new HashMap<>();

        for (Entry entry : entries.values()) {
            actions.put(
                    entry.slot,
                    ClickActions.load(cfg, "item-settings." + entry.id)
            );
        }

        loadMenuSettings(cfg, entries, actions);

        entriesByMenu.put(name, entries);
        actionsByMenu.put(name, actions);
    }

    @NotNull
    public static Map<Integer, Entry> loadItemSettings(
            @NotNull FileConfiguration cfg,
            @Nullable Map<Integer, Entry> combinedSlotMap) {
        Map<Integer, Entry> entries = new HashMap<>();
        ConfigurationSection section = cfg.getConfigurationSection("item-settings");
        if (section == null) return entries;

        for (String id : section.getKeys(false)) {
            String path = "item-settings." + id;
            Entry entry = readEntry(cfg, path, id, cfg.getInt(path + ".slot"));
            if (entry == null) continue;

            entries.put(entry.slot, entry);
            addCombined(combinedSlotMap, entry);
        }

        return entries;
    }

    private void loadMenuSettings(
            FileConfiguration cfg,
            Map<Integer, Entry> entries,
            Map<Integer, Map<ClickType, List<String>>> actions) {
        ConfigurationSection section = cfg.getConfigurationSection("menu-settings");
        if (section == null) return;

        for (String id : section.getKeys(false)) {
            String path = "menu-settings." + id;

            if (cfg.isList(path + ".slot")) {
                for (int slot : cfg.getIntegerList(path + ".slot")) {
                    if (slot >= 0) {
                        actions.put(slot, ClickActions.load(cfg, path));
                    }
                }
                continue;
            }

            int slot = cfg.getInt(path + ".slot");
            if (slot < 0) continue;

            Entry entry = readEntry(cfg, path, id, slot);

            if (entry != null) {
                entries.put(slot, entry);

                if (entry.priceX1 > 0) {
                    addCombined(combinedSlotMap, entry);
                }
            }

            actions.put(slot, ClickActions.load(cfg, path));
        }
    }

    @Nullable
    private static Entry readEntry(
            FileConfiguration cfg, String path, String id, int slot) {
        if (slot < 0) return null;

        ParsedMaterial material = MaterialHeadParser.parse(
                cfg.getString(path + ".material")
        );
        if (material == null) return null;

        Integer customModelData = cfg.isInt(path + ".custom-model-data")
                ? cfg.getInt(path + ".custom-model-data")
                : null;

        return new Entry(
                id,
                material.getMaterial(),
                material.getHeadTextureBase64(),
                cfg.getString(path + ".name"),
                cfg.getStringList(path + ".lore"),
                cfg.getDouble(path + ".prince-x1"),
                cfg.getDouble(path + ".prince-x64"),
                cfg.getInt(path + ".points-from-the-buyer-x1"),
                cfg.getInt(path + ".tokens-from-the-buyer-x1"),
                slot,
                cfg.getString(path + ".message-name"),
                customModelData
        );
    }

    private static void addCombined(
            @Nullable Map<Integer, Entry> entries, Entry entry) {
        if (entries != null) {
            entries.put(entries.size(), entry);
        }
    }
}