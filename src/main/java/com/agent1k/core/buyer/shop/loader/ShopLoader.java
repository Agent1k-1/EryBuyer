package com.agent1k.core.buyer.shop.loader;

import com.agent1k.core.gui.click.ClickActions;
import com.agent1k.core.gui.panel.PanelConfig;
import com.agent1k.core.gui.panel.PanelLoader;
import com.agent1k.core.buyer.shop.file.ShopFile;
import com.agent1k.core.buyer.shop.item.ShopItem;
import com.agent1k.core.buyer.shop.type.ShopItemType;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ShopLoader {

    @Nullable
    public ShopFile load(@NotNull File file) {
        if (!file.exists()) return null;

        FileConfiguration cfg = YamlConfiguration.loadConfiguration(file);
        String name = cfg.getString("name");
        int size = cfg.getInt("size");
        if (name == null) return null;

        Map<String, ShopItem> items = new LinkedHashMap<>();
        ConfigurationSection itemsSection = cfg.getConfigurationSection("menu-settings");
        if (itemsSection != null) {
            for (String key : itemsSection.getKeys(false)) {
                ShopItem item = loadItem(key, itemsSection, key);
                if (item != null) {
                    items.put(key, item);
                }
            }
        }

        List<PanelConfig> panels = PanelLoader.load(cfg);

        return new ShopFile(name, size, items, panels);
    }

    @Nullable
    private ShopItem loadItem(@NotNull String id, @NotNull ConfigurationSection parent, @NotNull String path) {
        ConfigurationSection section = parent.getConfigurationSection(path);
        if (section == null) return null;

        Material material = Material.matchMaterial(section.getString("material"));
        if (material == null) return null;

        String name = section.getString("name", id);
        List<String> lore = section.getStringList("lore");
        int price = section.getInt("price");
        int slot = section.getInt("slot");
        double value = section.getDouble("value");
        long duration = section.getLong("duration-minutes");

        ShopItemType type = null;
        String typeRaw = section.getString("type");
        if (typeRaw != null) {
            try {
                type = ShopItemType.valueOf(typeRaw);
            } catch (IllegalArgumentException ignored) {
            }
        }

        return new ShopItem(id, slot, material, name, lore, price, type, value, duration, ClickActions.load(parent, path));
    }
}
