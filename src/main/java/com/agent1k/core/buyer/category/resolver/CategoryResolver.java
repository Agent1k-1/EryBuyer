package com.agent1k.core.buyer.category.resolver;

import com.agent1k.core.EryBuyer;
import com.agent1k.core.buyer.category.definition.CategoryDefinition;
import com.agent1k.core.gui.entry.Entry;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

public final class CategoryResolver {
    private final EryBuyer plugin;
    private volatile Map<String, String> menus = Collections.emptyMap();
    private volatile Map<Material, String> materials = Collections.emptyMap();

    public CategoryResolver(EryBuyer plugin) {
        this.plugin = plugin;
    }

    public boolean reload(Map<String, CategoryDefinition> categories) {
        Map<String, String> menuMap = new HashMap<>();
        Map<Material, String> materialMap = new EnumMap<>(Material.class);
        Map<Material, String> overrides = new EnumMap<>(Material.class);
        for (CategoryDefinition category : categories.values()) {
            for (String value : category.getMaterials()) {
                Material material = Material.matchMaterial(value);
                if (material == null) return false;
                String previous = overrides.putIfAbsent(material, category.getId());
                if (previous != null && !previous.equals(category.getId())) return false;
            }
        }
        for (CategoryDefinition category : categories.values()) {
            for (String menu : category.getMenus()) {
                String previous = menuMap.putIfAbsent(menu, category.getId());
                if (previous != null) return false;
                FileConfiguration config = plugin.getMenuRegistry().getMenuConfig(menu);
                if (config == null) return false;
                for (String key : new String[]{"menu-settings", "item-settings"}) {
                    ConfigurationSection section = config.getConfigurationSection(key);
                    if (section == null) continue;
                    for (String item : section.getKeys(false)) {
                        if (section.getDouble(item + ".prince-x1") <= 0) continue;
                        String value = section.getString(item + ".material");
                        Material material = value == null ? null : Material.matchMaterial(value);
                        if (material == null) continue;
                        String target = overrides.getOrDefault(material, category.getId());
                        String existing = materialMap.putIfAbsent(material, target);
                        if (existing != null && !existing.equals(target)) return false;
                    }
                }
            }
        }
        materialMap.putAll(overrides);
        menus = Map.copyOf(menuMap);
        materials = Map.copyOf(materialMap);
        return true;
    }

    public String forMenu(String menu) { return menu == null ? null : menus.get(menu); }
    public String forMaterial(Material material) { return material == null ? null : materials.get(material); }
    public String forEntry(Entry entry) { return entry == null ? null : forMaterial(entry.material); }

    public String forPlayer(Player player) {
        if (plugin.getBuyerGUI() == null) return null;
        return forMenu(plugin.getBuyerGUI().getMenuId(player.getOpenInventory().getTopInventory()));
    }
}
