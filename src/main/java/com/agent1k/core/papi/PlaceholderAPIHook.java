package com.agent1k.core.papi;

import com.agent1k.core.EryBuyer;
import com.agent1k.core.papi.Placeholders.Context;
import com.agent1k.core.buyer.best.item.BestItem;
import com.agent1k.core.buyer.category.definition.CategoryDefinition;
import com.agent1k.core.buyer.category.progress.level.CategoryLevel;
import com.agent1k.core.buyer.category.manager.CategoryManager;
import com.agent1k.core.utils.HexUtils;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import me.clip.placeholderapi.PlaceholderAPI;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public final class PlaceholderAPIHook extends PlaceholderExpansion {
    private static final String EMPTY_TOP = "--- ---";
    private static final ThreadLocal<Context> CONTEXT = new ThreadLocal<>();
    private final EryBuyer plugin;

    public PlaceholderAPIHook(EryBuyer plugin) {
        this.plugin = plugin;
    }

    @Override
    public @NotNull String getIdentifier() { return "buyer"; }

    @Override
    public @NotNull String getAuthor() {return "Agentk"; }

    @Override
    public @NotNull String getVersion() { return plugin.getDescription().getVersion(); }

    @Override
    public boolean persist() { return true; }

    public static String apply(Player player, String text, Context context) {
        Context previous = CONTEXT.get();
        if (context == null) CONTEXT.remove(); else CONTEXT.set(context);
        try {
            return PlaceholderAPI.setPlaceholders(player, text);
        } finally {
            if (previous == null) CONTEXT.remove(); else CONTEXT.set(previous);
        }
    }

    @Override
    public String onPlaceholderRequest(Player player, @NotNull String params) {
        if (player == null) return null;
        Context context = CONTEXT.get();
        if (params.startsWith("category_")) return category(player, params.substring(9), context);
        if (params.startsWith("best_")) return best(player, params.substring(5), context);
        if (params.startsWith("points_player_")) {
            try {
                return top(Integer.parseInt(params.substring(14)));
            } catch (NumberFormatException ignored) {
                return EMPTY_TOP;
            }
        }
        switch (params) {
            case "total_points": return String.valueOf(plugin.getCategoryManager().getTotalPoints(player.getUniqueId()));
            case "tokens": return String.valueOf(plugin.getDataBase().getTokens(player.getUniqueId()));
            case "token_amount": return context == null || context.tokenAmount() == null ? null : String.valueOf(context.tokenAmount());
            case "autobuyer_status": return plugin.getAutoBuyerManager().isAutobuyerEnabled(player)
                    ? plugin.getMessagesConfig().getPlaceholderEnableAutobuyer()
                    : plugin.getMessagesConfig().getPlaceholderDisableAutobuyer();
            case "booster_name": return boosterName(player);
            case "booster_status": return boosterStatus(plugin, player);
            case "booster_timer": return boosterTimer(plugin, player.getUniqueId());
            case "update_bestitem": return duration(plugin.getBestManager() == null ? 0 : plugin.getBestManager().getSecondsUntilNextRotation());
            case "limit_max":
            case "limit_now":
            case "limit_remaining": return limit(params, context);
            default: return null;
        }
    }

    private String category(Player player, String key, Context context) {
        CategoryManager manager = plugin.getCategoryManager();
        String id = context == null ? null : context.categoryId();
        if (id == null && context != null && context.item() != null) id = manager.getResolver().forMaterial(context.item().getMaterial());
        if (id == null) id = manager.getResolver().forPlayer(player);
        if (!categoryKey(key)) {
            for (int separator = key.lastIndexOf('_'); separator > 0; separator = key.lastIndexOf('_', separator - 1)) {
                String candidate = key.substring(0, separator);
                String field = key.substring(separator + 1);
                if (manager.getCategory(candidate) != null && categoryKey(field)) {
                    id = candidate;
                    key = field;
                    break;
                }
            }
            if (!categoryKey(key)) return null;
        }
        CategoryDefinition category = manager.getCategory(id);
        if (category == null) {
            switch (key) {
                case "name": return "";
                case "multiplier": return "1";
                case "progress": return "0%";
                default: return "0";
            }
        }
        if (key.equals("name")) return category.getName();
        if (key.equals("max_level")) return String.valueOf(category.getMaxLevel());
        long points = manager.getPoints(player.getUniqueId(), id);
        switch (key) {
            case "level": return String.valueOf(category.getLevel(points).getLevel());
            case "points": return String.valueOf(points);
            case "multiplier": return BigDecimal.valueOf(category.getLevel(points).getMultiplier()).stripTrailingZeros().toPlainString();
            case "points_remaining": return String.valueOf(category.getRemaining(points));
            case "next_points":
                CategoryLevel next = category.getNextLevel(points);
                return String.valueOf(next == null ? points : next.getPoints());
            case "progress": return category.getProgress(points) + "%";
            default: return null;
        }
    }

    private static boolean categoryKey(String key) {
        switch (key) {
            case "name": case "level": case "max_level": case "points":
            case "multiplier": case "points_remaining": case "next_points": case "progress": return true;
            default: return false;
        }
    }

    private String boosterName(Player player) {
        String name = plugin.getShopManager() == null ? null : plugin.getShopManager().getPurchasedBoosterName(player.getUniqueId());
        return name == null ? "" : name;
    }

    public static String boosterStatus(EryBuyer plugin, Player player) {
        String name = plugin.getShopManager() == null ? null : plugin.getShopManager().getPurchasedBoosterName(player.getUniqueId());
        return HexUtils.colorize(name == null ? plugin.getMessagesConfig().getPlaceholderNoBooster() : name);
    }

    public static String boosterTimer(EryBuyer plugin, UUID uuid) {
        long seconds = plugin.getShopManager() == null ? 0 : plugin.getShopManager().getRemainingBoosterSeconds(uuid);
        return String.format(Locale.ROOT, "%02d:%02d", seconds / 60, seconds % 60);
    }

    private static String limit(String key, Context context) {
        if (context == null || context.item() == null || context.soldNow() == null) return null;
        switch (key) {
            case "limit_max": return String.valueOf(context.item().getLimit());
            case "limit_now": return String.valueOf(context.soldNow());
            case "limit_remaining": return String.valueOf(Math.max(0, context.item().getLimit() - context.soldNow()));
            default: return null;
        }
    }

    private String best(Player player, String key, Context context) {
        int separator = key.lastIndexOf('_');
        if (separator < 1 || plugin.getBestManager() == null) return null;
        int slot;
        try {
            slot = Integer.parseInt(key.substring(separator + 1));
        } catch (NumberFormatException ignored) {
            return null;
        }
        BestItem item = plugin.getBestManager().getActiveBySlot(slot);
        if (item == null) return "0";
        String field = key.substring(0, separator);
        if (field.startsWith("custom_price") || field.startsWith("default_price")) {
            item = context != null && context.item() != null && context.item().getSlot() == slot
                    ? context.item() : plugin.getPriceManager().preview(player, item);
        }
        switch (field) {
            case "custom_price_x1": return Placeholders.formatDouble(item.getCustomPrice());
            case "custom_price_x64": return Placeholders.formatDouble(item.getCustomPrice64());
            case "default_price": return Placeholders.formatDouble(item.getDefaultPrice());
            case "default_price_64": return Placeholders.formatDouble(item.getDefaultPrice64());
            case "limit": return String.valueOf(item.getLimit());
            case "limit_now": return String.valueOf(plugin.getBestManager().getSoldAmount(item.getMaterialName()));
            case "material": return item.getMaterialName();
            default: return null;
        }
    }

    private String top(int position) {
        List<Map.Entry<String, Long>> top = plugin.getDataBase().getTopPoints();
        if (position <= 0 || top == null || position > top.size()) return EMPTY_TOP;
        Map.Entry<String, Long> entry = top.get(position - 1);
        String name = entry.getKey();
        try {
            OfflinePlayer offline = Bukkit.getOfflinePlayer(UUID.fromString(name));
            if (offline.getName() != null) name = offline.getName();
        } catch (IllegalArgumentException ignored) { }
        return name + " " + entry.getValue();
    }

    private static String duration(long seconds) {
        seconds = Math.max(0, seconds);
        return String.format(Locale.ROOT, "%02d:%02d:%02d", seconds / 3600, seconds % 3600 / 60, seconds % 60);
    }
}
