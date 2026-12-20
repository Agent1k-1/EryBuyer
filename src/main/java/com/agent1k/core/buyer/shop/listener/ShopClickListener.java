package com.agent1k.core.buyer.shop.listener;

import com.agent1k.core.EryBuyer;
import com.agent1k.core.action.ActionType;
import com.agent1k.core.buyer.shop.file.ShopFile;
import com.agent1k.core.buyer.shop.item.ShopItem;
import com.agent1k.core.gui.click.ClickActions;
import java.util.List;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class ShopClickListener implements Listener {

    private final EryBuyer plugin;

    public ShopClickListener(@NotNull EryBuyer plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onClick(@NotNull InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player)) return;
        Player player = (Player) e.getWhoClicked();

        Inventory tracked = plugin.getShopGUI().getOpenInventory(player);
        if (tracked == null || e.getView().getTopInventory() != tracked) return;

        int slot = e.getRawSlot();
        if (slot < 0) return;

        e.setCancelled(true);
        if (slot >= tracked.getSize()) return;

        String path = plugin.getShopGUI().getOpenShopPath(player);
        if (path == null) return;

        ShopFile shop = plugin.getShopManager().getShop(path);
        if (shop == null) return;

        ShopItem item = findBySlot(shop, slot);
        if (item == null) return;

        if (ClickActions.getKey(e.getClick()) == null) return;
        List<String> actions = item.getClickActions(e.getClick());
        if (actions.isEmpty()) return;
        plugin.getScheduler().runForPlayer(player, () -> {
            if (plugin.getShopGUI().getOpenInventory(player) != tracked
                    || player.getOpenInventory().getTopInventory() != tracked) return;
            ActionType.dispatchAll(plugin, player, actions);
        });
    }

    @EventHandler
    public void onClose(@NotNull InventoryCloseEvent e) {
        if (!(e.getPlayer() instanceof Player)) return;
        Player player = (Player) e.getPlayer();

        Inventory tracked = plugin.getShopGUI().getOpenInventory(player);
        if (tracked != null && tracked.equals(e.getInventory())) {
            plugin.getShopGUI().forget(player);
        }
    }

    @EventHandler
    public void onDrag(org.bukkit.event.inventory.InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) return;
        Inventory tracked = plugin.getShopGUI().getOpenInventory((Player) event.getWhoClicked());
        if (tracked != null && event.getView().getTopInventory() == tracked) event.setCancelled(true);
    }

    @Nullable
    private ShopItem findBySlot(@NotNull ShopFile shop, int slot) {
        for (ShopItem item : shop.getItems().values()) {
            if (item.getSlot() == slot) return item;
        }
        return null;
    }

}
