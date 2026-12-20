package com.agent1k.core.shop;

import com.agent1k.core.EryBuyer;
import com.agent1k.core.action.ActionType;
import com.agent1k.core.buyer.shop.ShopGUI;
import com.agent1k.core.buyer.shop.manager.ShopManager;
import com.agent1k.core.buyer.shop.file.ShopFile;
import com.agent1k.core.buyer.shop.item.ShopItem;
import com.agent1k.core.buyer.shop.listener.ShopClickListener;
import com.agent1k.core.buyer.shop.type.ShopItemType;
import com.agent1k.core.folia.Scheduler;
import java.util.Collections;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryView;
import org.junit.Before;
import org.junit.Test;

import static org.mockito.Mockito.*;

public class BuyActionTest {
    private EryBuyer plugin;
    private ShopManager manager;
    private ShopGUI gui;
    private Player player;
    private Inventory inventory;
    private InventoryView view;
    private ShopItem item;
    private Scheduler scheduler;

    @Before
    public void setup() {
        plugin = mock(EryBuyer.class);
        manager = mock(ShopManager.class);
        gui = mock(ShopGUI.class);
        player = mock(Player.class);
        inventory = mock(Inventory.class);
        view = mock(InventoryView.class);
        scheduler = mock(Scheduler.class);
        when(plugin.getShopManager()).thenReturn(manager);
        when(plugin.getShopGUI()).thenReturn(gui);
        when(plugin.getScheduler()).thenReturn(scheduler);
        when(player.getOpenInventory()).thenReturn(view);
        when(view.getTopInventory()).thenReturn(inventory);
        when(inventory.getSize()).thenReturn(45);
        when(gui.getOpenInventory(player)).thenReturn(inventory);
        when(gui.getOpenShopPath(player)).thenReturn("shop/shop.yml");
        item = new ShopItem("temp-money-x2", 22, Material.DIAMOND, "Money", Collections.emptyList(),
                100, ShopItemType.TEMP_MONEY_BOOST, 2, 30,
                Collections.singletonMap(ClickType.LEFT, Collections.singletonList("[buy] temp-money-x2")));
        ShopFile shop = new ShopFile("Shop", 45, Collections.singletonMap(item.getId(), item), Collections.emptyList());
        when(manager.getShop("shop/shop.yml")).thenReturn(shop);
        doAnswer(call -> {
            call.getArgument(1, Runnable.class).run();
            return null;
        }).when(scheduler).runForPlayer(eq(player), any(Runnable.class));
    }

    private InventoryClickEvent click(ClickType type) {
        InventoryClickEvent event = mock(InventoryClickEvent.class);
        when(event.getWhoClicked()).thenReturn(player);
        when(event.getView()).thenReturn(view);
        when(event.getRawSlot()).thenReturn(22);
        when(event.getClick()).thenReturn(type);
        return event;
    }

    @Test
    public void configuredBuyClickPurchasesOnce() {
        InventoryClickEvent event = click(ClickType.LEFT);
        new ShopClickListener(plugin).onClick(event);
        verify(event).setCancelled(true);
        verify(manager).purchase(player, item);
    }

    @Test
    public void clickWithoutBuyDoesNotPurchase() {
        new ShopClickListener(plugin).onClick(click(ClickType.RIGHT));
        verify(manager, never()).purchase(any(), any());
        verifyNoInteractions(scheduler);
    }

    @Test
    public void unknownItemDoesNotPurchase() {
        ActionType.dispatch(plugin, player, "[buy] missing");
        verify(manager, never()).purchase(any(), any());
    }

    @Test
    public void buyOutsideTrackedShopDoesNotPurchase() {
        when(view.getTopInventory()).thenReturn(mock(Inventory.class));
        ActionType.dispatch(plugin, player, "[buy] temp-money-x2");
        verify(manager, never()).purchase(any(), any());
    }

    @Test
    public void closingShopBeforeScheduledClickPreventsPurchase() {
        doAnswer(call -> {
            when(gui.getOpenInventory(player)).thenReturn(null);
            call.getArgument(1, Runnable.class).run();
            return null;
        }).when(scheduler).runForPlayer(eq(player), any(Runnable.class));
        new ShopClickListener(plugin).onClick(click(ClickType.LEFT));
        verify(manager, never()).purchase(any(), any());
    }
}
