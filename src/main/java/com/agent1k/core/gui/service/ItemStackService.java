package com.agent1k.core.gui.service;

import com.agent1k.core.EryBuyer;
import com.agent1k.core.gui.entry.Entry;
import com.agent1k.core.gui.panel.PanelConfig;
import com.agent1k.core.gui.panel.PanelLoader;
import com.agent1k.core.papi.Placeholders;
import com.agent1k.core.utils.HexUtils;
import com.agent1k.core.utils.head.SkullUtils;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class ItemStackService {

    private final EryBuyer plugin;
    private final Map<Entry, ItemStack> templates = new ConcurrentHashMap<>();
    private final Map<FileConfiguration, Map<Integer, ItemStack>> panels = new ConcurrentHashMap<>();

    public ItemStackService(@NotNull EryBuyer plugin) {
        this.plugin = plugin;
    }

    @NotNull
    public ItemStack createItemStack(@NotNull Entry entry, @NotNull Player player) {
        return createItemStack(entry, player, null);
    }

    public ItemStack createItemStack(@NotNull Entry entry, @NotNull Player player, String categoryId) {
        ItemStack item = templates.computeIfAbsent(entry, this::createTemplate).clone();
        List<String> lore = entry.lore == null ? Collections.emptyList() : entry.lore;
        boolean dynamicName = isDynamic(entry.name);
        boolean dynamicLore = lore.stream().anyMatch(ItemStackService::isDynamic);
        if (!dynamicName && !dynamicLore) return item;

        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            entry = plugin.getPriceManager().preview(player, entry);
            if (dynamicName) meta.setDisplayName(Placeholders.applyCategory(entry.name, player, entry, 1, categoryId));
            if (dynamicLore) {
                List<String> rendered = new ArrayList<>(meta.getLore());
                for (int i = 0; i < lore.size(); i++) {
                    if (isDynamic(lore.get(i))) rendered.set(i, Placeholders.applyCategory(lore.get(i), player, entry, 1, categoryId));
                }
                meta.setLore(rendered);
            }

            item.setItemMeta(meta);
        }

        return item;
    }

    private static boolean isDynamic(String text) {
        return text != null && text.indexOf('%') >= 0;
    }

    private ItemStack createTemplate(Entry entry) {
        ItemStack item = createBaseItem(entry.material, entry.materialData);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            if (entry.customModelData != null) meta.setCustomModelData(entry.customModelData);
            meta.setDisplayName(entry.name == null ? "" : HexUtils.colorize(entry.name));
            List<String> lore = new ArrayList<>();
            if (entry.lore != null) {
                for (String line : entry.lore) lore.add(line == null ? "" : HexUtils.colorize(line));
            }
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    public void clearCache() {
        templates.clear();
        panels.clear();
    }

    @NotNull
    private ItemStack createBaseItem(@NotNull Material material, @Nullable String headTextureBase64) {
        if (material == Material.PLAYER_HEAD && headTextureBase64 != null && !headTextureBase64.isEmpty()) {
            return SkullUtils.getSkullByBase64(plugin, headTextureBase64);
        }
        return new ItemStack(material);
    }

    public void addPanels(@NotNull Inventory inv, @NotNull FileConfiguration cfg, int size) {
        panels.computeIfAbsent(cfg, this::createPanels).forEach((slot, item) -> {
            if (slot >= 0 && slot < size) inv.setItem(slot, item.clone());
        });
    }

    private Map<Integer, ItemStack> createPanels(FileConfiguration cfg) {
        Map<Integer, ItemStack> result = new java.util.HashMap<>();
        for (PanelConfig panel : PanelLoader.load(cfg)) {
            ItemStack item = createPanelItem(panel);
            for (int slot : panel.getSlots()) {
                result.put(slot, item);
            }
        }
        return result;
    }

    @NotNull
    private ItemStack createPanelItem(@NotNull PanelConfig panel) {
        ItemStack item = createBaseItem(panel.getMaterial(), panel.getMaterialData());

        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            if (panel.getName() != null) meta.setDisplayName(panel.getName());
            meta.setLore(panel.getLore());
            item.setItemMeta(meta);
        }

        return item;
    }
}
