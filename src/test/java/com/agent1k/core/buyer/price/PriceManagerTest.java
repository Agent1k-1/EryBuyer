package com.agent1k.core.buyer.price;

import com.agent1k.api.event.PlayerSellEvent;
import com.agent1k.api.impl.BuyerAPIImpl;
import com.agent1k.api.price.PriceAPI;
import com.agent1k.api.price.PriceProvider;
import com.agent1k.core.EryBuyer;
import com.agent1k.core.action.ActionType;
import com.agent1k.core.buyer.autobuyer.AutoBuyerManager;
import com.agent1k.core.buyer.autobuyer.AutoBuyerSettingsManager;
import com.agent1k.core.buyer.autobuyer.task.AutoBuyerTask;
import com.agent1k.core.buyer.best.item.BestItem;
import com.agent1k.core.buyer.best.manager.BestManager;
import com.agent1k.core.buyer.category.manager.CategoryManager;
import com.agent1k.core.buyer.category.resolver.CategoryResolver;
import com.agent1k.core.config.Configs;
import com.agent1k.core.config.MessagesConfig;
import com.agent1k.core.db.Database;
import com.agent1k.core.economy.VaultAPI;
import com.agent1k.core.folia.Scheduler;
import com.agent1k.core.gui.BuyerGUI;
import com.agent1k.core.gui.entry.Entry;
import com.agent1k.core.gui.loader.MenuLoader;
import com.agent1k.core.papi.Placeholders;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import java.io.File;
import java.lang.reflect.Field;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class PriceManagerTest {
    private final EryBuyer plugin = mock(EryBuyer.class);
    private final Player player = mock(Player.class);
    private final Economy economy = mock(Economy.class);
    private final PriceManager prices = new PriceManager(plugin);
    private final PriceAPI api = new BuyerAPIImpl(plugin);
    private final Entry entry = new Entry("diamond", Material.DIAMOND, "Diamond", List.of(), 10, 640, 12);
    private final PriceProvider bonus = (p, material, price) -> price + 2;
    private Field serverField;
    private Object oldServer;

    @Before
    public void setup() throws Exception {
        Server server = mock(Server.class);
        PluginManager plugins = mock(PluginManager.class);
        when(server.getPluginManager()).thenReturn(plugins);
        serverField = Bukkit.class.getDeclaredField("server");
        serverField.setAccessible(true);
        oldServer = serverField.get(null);
        serverField.set(null, server);
        Field pluginServer = JavaPlugin.class.getDeclaredField("server");
        pluginServer.setAccessible(true);
        pluginServer.set(plugin, server);
        BuyerGUI gui = mock(BuyerGUI.class);
        when(plugin.getBuyerGUI()).thenReturn(gui);
        when(gui.getBuyableEntries()).thenReturn(List.of(entry));
        when(gui.getEntry("mine", 12)).thenReturn(entry);
        when(plugin.getPriceManager()).thenReturn(prices);
        when(plugin.getAutoBuyerManager()).thenReturn(mock(AutoBuyerManager.class));
        when(plugin.getMessagesConfig()).thenReturn(mock(MessagesConfig.class));
        when(plugin.getConfigManager()).thenReturn(mock(Configs.class));
        VaultAPI vault = mock(VaultAPI.class);
        when(plugin.getEconomyManager()).thenReturn(vault);
        when(vault.getEconomy()).thenReturn(economy);
        UUID uuid = UUID.randomUUID();
        when(player.getUniqueId()).thenReturn(uuid);
        CategoryManager categories = mock(CategoryManager.class);
        when(plugin.getCategoryManager()).thenReturn(categories);
        when(categories.getResolver()).thenReturn(new CategoryResolver(plugin));
        when(categories.preparePlayer(uuid)).thenReturn(true);
        when(categories.getMultiplier(uuid, null)).thenReturn(1.5);
        PlayerInventory inventory = mock(PlayerInventory.class);
        when(player.getInventory()).thenReturn(inventory);
        when(inventory.getContents()).thenReturn(new ItemStack[]{new ItemStack(Material.DIAMOND, 64)});
    }

    @After
    public void restoreServer() throws Exception {
        serverField.set(null, oldServer);
    }

    @Test
    public void providersRunOnceInOrderBeforeCategory() {
        assertEquals(15, prices.preview(player, entry).priceX1, 0);
        assertEquals(10, api.getBasePrice(Material.DIAMOND), 0);
        assertEquals(15, api.getSellPrice(player, Material.DIAMOND), 0);
        api.registerPriceProvider(bonus);
        api.registerPriceProvider(bonus);
        PriceProvider twice = (p, material, price) -> price * 2;
        api.registerPriceProvider(twice);
        assertEquals(36, api.getSellPrice(player, Material.DIAMOND), 0);
        assertEquals(0, api.getSellPrice(player, Material.DIRT), 0);
        api.unregisterPriceProvider(bonus);
        assertEquals(30, api.getSellPrice(player, Material.DIAMOND), 0);
        api.unregisterPriceProvider(twice);
        assertEquals(15, prices.preview(player, entry).priceX1, 0);
    }

    @Test
    public void levelUpRefreshesOnlyThePlayersMenuAndUpdatesBothPrices() throws Exception {
        Field dataFolder = JavaPlugin.class.getDeclaredField("dataFolder");
        dataFolder.setAccessible(true);
        dataFolder.set(plugin, new File("src/main/resources"));
        when(plugin.getMenuRegistry()).thenReturn(new MenuLoader(plugin));
        Database database = mock(Database.class);
        when(database.saveCategoryProgress(any())).thenReturn(true);
        when(plugin.getDataBase()).thenReturn(database);
        Scheduler scheduler = mock(Scheduler.class);
        when(plugin.getScheduler()).thenReturn(scheduler);
        when(player.isOnline()).thenReturn(true);
        CategoryManager categories = new CategoryManager(plugin);
        when(plugin.getCategoryManager()).thenReturn(categories);
        try {
            assertTrue(categories.reload());
            assertEquals("mine", categories.getResolver().forEntry(entry));
            categories.addPoints(player, "mine", 999);
            verifyNoInteractions(scheduler);
            assertSame(entry, prices.preview(player, entry));

            categories.addPoints(player, "mine", 1);
            ArgumentCaptor<Runnable> update = ArgumentCaptor.forClass(Runnable.class);
            verify(scheduler).runForPlayer(eq(player), update.capture());
            update.getValue().run();
            verify(plugin.getBuyerGUI()).refreshOpenInventory(player);
            Entry offer = prices.preview(player, entry);
            String lore = Placeholders.applyCategory("%prince-x1% / %prince-x64%", player, offer, 1, "mine");
            assertEquals("11.00 / 704.00", lore.replace(',', '.'));
            assertEquals(api.getSellPrice(player, Material.DIAMOND), offer.priceX1, 0);
            ActionType.dispatch(plugin, player, "[sell] 64", "mine", 12);
            verify(economy).depositPlayer(player, offer.priceX64);

            Player other = mock(Player.class);
            when(other.getUniqueId()).thenReturn(UUID.randomUUID());
            assertSame(entry, prices.preview(other, entry));
            Entry sugar = new Entry("sugar", Material.SUGAR_CANE, "Sugar", List.of(), 90, 5760, 20);
            assertEquals("farma", categories.getResolver().forEntry(sugar));
            assertSame(sugar, prices.preview(player, sugar));
        } finally {
            categories.close();
        }
    }

    @Test
    public void stackPreviewUsesActualUnitPriceEvenWithoutProviders() {
        when(plugin.getCategoryManager().getMultiplier(player.getUniqueId(), null)).thenReturn(1.0);
        Entry item = new Entry("diamond", Material.DIAMOND, "Diamond", List.of(), 10, 0, 12);
        assertEquals(640, prices.preview(player, item).priceX64, 0);
    }

    @Test
    public void demandPriceMatchesPayoutWithoutProviders() {
        BestManager best = new BestManager(plugin);
        BestItem item = new BestItem("Diamond", Material.DIAMOND, 10, 64, 12.5, 0, 0, 12);
        best.getActiveItems().put(12, item);
        BestItem offer = prices.preview(player, item);
        String lore = Placeholders.applyBest("%custom-item-price-x1% / %custom-item-price-x64%", offer, 0);
        assertEquals("18.75 / 1200.00", lore.replace(',', '.'));
        best.sell(player, 12, 64);
        verify(economy).depositPlayer(player, offer.getCustomPrice64());
    }

    @Test
    public void failedProvidersKeepLastValidPrice() {
        api.registerPriceProvider(bonus);
        api.registerPriceProvider((p, m, price) -> { throw new IllegalStateException(); });
        for (double value : new double[]{0, -1, Double.NaN, Double.POSITIVE_INFINITY, Double.MAX_VALUE}) {
            api.registerPriceProvider((p, m, price) -> value);
        }
        assertEquals(18, api.getSellPrice(player, Material.DIAMOND), 0);
        prices.clear();
        assertEquals(15, api.getSellPrice(player, Material.DIAMOND), 0);
    }

    @Test
    public void manualSaleMatchesMenuWithoutChangingTemplate() {
        api.registerPriceProvider(bonus);
        Entry offer = prices.preview(player, entry);
        assertEquals(18, offer.priceX1, 0);
        assertEquals(1152, offer.priceX64, 0);
        assertEquals(640, entry.priceX64, 0);
        ActionType.dispatch(plugin, player, "[sell] 64", "mine", 12);
        verify(economy).depositPlayer(player, offer.priceX64);
    }

    @Test
    public void automaticSaleUsesProviderOnceAndReportsPayout() throws Exception {
        Scheduler scheduler = mock(Scheduler.class);
        when(plugin.getScheduler()).thenReturn(scheduler);
        when(plugin.getDataBase()).thenReturn(mock(Database.class));
        when(plugin.getServer().getPlayer(player.getUniqueId())).thenReturn(player);
        when(player.isOnline()).thenReturn(true);
        AutoBuyerManager manager = plugin.getAutoBuyerManager();
        when(manager.isAutobuyerEnabled(player)).thenReturn(true);
        AutoBuyerSettingsManager settings = new AutoBuyerSettingsManager(plugin);
        when(plugin.getAutoBuyerSettings()).thenReturn(settings);
        AutoBuyerTask task = new AutoBuyerTask(plugin, manager);
        PriceProvider provider = mock(PriceProvider.class);
        when(provider.getPrice(player, Material.DIAMOND, 10)).thenReturn(12.0);
        api.registerPriceProvider(provider);
        try {
            settings.load(player.getUniqueId()).get(5, TimeUnit.SECONDS);
            task.start();
            task.markDirty(player.getUniqueId());
            ArgumentCaptor<Runnable> tick = ArgumentCaptor.forClass(Runnable.class);
            verify(scheduler).runGlobalTimer(tick.capture(), anyLong(), anyLong());
            tick.getValue().run();
            ArgumentCaptor<Runnable> sale = ArgumentCaptor.forClass(Runnable.class);
            verify(scheduler).runForPlayer(eq(player), sale.capture());
            sale.getValue().run();
            verify(provider).getPrice(player, Material.DIAMOND, 10);
            verify(economy).depositPlayer(player, 1152);
            verifySale(64, 1152);
        } finally {
            task.stop();
            settings.close();
        }
    }

    @Test
    public void bestSalePreservesDemandFactorAndLimit() {
        BestManager best = new BestManager(plugin);
        BestItem item = new BestItem("Diamond", Material.DIAMOND, 10, 5, 12.5, 0, 0, 12);
        best.getActiveItems().put(12, item);
        api.registerPriceProvider(bonus);
        BestItem preview = prices.preview(player, item);
        assertEquals(22.5, preview.getCustomPrice(), 0);
        assertEquals("1.25", Placeholders.applyBest("%custom-item-factor%", preview, 0).replace(',', '.'));
        best.sell(player, 12, -1);
        verify(economy).depositPlayer(player, 112.5);
        verifySale(5, 112.5);
        assertEquals(5, best.getSoldAmount("Diamond"));
        assertEquals(12.5, item.getCustomPrice(), 0);
    }

    private void verifySale(int amount, double price) {
        ArgumentCaptor<PlayerSellEvent> event = ArgumentCaptor.forClass(PlayerSellEvent.class);
        verify(plugin.getServer().getPluginManager()).callEvent(event.capture());
        assertEquals(amount, event.getValue().getAmount());
        assertEquals(price, event.getValue().getPrice(), 0);
    }
}
