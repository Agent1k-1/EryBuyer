package com.agent1k.core.listeners;

import com.agent1k.core.EryBuyer;
import com.agent1k.core.action.ActionType;
import com.agent1k.core.gui.entry.Entry;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.jetbrains.annotations.NotNull;

public class InventoryListener implements Listener {

    private final EryBuyer plugin;

    public InventoryListener(@NotNull EryBuyer plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onInventoryClick(@NotNull InventoryClickEvent e) {
        String menuId = plugin.getBuyerGUI().getMenuId(e.getView().getTopInventory());
        if (menuId == null) return;
        e.setCancelled(true);

        int slot = e.getRawSlot();
        if (slot < 0 || slot >= e.getView().getTopInventory().getSize()) return;
        if (!(e.getWhoClicked() instanceof Player)) return;
        Player p = (Player) e.getWhoClicked();

        if (e.getClick() == org.bukkit.event.inventory.ClickType.DROP) {
            toggleAutoBuyer(p, menuId, slot);
            return;
        }
        ActionType.dispatchAll(plugin, p,
                plugin.getBuyerGUI().getActions(menuId, slot, e.getClick()), menuId, slot);
    }

    private void toggleAutoBuyer(Player p, String menuId, int slot) {
        if (plugin.getBestManager() != null && plugin.getBestManager().isBestMenu(menuId)) return;
        Entry entry = plugin.getBuyerGUI().getEntry(menuId, slot);
        if (entry == null || entry.priceX1 <= 0 || !p.hasPermission("erybuyer.autobuyer")) return;
        plugin.getAutoBuyerSettings().runForPlayer(p, () -> {
            plugin.getAutoBuyerSettings().setItemEnabled(p.getUniqueId(), entry.material,
                    !plugin.getAutoBuyerSettings().isItemEnabled(p.getUniqueId(), entry.material));
            plugin.getAutoBuyerManager().markDirty(p);
            plugin.getBuyerGUI().refreshOpenInventory(p);
        });
    }

    @EventHandler
    public void onInventoryDrag(org.bukkit.event.inventory.InventoryDragEvent event) {
        if (plugin.getBuyerGUI().getMenuId(event.getView().getTopInventory()) != null) event.setCancelled(true);
    }

}
