package com.agent1k.core.buyer.category.config;

import com.agent1k.core.EryBuyer;
import java.io.File;
import java.io.IOException;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.NavigableMap;
import java.util.TreeMap;

import com.agent1k.core.buyer.category.definition.CategoryDefinition;
import com.agent1k.core.buyer.category.progress.level.CategoryLevel;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

public final class CategoryConfig {
    private final EryBuyer plugin;
    private final File file;
    private FileConfiguration config;
    private Map<String, CategoryDefinition> categories = Collections.emptyMap();

    public CategoryConfig(EryBuyer plugin) {
        this.plugin = plugin;
        file = new File(plugin.getDataFolder(), "categories.yml");
    }

    public boolean load() {
        if (!file.exists()) plugin.saveResource(file.getName(), false);
        YamlConfiguration loaded = new YamlConfiguration();
        try {
            loaded.load(file);
        } catch (IOException | InvalidConfigurationException ignored) {
            return false;
        }
        if (!loaded.isConfigurationSection("categories")) return false;
        Map<String, CategoryDefinition> definitions = new LinkedHashMap<>();
        for (String id : loaded.getConfigurationSection("categories").getKeys(false)) {
            String key = "categories." + id;
            String levelsPath = key + ".levels";
            if (!loaded.isConfigurationSection(levelsPath)) return false;
            NavigableMap<Integer, CategoryLevel> levels = new TreeMap<>();
            for (String number : loaded.getConfigurationSection(levelsPath).getKeys(false)) {
                int level;
                try {
                    level = Integer.parseInt(number);
                } catch (NumberFormatException ignored) {
                    return false;
                }
                String levelPath = levelsPath + "." + number;
                levels.put(level, new CategoryLevel(level, loaded.getLong(levelPath + ".points"),
                        loaded.getDouble(levelPath + ".multiplier")));
            }
            if (!validLevels(levels)) return false;
            definitions.put(id, new CategoryDefinition(id, loaded.getString(key + ".name"),
                    loaded.getStringList(key + ".menus"), loaded.getStringList(key + ".materials"), levels));
        }
        if (definitions.isEmpty()) return false;
        config = loaded;
        categories = Collections.unmodifiableMap(definitions);
        return true;
    }

    private boolean validLevels(NavigableMap<Integer, CategoryLevel> levels) {
        if (levels.isEmpty() || levels.firstKey() != 0 || levels.firstEntry().getValue().getPoints() != 0) return false;
        int expected = 0;
        long previous = -1;
        for (CategoryLevel level : levels.values()) {
            if (level.getLevel() != expected++ || level.getPoints() <= previous
                    || !Double.isFinite(level.getMultiplier()) || level.getMultiplier() <= 0) return false;
            previous = level.getPoints();
        }
        return true;
    }

    public FileConfiguration getConfig() {
        return config;
    }

    public Map<String, CategoryDefinition> getCategories() {
        return categories;
    }
}
