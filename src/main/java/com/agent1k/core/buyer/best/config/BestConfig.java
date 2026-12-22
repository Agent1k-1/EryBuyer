package com.agent1k.core.buyer.best.config;

import com.agent1k.core.EryBuyer;
import com.agent1k.core.buyer.best.BestPoolEntry;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class BestConfig {

    private final File file;

    private String menuTitle = "";
    private int menuSize = 54;
    private List<Integer> slots = new ArrayList<>();
    private double minFactor = 1.0;
    private double maxFactor = 1.0;
    private String templateName = "";
    private List<String> templateLore = new ArrayList<>();
    private final Map<String, BestPoolEntry> pool = new LinkedHashMap<>();

    public BestConfig(@NotNull EryBuyer plugin) {
        file = new File(plugin.getDataFolder(), "menu/bestmenu.yml");
    }

    public void load() {
        pool.clear();
        menuTitle = "";
        menuSize = 54;
        templateName = "";
        minFactor = 1.0;
        maxFactor = 1.0;
        slots = new ArrayList<>();
        templateLore = new ArrayList<>();

        if (!file.exists()) return;

        FileConfiguration cfg = YamlConfiguration.loadConfiguration(file);
        menuTitle = cfg.getString("name");
        menuSize = cfg.getInt("size");

        loadTemplate(cfg);
        loadPool(cfg);
    }

    private void loadTemplate(@NotNull FileConfiguration cfg) {
        ConfigurationSection section = cfg.getConfigurationSection("menu-settings");
        if (section == null) return;

        for (String key : section.getKeys(false)) {
            ConfigurationSection template = section.getConfigurationSection(key);
            if (template == null || !template.isList("slot")) continue;

            templateName = template.getString("name");
            templateLore = template.getStringList("lore");
            minFactor = template.getDouble("min-custom-item-factor");
            maxFactor = template.getDouble("max-custom-item-factor");

            for (Object slot : template.getList("slot")) {
                if (slot instanceof Number) slots.add(((Number) slot).intValue());
            }
            return;
        }
    }

    private void loadPool(@NotNull FileConfiguration cfg) {
        ConfigurationSection section = cfg.getConfigurationSection("item-settings.custom-items.available-materials");
        if (section == null) return;

        for (String key : section.getKeys(false)) {
            String materialName = section.getString(key + ".material", key);
            double defaultPrice = section.getDouble(key + ".default-price");
            int limit = section.getInt(key + ".limit");
            int pointsX1 = section.getInt(key + ".points-from-the-buyer-x1");
            int tokensX1 = section.getInt(key + ".tokens-from-the-buyer-x1");

            Material material = Material.matchMaterial(materialName);
            if (material == null) continue;

            pool.put(materialName, new BestPoolEntry(materialName, material, defaultPrice, limit, pointsX1, tokensX1));
        }
    }

    @Nullable
    public String getMenuTitle() {
        return menuTitle;
    }

    public int getMenuSize() {
        return menuSize;
    }

    @NotNull
    public List<Integer> getSlots() {
        return slots;
    }

    public double getMinFactor() {
        return minFactor;
    }

    public double getMaxFactor() {
        return maxFactor;
    }

    @Nullable
    public String getTemplateName() {
        return templateName;
    }

    @NotNull
    public List<String> getTemplateLore() {
        return templateLore;
    }

    @NotNull
    public Map<String, BestPoolEntry> getPool() {
        return pool;
    }
}
