package com.agent1k.core.config;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.util.List;

public class MessagesConfig {

    private static final String FILE_NAME = "messages.yml";

    private final JavaPlugin plugin;
    private File file;
    private FileConfiguration messages;

    public MessagesConfig(@NotNull JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void loadMessages() {
        file = new File(plugin.getDataFolder(), FILE_NAME);
        if (!file.exists()) {
            plugin.saveResource(FILE_NAME, false);
        }
        messages = YamlConfiguration.loadConfiguration(file);
    }

    public void reloadMessages() {
        if (file == null) {
            file = new File(plugin.getDataFolder(), FILE_NAME);
        }
        messages = YamlConfiguration.loadConfiguration(file);
    }

    @NotNull
    public List<String> getMessageCategoryLevelUp() {
        return messages.getStringList("message.category-level-up");
    }

    @NotNull
    public FileConfiguration getMessages() {
        return messages;
    }

    @NotNull
    public List<String> getMessageErrorBoosterBuy() {
        if (!messages.contains("message.error-booster-buy")) {
            return java.util.Collections.singletonList("[message] &fВы уже купили данный бустер подождите когда он истечет");
        }
        return messages.getStringList("message.error-booster-buy");
    }

    @NotNull
    public List<String> getMessageBoosterBuy() {
        return messages.getStringList("message.booster-buy");
    }

    @NotNull
    public List<String> getMessageNoItem() {
        return messages.getStringList("message.error-no-item");
    }

    @NotNull
    public List<String> getMessageSuccessfullyBuyer() {
        return messages.getStringList("message.successfully-buyer");
    }

    @NotNull
    public List<String> getMessageAutoBuyer() {
        return messages.getStringList("message.autobuyer-use");
    }

    @NotNull
    public List<String> getMessageAutoBuyerStatus() {
        return messages.getStringList("message.autobuyer-status");
    }

    @NotNull
    public List<String> getMessageNoPermission() {
        return messages.getStringList("message.error-permission");
    }

    @NotNull
    public List<String> getMessageLessThan64Items() {
        return messages.getStringList("message.less-than-64-items");
    }

    @NotNull
    public List<String> getMessageLimitCompleted() {
        return messages.getStringList("message.limit-completed");
    }

    @NotNull
    public List<String> getBestItemSoldOutLore() {
        return messages.getStringList("lore.best-item-sold-out");
    }

    @NotNull
    public List<String> getMessageUpdateBestItem() {
        return messages.getStringList("message.update-best-item");
    }

    @NotNull
    public List<String> getMessageAdminBuyer() {
        return messages.getStringList("message.admin-buyer");
    }

    @NotNull
    public List<String> getMessageConfigReload() {
        return messages.getStringList("message.config-reload");
    }

    @NotNull
    public List<String> getMessageTokenGive() {
        return messages.getStringList("message.token-give");
    }

    @NotNull
    public List<String> getMessageNoTokens() {
        return messages.getStringList("message.no-tokens");
    }

    @NotNull
    public String getPlaceholderNoBooster() {
        return messages.getString("placeholder.no-booster", "&#FF8A80Нет бустера");
    }

    @NotNull
    public String getPlaceholderEnableAutobuyer() {
        return messages.getString("placeholder.enable-autobuyer");
    }

    @NotNull
    public String getPlaceholderDisableAutobuyer() {
        return messages.getString("placeholder.disable-autobuyer");
    }
    @NotNull
    public String getPlaceholderEnableItemAutobuyer() {
        return messages.getString("placeholder.enable-item-autobuyer");
    }

    @NotNull
    public String getPlaceholderDisableItemAutobuyer() {
        return messages.getString("placeholder.disable-item-autobuyer");
    }

}
