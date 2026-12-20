package com.agent1k.core.papi;

import com.agent1k.core.EryBuyer;
import com.agent1k.core.buyer.best.item.BestItem;
import com.agent1k.core.gui.entry.Entry;
import com.agent1k.core.utils.HexUtils;
import java.util.List;
import java.util.stream.Collectors;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;

public final class Placeholders {
    public record Context(String categoryId, BestItem item, Integer soldNow, Integer tokenAmount) { }

    private Placeholders() { }

    public static boolean isAvailable() {
        return Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI");
    }

    public static String apply(String input, Player player, Entry entry, int amount, double price) {
        return apply(input, player, entry, amount, price, entry == null ? null : entry.material, null);
    }

    public static String apply(String input, Player player, Entry entry, int amount) {
        return apply(input, player, entry, amount, entry == null ? 0 : entry.priceX1);
    }

    public static String apply(String input, Player player) {
        return apply(input, player, null, 0, 0);
    }

    private static String apply(String input, Player player, Entry entry, int amount, double price,
                                Material material, Context context) {
        if (input == null) return "";
        if (player == null || input.indexOf('%') < 0) return HexUtils.colorize(input);
        String result = applyOwn(input, player, entry, amount, price, material);
        if (result.indexOf('%') >= 0 && isAvailable()) {
            if (context == null && material != null) {
                String category = EryBuyer.getInstance().getCategoryManager().getResolver().forMaterial(material);
                context = new Context(category, null, null, null);
            }
            result = PlaceholderAPIHook.apply(player, result, context);
        }
        return HexUtils.colorize(result);
    }

    public static String applyCategory(String input, Player player, Entry entry, int amount, String categoryId) {
        if (categoryId == null && entry != null) {
            categoryId = EryBuyer.getInstance().getCategoryManager().getResolver().forEntry(entry);
        }
        return apply(input, player, entry, amount, entry == null ? 0 : entry.priceX1,
                entry == null ? null : entry.material, new Context(categoryId, null, null, null));
    }

    public static String applyCategory(String input, Player player, String categoryId) {
        return apply(input, player, null, 0, 0, null, new Context(categoryId, null, null, null));
    }

    public static String applyTokenAmount(String input, Player player, int amount) {
        return apply(input, player, null, 0, 0, null, new Context(null, null, null, amount));
    }

    public static String applyBest(String input, BestItem item, int soldNow) {
        if (input == null) return "";
        String result = input;
        if (result.contains("%custom-item-factor%")) result = result.replace("%custom-item-factor%", formatDouble(item.getDefaultPrice() > 0 ? item.getCustomPrice() / item.getDefaultPrice() : 1));
        if (result.contains("%custom-item-price-x1%")) result = result.replace("%custom-item-price-x1%", formatDouble(item.getCustomPrice()));
        if (result.contains("%custom-item-price-x64%")) result = result.replace("%custom-item-price-x64%", formatDouble(item.getCustomPrice64()));
        if (result.contains("%default-price%")) result = result.replace("%default-price%", formatDouble(item.getDefaultPrice()));
        if (result.contains("%default-price-64%")) result = result.replace("%default-price-64%", formatDouble(item.getDefaultPrice64()));
        if (result.contains("%best_material%")) result = result.replace("%best_material%", item.getMaterialName());
        if (result.contains("%item_name%")) result = result.replace("%item_name%", item.getMaterialName());
        return result;
    }

    public static String applyBest(String input, Player player, BestItem item, int soldNow) {
        return apply(applyBest(input, item, soldNow), player, null, 0, 0, item.getMaterial(),
                new Context(null, item, soldNow, null));
    }

    public static String applyBest(String input, Player player, BestItem item, int soldNow, Entry entry, int amount, double price) {
        return apply(applyBest(input, item, soldNow), player, entry, amount, price, item.getMaterial(),
                new Context(null, item, soldNow, null));
    }

    public static List<String> applyList(List<String> list, Player player, Entry entry, int amount) {
        return list.stream().map(line -> apply(line, player, entry, amount)).collect(Collectors.toList());
    }

    public static List<String> applyList(List<String> list, Player player) {
        return applyList(list, player, null, 0);
    }

    private static String applyOwn(String input, Player player, Entry entry, int amount, double price, Material material) {
        EryBuyer plugin = EryBuyer.getInstance();
        double unit = entry == null ? 0 : entry.priceX1;
        double stack = entry == null ? 0 : entry.priceX64;
        String result = input;
        if (result.contains("%item_name%")) result = result.replace("%item_name%", entry == null ? "" : stripColors(entry.messageName == null ? entry.name : entry.messageName));
        if (result.contains("%prince-x1%")) result = result.replace("%prince-x1%", formatDouble(unit));
        if (result.contains("%prince-x64%")) result = result.replace("%prince-x64%", formatDouble(stack));
        if (result.contains("%price%")) result = result.replace("%price%", formatDouble(unit));
        if (result.contains("%prince%")) result = result.replace("%prince%", formatDouble(price));
        if (result.contains("%item_sell%")) result = result.replace("%item_sell%", String.valueOf(amount));
        if (result.contains("%autobuyer_status%")) result = result.replace("%autobuyer_status%",
                plugin.getAutoBuyerManager().isAutobuyerEnabled(player)
                        ? plugin.getMessagesConfig().getPlaceholderEnableAutobuyer()
                        : plugin.getMessagesConfig().getPlaceholderDisableAutobuyer());
        if (result.contains("%autobuyer_item_status%")) {
            String status = "";
            if (material != null) status = !plugin.getAutoBuyerSettings().isLoaded(player.getUniqueId()) ? "&7Загрузка..."
                    : plugin.getAutoBuyerSettings().isItemEnabled(player.getUniqueId(), material)
                    ? plugin.getMessagesConfig().getPlaceholderEnableItemAutobuyer()
                    : plugin.getMessagesConfig().getPlaceholderDisableItemAutobuyer();
            result = result.replace("%autobuyer_item_status%", status);
        }
        return result;
    }

    static String formatDouble(double value) {
        return String.format("%.2f", value);
    }

    private static String stripColors(String text) {
        return text == null ? "" : ChatColor.stripColor(HexUtils.colorize(text)).trim();
    }
}
