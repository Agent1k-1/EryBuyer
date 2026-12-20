package com.agent1k.core.action.impl;

import com.agent1k.core.EryBuyer;
import com.agent1k.core.action.Action;
import com.agent1k.core.buyer.shop.ShopGUI;
import com.agent1k.core.buyer.shop.file.ShopFile;
import com.agent1k.core.buyer.shop.item.ShopItem;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.jetbrains.annotations.NotNull;

public final class BuyAction implements Action {

    @Override
    public void execute(@NotNull String actionLine, @NotNull EryBuyer plugin, @NotNull Player player) {
        String id = parseArgument(actionLine);
        if (id.isEmpty()) return;

        ShopGUI gui = plugin.getShopGUI();
        Inventory inventory = gui.getOpenInventory(player);
        if (inventory == null || player.getOpenInventory().getTopInventory() != inventory) return;

        String path = gui.getOpenShopPath(player);
        if (path == null) return;
        ShopFile shop = plugin.getShopManager().getShop(path);
        if (shop == null) return;

        ShopItem item = shop.getItems().get(id);
        if (item != null) plugin.getShopManager().purchase(player, item);
    }
}
