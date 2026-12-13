package com.agent1k.core.gui.service;

import com.agent1k.core.utils.head.MaterialHeadParser;
import com.agent1k.core.utils.head.ParsedMaterial;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import com.agent1k.core.EryBuyer;
import com.agent1k.core.gui.entry.Entry;

import java.io.File;
import com.agent1k.core.gui.click.ClickActions;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MenuLoaderService {
    private final EryBuyer plugin;
    private final Map<Integer, Entry> combinedSlotMap;
    private final Map<String, Map<Integer, Entry>> entriesByMenu;
    private final Map<String, Map<Integer, Map<ClickType, List<String>>>> actionsByMenu;

    public MenuLoaderService(@NotNull EryBuyer plugin,
                             @NotNull Map<Integer, Entry> combinedSlotMap,
                             @NotNull Map<String, Map<Integer, Entry>> entriesByMenu,
                             @NotNull Map<String, Map<Integer, Map<ClickType, List<String>>>> actionsByMenu) {
        this.plugin = plugin;
        this.combinedSlotMap = combinedSlotMap;
        this.entriesByMenu = entriesByMenu;
        this.actionsByMenu = actionsByMenu;
    }

    public void loadAllMenus() {
        List<String> register = plugin.getConfigManager().getRegisterMenu();
        if (register == null) return;
        for (String path : register) {
            if (path == null || path.trim().isEmpty()) continue;
            File f = new File(plugin.getDataFolder(), path);
            if (!f.exists()) continue;
            loadMenu(f);
        }
    }

    private void loadMenu(@NotNull File f) {
        FileConfiguration cfg = YamlConfiguration.loadConfiguration(f);
        String menuName = f.getName().replace(".yml", "");

        Map<Integer, Entry> entries = new HashMap<>();
        Map<Integer, Map<ClickType, List<String>>> actions = new HashMap<>();

        for (Map.Entry<Integer, Entry> e : loadItemSettings(cfg, combinedSlotMap).entrySet()) {
            entries.put(e.getKey(), e.getValue());
        }

        for (Entry entry : entries.values()) {
            actions.put(entry.slot, ClickActions.load(cfg, "item-settings." + entry.id));
        }
        loadMenuSettings(cfg, entries, actions);


        entriesByMenu.put(menuName, entries);
        actionsByMenu.put(menuName, actions);
    }

    @NotNull
    public static Map<Integer, Entry> loadItemSettings(@NotNull FileConfiguration cfg, @Nullable Map<Integer, Entry> combinedSlotMap) {
        Map<Integer, Entry> entries = new HashMap<>();
        if (!cfg.isConfigurationSection("item-settings")) return entries;

        for (String key : cfg.getConfigurationSection("item-settings").getKeys(false)) {
            String path = "item-settings." + key;
            ParsedMaterial pm = MaterialHeadParser.parse(cfg.getString(path + ".material"));
            int slot = cfg.getInt(path + ".slot");
            if (pm == null || slot < 0) continue;

            int pointsX1 = cfg.getInt(path + ".points-from-the-buyer-x1");
            int tokensX1 = cfg.getInt(path + ".tokens-from-the-buyer-x1");
            Entry entry = new Entry(key, pm.getMaterial(), pm.getHeadTextureBase64(),
                    cfg.getString(path + ".name"), cfg.getStringList(path + ".lore"),
                    cfg.getDouble(path + ".prince-x1"), cfg.getDouble(path + ".prince-x64"),
                    pointsX1, tokensX1, slot, cfg.getString(path + ".message-name"), readCustomModelData(cfg, path));

            entries.put(slot, entry);
            if (combinedSlotMap != null) {
                combinedSlotMap.put(combinedSlotMap.size(), entry);
            }
        }

        return entries;
    }

    private void loadMenuSettings(@NotNull FileConfiguration cfg, @NotNull Map<Integer, Entry> entries, @NotNull Map<Integer, Map<ClickType, List<String>>> actions) {
        if (!cfg.isConfigurationSection("menu-settings")) return;
        for (String key : cfg.getConfigurationSection("menu-settings").getKeys(false)) {
            loadMenuItem(cfg, entries, actions, "menu-settings." + key, key);
        }
    }

    private void loadMenuItem(@NotNull FileConfiguration cfg, @NotNull Map<Integer, Entry> entries, @NotNull Map<Integer, Map<ClickType, List<String>>> actions, @NotNull String path, @NotNull String id) {
        if (cfg.isList(path + ".slot")) {
            for (int slot : cfg.getIntegerList(path + ".slot")) {
                if (slot >= 0) actions.put(slot, ClickActions.load(cfg, path));
            }
            return;
        }
        int slot = cfg.getInt(path + ".slot", -1);
        if (slot < 0) return;

        ParsedMaterial pm = MaterialHeadParser.parse(cfg.getString(path + ".material"));
        if (pm != null) {
            double priceX1 = cfg.getDouble(path + ".prince-x1");
            double priceX64 = cfg.getDouble(path + ".prince-x64");
            int pointsX1 = cfg.getInt(path + ".points-from-the-buyer-x1");
            int tokensX1 = cfg.getInt(path + ".tokens-from-the-buyer-x1");

            Entry entry = new Entry(id, pm.getMaterial(), pm.getHeadTextureBase64(),
                    cfg.getString(path + ".name"), cfg.getStringList(path + ".lore"),
                    priceX1, priceX64, pointsX1, tokensX1, slot, cfg.getString(path + ".message-name"), readCustomModelData(cfg, path));
            entries.put(slot, entry);

            if (priceX1 > 0 && combinedSlotMap != null) {
                combinedSlotMap.put(combinedSlotMap.size(), entry);
            }
        }

        actions.put(slot, ClickActions.load(cfg, path));
    }
    private static Integer readCustomModelData(FileConfiguration cfg, String path) {
        return cfg.isInt(path + ".custom-model-data")
                ? cfg.getInt(path + ".custom-model-data") : null;
    }
}
