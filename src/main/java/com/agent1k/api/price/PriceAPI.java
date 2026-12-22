package com.agent1k.api.price;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public interface PriceAPI {
    double getBasePrice(@NotNull Material material);

    double getSellPrice(@NotNull Player player, @NotNull Material material);

    void registerPriceProvider(@NotNull PriceProvider provider);

    void unregisterPriceProvider(@NotNull PriceProvider provider);
}
