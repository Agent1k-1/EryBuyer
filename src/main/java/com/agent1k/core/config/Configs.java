package com.agent1k.core.config;

import java.util.List;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

public class Configs {

    private final JavaPlugin plugin;
    private FileConfiguration config;

    public Configs(@NotNull JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void loadConfigs() {
        plugin.saveDefaultConfig();
        config = plugin.getConfig();
        migrateMenuConfig();
    }

    private void migrateMenuConfig() {
        boolean changed = false;
        if (!config.contains("check-updates", true)) {
            config.set("check-updates", true);
            changed = true;
        }
        if (config.contains("autobuyer-settings", true)) {
            config.set("autobuyer-settings", null);
            changed = true;
        }
        List<String> menus = new java.util.ArrayList<>(config.getStringList("register-menu"));
        if (!menus.contains("menu/autobuyer.yml")) {
            menus.add("menu/autobuyer.yml");
            config.set("register-menu", menus);
            changed = true;
        }
        if (!menus.contains("menu/food.yml")) {
            menus.add("menu/food.yml");
            config.set("register-menu", menus);
            changed = true;
        }
        if (changed) plugin.saveConfig();
    }

    public void reloadConfig() {
        plugin.reloadConfig();
        config = plugin.getConfig();
        migrateMenuConfig();
    }

    @NotNull
    public FileConfiguration getConfig() {
        return config;
    }

    @NotNull
    public String getSoundOpenMenu() {
        return config.getString("sound.sound_open_menu.sound");
    }

    public float getSoundOpenMenuPitch() {
        return (float) config.getDouble("sound.sound_open_menu.pitch");
    }

    public float getSoundOpenMenuVolume() {
        return (float) config.getDouble("sound.sound_open_menu.volume");
    }

    public boolean isSoundOpenMenuEnabled() {
        return config.getBoolean("sound.sound_open_menu.enabled");
    }

    @NotNull
    public String getSoundNoItem() {
        return config.getString("sound.no-item-sound.sound");
    }

    public float getSoundNoItemPitch() {
        return (float) config.getDouble("sound.no-item-sound.pitch");
    }

    public float getSoundNoItemVolume() {
        return (float) config.getDouble("sound.no-item-sound.volume");
    }

    public boolean isSoundNoItemEnabled() {
        return config.getBoolean("sound.no-item-sound.enabled");
    }

    @NotNull
    public String getSoundExchange() {
        return config.getString("sound.exchange-sound.sound");
    }

    public float getSoundExchangePitch() {
        return (float) config.getDouble("sound.exchange-sound.pitch");
    }

    public float getSoundExchangeVolume() {
        return (float) config.getDouble("sound.exchange-sound.volume");
    }

    public boolean isSoundExchangeEnabled() {
        return config.getBoolean("sound.exchange-sound.enabled");
    }

    @NotNull
    public String getSoundAutobuyer() {
        return config.getString("sound.autobuyer-sound.sound");
    }

    public float getSoundAutobuyerPitch() {
        return (float) config.getDouble("sound.autobuyer-sound.pitch");
    }

    public float getSoundAutobuyerVolume() {
        return (float) config.getDouble("sound.autobuyer-sound.volume");
    }

    public boolean isSoundAutobuyerEnabled() {
        return config.getBoolean("sound.autobuyer-sound.enabled");
    }

    public boolean isBossbarEnabled() {
        return config.getBoolean("bossbar-settings.bossbar");
    }

    @NotNull
    public String getBossbarText() {
        return config.getString("bossbar-settings.text");
    }

    @NotNull
    public String getBossbarColor() {
        return config.getString("bossbar-settings.color");
    }

    public long getAutobuyerTime() {
        return config.getLong("bossbar-settings.autobuyer-time");
    }

    public boolean isBestMenuEnabled() {
        return config.getBoolean("buyer-settings.enable-best-menu");
    }

    public long getUpdateCustomItems() {
        return config.getLong("buyer-settings.update-custom-items");
    }

    public int getBuyerTopUpdateInterval() {
        return config.getInt("buyer-top.update-interval");
    }

    @NotNull
    public List<String> getRegisterMenu() {
        return config.getStringList("register-menu");
    }

    public boolean isBuyerShopEnabled() {
        return config.getBoolean("buyer-settings.buyer-shop");
    }

    @NotNull
    public List<String> getShopRegister() {
        return config.getStringList("buyer-settings.shop-register");
    }
}