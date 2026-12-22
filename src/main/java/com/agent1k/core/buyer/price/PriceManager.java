package com.agent1k.core.buyer.price;

import com.agent1k.api.price.PriceAPI;
import com.agent1k.api.price.PriceProvider;
import com.agent1k.core.EryBuyer;
import com.agent1k.core.buyer.best.item.BestItem;
import com.agent1k.core.gui.entry.Entry;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

public final class PriceManager implements PriceAPI {
    private final EryBuyer plugin;
    private final CopyOnWriteArrayList<PriceProvider> providers = new CopyOnWriteArrayList<>();
    private final ThreadLocal<Boolean> resolving = new ThreadLocal<>();

    public PriceManager(EryBuyer plugin) {
        this.plugin = plugin;
    }

    @Override
    public double getBasePrice(@NotNull Material material) {
        for (Entry entry : plugin.getBuyerGUI().getBuyableEntries()) {
            if (entry.material == material && entry.priceX1 > 0) return entry.priceX1;
        }
        return 0;
    }

    @Override
    public double getSellPrice(@NotNull Player player, @NotNull Material material) {
        double base = getBasePrice(material);
        if (base <= 0) return 0;
        String category = plugin.getCategoryManager().getResolver().forMaterial(material);
        return unitPrice(player, material, base, category);
    }

    @Override
    public void registerPriceProvider(@NotNull PriceProvider provider) {
        providers.addIfAbsent(Objects.requireNonNull(provider));
    }

    @Override
    public void unregisterPriceProvider(@NotNull PriceProvider provider) {
        providers.remove(provider);
    }

    public void clear() {
        providers.clear();
    }

    public Entry preview(Player player, Entry entry) {
        if (entry.priceX1 <= 0 || providers.isEmpty()) return entry;
        return quote(player, entry, plugin.getCategoryManager().getResolver().forEntry(entry));
    }

    public Entry quote(Player player, Entry entry, String category) {
        double price = unitPrice(player, entry.material, entry.priceX1, category);
        if (price == entry.priceX1 && (providers.isEmpty() || entry.priceX64 == price * 64)) return entry;
        return new Entry(entry.id, entry.material, entry.materialData, entry.name, entry.lore,
                price, price * 64, entry.pointsX1, entry.tokensX1, entry.slot, entry.messageName, entry.customModelData);
    }

    public BestItem preview(Player player, BestItem item) {
        if (providers.isEmpty()) return item;
        return quote(player, item, plugin.getCategoryManager().getResolver().forMaterial(item.getMaterial()));
    }

    public BestItem quote(Player player, BestItem item, String category) {
        double base = item.getDefaultPrice();
        if (base <= 0) return item;
        double price = unitPrice(player, item.getMaterial(), base, category);
        if (price == base) return item;
        double factor = item.getCustomPrice() / base;
        return new BestItem(item.getMaterialName(), item.getMaterial(), price, item.getLimit(),
                price * factor, item.getPointsX1(), item.getTokensX1(), item.getSlot());
    }

    private double unitPrice(Player player, Material material, double base, String category) {
        double multiplier = plugin.getCategoryManager().getMultiplier(player.getUniqueId(), category);
        if (providers.isEmpty() || resolving.get() != null) return base * multiplier;
        resolving.set(true);
        try {
            double price = base;
            for (PriceProvider provider : providers) {
                try {
                    double next = provider.getPrice(player, material, price);
                    if (next > 0 && Double.isFinite(next * multiplier * 64)) price = next;
                } catch (RuntimeException ignored) {
                }
            }
            return price * multiplier;
        } finally {
            resolving.remove();
        }
    }
}
