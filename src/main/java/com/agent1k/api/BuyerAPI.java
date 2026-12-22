package com.agent1k.api;

import org.bukkit.Material;

import java.util.concurrent.CompletableFuture;

import com.agent1k.api.addon.Addon;
import com.agent1k.api.price.PriceAPI;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface BuyerAPI extends PriceAPI {

    int getBoosterLevel(@NotNull UUID uuid);

    long getPoints(@NotNull UUID uuid);

    void addPoints(@NotNull Player player, long amount);

    void addPoints(@NotNull Player player, @NotNull String categoryId, long amount);

    double getMoneyMultiplier(@NotNull UUID uuid);

    double getBoosterMultiplier(@NotNull UUID uuid);

    boolean isAutobuyerEnabled(@NotNull Player player);

    void toggleAutobuyer(@NotNull Player player);

    CompletableFuture<Void> loadAutobuyerSettings(@NotNull UUID uuid);

    boolean isAutobuyerSettingsLoaded(@NotNull UUID uuid);

    boolean isAutobuyerItemEnabled(@NotNull UUID uuid, @NotNull Material material);

    void setAutobuyerItemEnabled(@NotNull Player player, @NotNull Material material, boolean enabled);

    void openAutobuyerMenu(@NotNull Player player);

    @NotNull
    List<Map.Entry<String, Long>> getTopPoints();

    void registerAddon(@NotNull Addon addon);

    void unregisterAddon(@NotNull String name);

    @NotNull
    Collection<Addon> getAddons();
}
