package com.agent1k.core.buyer.shop;

import com.agent1k.core.EryBuyer;
import com.agent1k.core.buyer.shop.manager.ShopManager;
import com.agent1k.core.config.MessagesConfig;
import com.agent1k.core.db.Database;
import com.agent1k.core.buyer.shop.item.ShopItem;
import com.agent1k.core.buyer.best.manager.BestManager;
import com.agent1k.core.buyer.shop.type.ShopItemType;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.junit.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class BoosterTimerTest {
    private EryBuyer plugin;
    private ShopManager shop;
    private Database database;
    private MessagesConfig messages;
    private final UUID uuid = UUID.randomUUID();
    private final AtomicLong now = new AtomicLong(1000000L);

    @Before
    public void setup() {
        plugin = mock(EryBuyer.class);
        database = mock(Database.class);
        messages = mock(MessagesConfig.class);
        when(plugin.getDataBase()).thenReturn(database);
        when(plugin.getMessagesConfig()).thenReturn(messages);
        shop = new ShopManager(plugin, now::get);
        when(plugin.getShopManager()).thenReturn(shop);
    }

    private ShopItem item(long minutes) {
        return new ShopItem("money", 22, Material.DIAMOND, "Money boost", Collections.emptyList(),
                100, ShopItemType.TEMP_MONEY_BOOST, 2, minutes, Collections.emptyMap());
    }

    @Test
    public void inactiveBoosterShowsZero() {
        assertEquals("00:00", com.agent1k.core.papi.PlaceholderAPIHook.boosterTimer(plugin, uuid));
        assertFalse(shop.hasPurchasedBooster(uuid, "money"));
    }

    @Test
    public void countdownRoundsUpAndExpiresAtDeadline() {
        shop.rememberPurchasedBooster(uuid, item(30));
        assertEquals("30:00", com.agent1k.core.papi.PlaceholderAPIHook.boosterTimer(plugin, uuid));
        now.addAndGet(1001);
        assertEquals("29:59", com.agent1k.core.papi.PlaceholderAPIHook.boosterTimer(plugin, uuid));
        now.set(1000000L + 30 * 60000L - 1);
        assertEquals("00:01", com.agent1k.core.papi.PlaceholderAPIHook.boosterTimer(plugin, uuid));
        now.incrementAndGet();
        assertEquals("00:00", com.agent1k.core.papi.PlaceholderAPIHook.boosterTimer(plugin, uuid));
        assertNull(shop.getPurchasedBoosterName(uuid));
        assertFalse(shop.hasPurchasedBooster(uuid, "money"));
    }

    @Test
    public void longerDurationsKeepTotalMinutes() {
        shop.rememberPurchasedBooster(uuid, item(90));
        assertEquals("90:00", com.agent1k.core.papi.PlaceholderAPIHook.boosterTimer(plugin, uuid));
    }

    @Test
    public void duplicatePurchaseDoesNotChargeOrResetTimer() {
        Player player = mock(Player.class);
        when(player.getUniqueId()).thenReturn(uuid);
        when(database.getTokens(uuid)).thenReturn(1000);
        assertTrue(shop.purchase(player, item(30)));
        now.addAndGet(60000);
        assertFalse(shop.purchase(player, item(30)));
        verify(database, times(1)).addTokens(uuid, -100);
        verify(messages).getMessageErrorBoosterBuy();
        assertEquals("29:00", com.agent1k.core.papi.PlaceholderAPIHook.boosterTimer(plugin, uuid));
        now.addAndGet(29 * 60000L);
        assertTrue(shop.purchase(player, item(30)));
        verify(database, times(2)).addTokens(uuid, -100);
        assertEquals("30:00", com.agent1k.core.papi.PlaceholderAPIHook.boosterTimer(plugin, uuid));
    }

    @Test
    public void insufficientTokensDoNotActivateBooster() {
        Player player = mock(Player.class);
        when(player.getUniqueId()).thenReturn(uuid);
        when(database.getTokens(uuid)).thenReturn(99);

        assertFalse(shop.purchase(player, item(30)));
        verify(database, never()).addTokens(any(), anyInt());
        verify(messages).getMessageNoTokens();
        assertNull(shop.getPurchasedBoosterName(uuid));
    }

    @Test
    public void rotationPurchaseChargesOnceAndUpdatesDemand() {
        Player player = mock(Player.class);
        when(player.getUniqueId()).thenReturn(uuid);
        when(database.getTokens(uuid)).thenReturn(100);
        BestManager best = mock(BestManager.class);
        when(plugin.getBestManager()).thenReturn(best);
        ShopItem rotation = new ShopItem("rotation", 22, Material.CLOCK, "Rotation", Collections.emptyList(),
                100, ShopItemType.RESET_BEST_ROTATION, 0, 0, Collections.emptyMap());

        assertTrue(shop.purchase(player, rotation));
        verify(database).addTokens(uuid, -100);
        verify(best).rotate();
        assertNull(shop.getPurchasedBoosterName(uuid));
    }
}
