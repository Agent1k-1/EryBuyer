package com.agent1k.core;

import com.agent1k.core.addon.AddonManager;
import com.agent1k.api.EryBuyerAPI;
import com.agent1k.api.impl.BuyerAPIImpl;
import com.agent1k.core.bossbar.Bossbars;
import com.agent1k.core.bstats.Metrics;
import com.agent1k.core.buyer.autobuyer.AutoBuyerManager;
import com.agent1k.core.buyer.autobuyer.AutoBuyerSettingsManager;
import com.agent1k.core.buyer.best.manager.BestManager;
import com.agent1k.core.buyer.category.manager.CategoryManager;
import com.agent1k.core.buyer.price.PriceManager;
import com.agent1k.core.commands.AdbuyerCommand;
import com.agent1k.core.commands.AutoBuyerCommand;
import com.agent1k.core.commands.BuyerCommand;
import com.agent1k.core.commands.sub.GiveCMD;
import com.agent1k.core.commands.sub.ReloadCMD;
import com.agent1k.core.commands.tab.AdbuyerTabCompleter;
import com.agent1k.core.config.Configs;
import com.agent1k.core.config.MessagesConfig;
import com.agent1k.core.config.dbConfig;
import com.agent1k.core.db.Database;
import com.agent1k.core.economy.VaultAPI;
import com.agent1k.core.folia.FoliaDetector;
import com.agent1k.core.folia.Scheduler;
import com.agent1k.core.folia.impl.factory.SchedulerFactory;
import com.agent1k.core.gui.BuyerGUI;
import com.agent1k.core.gui.loader.MenuLoader;
import com.agent1k.core.listeners.InventoryChangeListener;
import com.agent1k.core.listeners.InventoryListener;
import com.agent1k.core.listeners.PlayerQuitListener;
import com.agent1k.core.papi.PlaceholderAPIHook;
import com.agent1k.core.buyer.shop.ShopGUI;
import com.agent1k.core.buyer.shop.manager.ShopManager;
import com.agent1k.core.utils.update.UpdateChecker;
import com.agent1k.core.buyer.shop.listener.ShopClickListener;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class EryBuyer extends JavaPlugin {

    private static final String[] ASCII_LOGO = {
            ChatColor.RED + "███████╗██████╗░██╗░░░██╗██████╗░██╗░░░██╗██╗░░░██╗███████╗██████╗░",
            ChatColor.RED + "██╔════╝██╔══██╗╚██╗░██╔╝██╔══██╗██║░░░██║╚██╗░██╔╝██╔════╝██╔══██╗",
            ChatColor.RED + "█████╗░░██████╔╝░╚████╔╝░██████╦╝██║░░░██║░╚████╔╝░█████╗░░██████╔╝",
            ChatColor.RED + "██╔══╝░░██╔══██╗░░╚██╔╝░░██╔══██╗██║░░░██║░░╚██╔╝░░██╔══╝░░██╔══██╗",
            ChatColor.RED + "███████╗██║░░██║░░░██║░░░██████╦╝╚██████╔╝░░░██║░░░███████╗██║░░██║",
            ChatColor.RED + "╚══════╝╚═╝░░╚═╝░░░╚═╝░░░╚═════╝░░╚═════╝░░░░╚═╝░░░╚══════╝╚═╝░░╚═╝"
    };

    private static EryBuyer instance;
    private VaultAPI vaultAPI;
    private Configs configManager;
    private MessagesConfig messagesConfig;
    private MenuLoader menuLoader;
    private BuyerGUI buyerGUI;
    private AutoBuyerManager autoBuyerManager;
    private AutoBuyerSettingsManager autoBuyerSettings;
    private Bossbars bossbars;
    private CategoryManager categoryManager;
    private final PriceManager priceManager = new PriceManager(this);
    private dbConfig dbConfig;
    private BestManager bestManager;
    private AddonManager addonManager;
    private ShopManager shopManager;
    private ShopGUI shopGUI;
    private Scheduler scheduler;

    @Override
    public void onEnable() {
        instance = this;

        scheduler = SchedulerFactory.create(this);
        if (FoliaDetector.isFolia()) {
            getLogger().info("Обнаружена Folia, используется региональный планировщик");
        }

        configManager = new Configs(this);
        configManager.loadConfigs();

        messagesConfig = new MessagesConfig(this);
        messagesConfig.loadMessages();

        menuLoader = new MenuLoader(this);
        menuLoader.saveDefaults(configManager.getRegisterMenu());

        dbConfig = new dbConfig(this);
        categoryManager = new CategoryManager(this);
        if (!getDataBase().isConnected() || !categoryManager.enable()) {;
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        vaultAPI = new VaultAPI(this);
        if (!vaultAPI.isEnabled()) {
            Bukkit.getConsoleSender().sendMessage(vaultAPI.getStatus());
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        bestManager = new BestManager(this);
        bestManager.enable();

        buyerGUI = new BuyerGUI(this, configManager, menuLoader);
        bossbars = new Bossbars(this);
        autoBuyerSettings = new AutoBuyerSettingsManager(this);
        autoBuyerManager = new AutoBuyerManager(this);

        EryBuyerAPI.register(new BuyerAPIImpl(this));

        getCommand("buyer").setExecutor(new BuyerCommand(this));
        getCommand("autobuyer").setExecutor(new AutoBuyerCommand(this));

        AdbuyerCommand adbuyerCommand = new AdbuyerCommand(this);
        adbuyerCommand.register(new ReloadCMD(this, adbuyerCommand));
        adbuyerCommand.register(new GiveCMD(this, adbuyerCommand));
        getCommand("adbuyer").setExecutor(adbuyerCommand);
        getCommand("adbuyer").setTabCompleter(new AdbuyerTabCompleter(adbuyerCommand));

        getServer().getPluginManager().registerEvents(new InventoryListener(this), this);
        getServer().getPluginManager().registerEvents(new InventoryChangeListener(this), this);
        getServer().getPluginManager().registerEvents(new PlayerQuitListener(this), this);

        if (getServer().getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            new PlaceholderAPIHook(this).register();
        }

        addonManager = new AddonManager(this);
        addonManager.enable();

        shopManager = new ShopManager(this);
        shopManager.enable();
        shopGUI = new ShopGUI(this);
        getServer().getPluginManager().registerEvents(new ShopClickListener(this), this);

        startMenuRefreshTask();

        int pluginId = 31977;
        Metrics metrics = new Metrics(this, pluginId);
        metrics.addCustomChart(new Metrics.SimplePie("chart_id", () -> "My value"));
        new UpdateChecker(this).check();
        Bukkit.getConsoleSender().sendMessage(ASCII_LOGO);
        Bukkit.getConsoleSender().sendMessage(ChatColor.WHITE + "Плагин: " + ChatColor.GREEN + "включён");
        Bukkit.getConsoleSender().sendMessage(ChatColor.WHITE + "Версия: " + ChatColor.YELLOW + getDescription().getVersion());
        Bukkit.getConsoleSender().sendMessage(ChatColor.WHITE + "Автор: " + ChatColor.AQUA + "Agent1k");
        Bukkit.getConsoleSender().sendMessage(vaultAPI.getStatus());
        Bukkit.getConsoleSender().sendMessage(ChatColor.WHITE + "Ядро: " + ChatColor.YELLOW + getServer().getName() + " (" + getServer().getVersion() + ")");
    }

    @Override
    public void onDisable() {
        if (addonManager != null) addonManager.disable();
        priceManager.clear();
        if (autoBuyerManager != null) autoBuyerManager.shutdown();
        if (bossbars != null) bossbars.shutdown();
        if (bestManager != null) bestManager.shutdown();
        if (autoBuyerSettings != null) autoBuyerSettings.close();
        if (categoryManager != null) categoryManager.close();
        if (dbConfig != null) dbConfig.close();
        EryBuyerAPI.unregister();
        Bukkit.getConsoleSender().sendMessage(ASCII_LOGO);
        Bukkit.getConsoleSender().sendMessage(ChatColor.WHITE + "Плагин: " + ChatColor.RED + "выключен");
        Bukkit.getConsoleSender().sendMessage(ChatColor.WHITE + "Версия: " + ChatColor.YELLOW + getDescription().getVersion());
        Bukkit.getConsoleSender().sendMessage(ChatColor.WHITE + "Автор: " + ChatColor.AQUA + "Agent1k");
        Bukkit.getConsoleSender().sendMessage(ChatColor.WHITE + "Ядро: " + ChatColor.YELLOW + getServer().getName() + " (" + getServer().getVersion() + ")");
        instance = null;
    }

    private void startMenuRefreshTask() {
        scheduler.runGlobalTimer(() -> {
            for (org.bukkit.entity.Player player : getServer().getOnlinePlayers()) {
                scheduler.runForPlayer(player, () -> {
                    buyerGUI.refreshOpenInventory(player);
                });
            }
        }, 20L, 20L);
    }

    @NotNull
    public Scheduler getScheduler() {
        return scheduler;
    }


    @Nullable
    public static EryBuyer getInstance() {
        return instance;
    }

    @NotNull
    public VaultAPI getEconomyManager() {
        return vaultAPI;
    }

    @NotNull
    public Configs getConfigManager() {
        return configManager;
    }

    @NotNull
    public MessagesConfig getMessagesConfig() {
        return messagesConfig;
    }

    @NotNull
    public MenuLoader getMenuRegistry() {
        return menuLoader;
    }

    @NotNull
    public BuyerGUI getBuyerGUI() {
        return buyerGUI;
    }

    @NotNull
    public AutoBuyerSettingsManager getAutoBuyerSettings() {
        return autoBuyerSettings;
    }

    public AutoBuyerManager getAutoBuyerManager() {
        return autoBuyerManager;
    }

    @NotNull
    public Bossbars getBossBarManager() {
        return bossbars;
    }

    @NotNull
    public CategoryManager getCategoryManager() {
        return categoryManager;
    }

    public PriceManager getPriceManager() {
        return priceManager;
    }

    @NotNull
    public Database getDataBase() {
        return dbConfig.getDatabase();
    }
    @NotNull
    public dbConfig getDatabaseManager() {
        return dbConfig;
    }

    @NotNull
    public BestManager getBestManager() {
        return bestManager;
    }

    @NotNull
    public AddonManager getAddonManager() {
        return addonManager;
    }

    @NotNull
    public ShopManager getShopManager() {
        return shopManager;
    }

    @NotNull
    public ShopGUI getShopGUI() {
        return shopGUI;
    }
}
