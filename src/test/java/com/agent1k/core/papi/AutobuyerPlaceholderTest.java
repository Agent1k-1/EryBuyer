package com.agent1k.core.papi;

import com.agent1k.core.EryBuyer;
import com.agent1k.core.buyer.autobuyer.AutoBuyerManager;
import com.agent1k.core.buyer.autobuyer.AutoBuyerSettingsManager;
import com.agent1k.core.buyer.best.item.BestItem;
import com.agent1k.core.buyer.category.manager.CategoryManager;
import com.agent1k.core.buyer.shop.manager.ShopManager;
import com.agent1k.core.config.Configs;
import com.agent1k.core.config.MessagesConfig;
import com.agent1k.core.db.Database;
import com.agent1k.core.gui.entry.Entry;
import com.agent1k.core.utils.HexUtils;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Server;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.PluginManager;
import org.junit.*;
import java.lang.reflect.Field;
import java.util.*;
import java.util.concurrent.TimeUnit;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class AutobuyerPlaceholderTest {
    private AutoBuyerSettingsManager settings;
    private Player player;
    private Field instanceField;
    private Field serverField;
    private Object previousInstance;
    private Object previousServer;
    private Entry entry;
    private EryBuyer plugin;
    private Database database;
    private MessagesConfig messages;
    private CategoryManager categories;

    @Before
    public void setup() throws Exception {
        plugin = mock(EryBuyer.class);
        database = mock(Database.class);
        when(plugin.getDataBase()).thenReturn(database);
        categories = mock(CategoryManager.class);
        when(plugin.getCategoryManager()).thenReturn(categories);
        when(database.loadAutoBuyerSettings(any())).thenReturn(Collections.emptyMap());
        Configs configs = mock(Configs.class);
        when(plugin.getConfigManager()).thenReturn(configs);
        when(configs.getConfig()).thenReturn(new YamlConfiguration());
        when(plugin.getAutoBuyerManager()).thenReturn(mock(AutoBuyerManager.class));
        messages = mock(MessagesConfig.class);
        when(plugin.getMessagesConfig()).thenReturn(messages);
        when(messages.getPlaceholderDisableAutobuyer()).thenReturn("off");
        when(messages.getPlaceholderEnableAutobuyer()).thenReturn("on");
        when(messages.getPlaceholderEnableItemAutobuyer()).thenReturn("&a✔ [Включено]");
        when(messages.getPlaceholderDisableItemAutobuyer()).thenReturn("&c✘ [Выключено]");
        settings = new AutoBuyerSettingsManager(plugin);
        when(plugin.getAutoBuyerSettings()).thenReturn(settings);
        player = mock(Player.class);
        when(player.getUniqueId()).thenReturn(UUID.randomUUID());
        instanceField = EryBuyer.class.getDeclaredField("instance");
        instanceField.setAccessible(true);
        previousInstance = instanceField.get(null);
        instanceField.set(null, plugin);
        serverField = Bukkit.class.getDeclaredField("server");
        serverField.setAccessible(true);
        previousServer = serverField.get(null);
        Server server = mock(Server.class);
        when(server.getPluginManager()).thenReturn(mock(PluginManager.class));
        serverField.set(null, server);
        entry = new Entry("diamond", Material.DIAMOND, null, "Diamond", Collections.emptyList(), 1, 64, 1, 1, 20);
    }

    @After
    public void cleanup() throws Exception {
        settings.close();
        instanceField.set(null, previousInstance);
        serverField.set(null, previousServer);
    }

    @Test
    public void ordinaryItemsResolveEnabledAndDisabledState() throws Exception {
        settings.load(player.getUniqueId()).get(5, TimeUnit.SECONDS);
        assertTrue(Placeholders.apply("%autobuyer_item_status%", player, entry, 1).contains("Включено"));
        settings.setItemEnabled(player.getUniqueId(), Material.DIAMOND, false);
        assertTrue(Placeholders.apply("%autobuyer_item_status%", player, entry, 1).contains("Выключено"));
    }

    @Test
    public void bestItemsResolveStateUsingTheirMaterial() throws Exception {
        settings.load(player.getUniqueId()).get(5, TimeUnit.SECONDS);
        settings.setItemEnabled(player.getUniqueId(), Material.DIAMOND, false);
        BestItem item = new BestItem("DIAMOND", Material.DIAMOND, 1, 64, 2, 1, 1, 20);
        assertTrue(Placeholders.applyBest("%autobuyer_item_status%", player, item, 0).contains("Выключено"));
    }

    @Test
    public void unloadedItemsResolveLoadingState() {
        assertTrue(Placeholders.apply("%autobuyer_item_status%", player, entry, 1).contains("Загрузка"));
    }

    @Test
    public void textWithoutPlaceholderRemainsUnchanged() {
        assertEquals("Price", Placeholders.apply("Price", player, entry, 1));
        verifyNoInteractions(plugin.getAutoBuyerManager());
        verify(messages, never()).getPlaceholderDisableAutobuyer();
    }

    @Test
    public void pricePlaceholdersKeepFormattingWithoutReadingAutobuyerStatus() {
        Locale previous = Locale.getDefault();
        try {
            Locale.setDefault(Locale.US);
            assertEquals("1.00 / 64.00 / 12.50 / 3", Placeholders.apply(
                    "%prince-x1% / %prince-x64% / %prince% / %item_sell%", player, entry, 3, 12.5));
            verifyNoInteractions(plugin.getAutoBuyerManager());
            verify(messages, never()).getPlaceholderDisableAutobuyer();
        } finally {
            Locale.setDefault(previous);
        }
    }
    @Test
    public void buyerPlaceholdersRemainUnresolvedWithoutPlaceholderAPI() {
        assertEquals("%buyer_booster_status%", Placeholders.apply("%buyer_booster_status%", player));
        assertEquals("%buyer_total_points%", Placeholders.apply("%buyer_total_points%", player));
        verifyNoInteractions(categories);
    }

    @Test
    public void temporaryBoosterStatusIsAvailableThroughExpansion() {
        when(categories.getTotalPoints(player.getUniqueId())).thenReturn(123L);
        when(messages.getPlaceholderNoBooster()).thenReturn("&#FF8A80Нет бустера");
        PlaceholderAPIHook expansion = new PlaceholderAPIHook(plugin);
        assertEquals(HexUtils.colorize("&#FF8A80Нет бустера"), expansion.onPlaceholderRequest(player, "booster_status"));
        when(messages.getPlaceholderNoBooster()).thenReturn("&aНет бустера");
        assertEquals("§aНет бустера", expansion.onPlaceholderRequest(player, "booster_status"));
        ShopManager shop = mock(ShopManager.class);
        when(plugin.getShopManager()).thenReturn(shop);
        when(shop.getPurchasedBoosterName(player.getUniqueId())).thenReturn("&cБуст монет ×2");
        assertEquals("§cБуст монет ×2", expansion.onPlaceholderRequest(player, "booster_status"));
        assertEquals("123", expansion.onPlaceholderRequest(player, "total_points"));
    }

    @Test
    public void bestFactorUsesActualPriceAndHandlesZeroBasePrice() {
        BestItem item = new BestItem("DIAMOND", Material.DIAMOND, 100, 180, 129, 1, 1, 20);
        assertEquals("1.29", Placeholders.applyBest("%custom-item-factor%", item, 0).replace(',', '.'));
        BestItem free = new BestItem("DIAMOND", Material.DIAMOND, 0, 180, 129, 1, 1, 20);
        assertEquals("1.00", Placeholders.applyBest("%custom-item-factor%", free, 0).replace(',', '.'));
    }

    @Test
    public void timerRequiresPlaceholderAPIButExpansionProvidesValue() {
        ShopManager shop = mock(ShopManager.class);
        when(plugin.getShopManager()).thenReturn(shop);
        UUID uuid = player.getUniqueId();
        when(shop.getRemainingBoosterSeconds(uuid)).thenReturn(123L);
        assertEquals("%buyer_booster_timer%", Placeholders.apply("%buyer_booster_timer%", player));
        assertEquals("02:03", new PlaceholderAPIHook(plugin).onPlaceholderRequest(player, "booster_timer"));
    }

    @Test
    public void missingItemMessageUsesConfiguredGrammaticalName() {
        Entry carrot = new Entry("carrot", Material.CARROT, null, "&b✦ Морковь", Collections.emptyList(), 40, 2560, 1, 1, 21, "моркови");
        String text = Placeholders.apply("У вас недостаточно %item_name% для продажи!", player, carrot, 64);
        assertEquals("У вас недостаточно моркови для продажи!", text);
    }

    @Test
    public void entryWithoutMessageNameKeepsExistingNameBehavior() {
        assertEquals("Diamond", Placeholders.apply("%item_name%", player, entry, 1));
    }

    @Test
    public void itemStatusUsesMessagesConfigTexts() throws Exception {
        settings.load(player.getUniqueId()).get(5, TimeUnit.SECONDS);
        when(messages.getPlaceholderEnableItemAutobuyer()).thenReturn("&6Разрешено");
        when(messages.getPlaceholderDisableItemAutobuyer()).thenReturn("&4Запрещено");
        assertTrue(Placeholders.apply("%autobuyer_item_status%", player, entry, 1).contains("Разрешено"));
        settings.setItemEnabled(player.getUniqueId(), Material.DIAMOND, false);
        assertTrue(Placeholders.apply("%autobuyer_item_status%", player, entry, 1).contains("Запрещено"));
    }

}
