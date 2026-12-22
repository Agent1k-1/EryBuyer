package com.agent1k.api.price;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

@FunctionalInterface
public interface PriceProvider {
    double getPrice(@NotNull Player player, @NotNull Material material, double currentPrice);
}
