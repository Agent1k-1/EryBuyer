package com.agent1k.core.db;

import com.agent1k.core.buyer.boosters.PlayerBooster;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.jetbrains.annotations.NotNull;

public interface Database {

    boolean isConnected();

    Map<String, Boolean> loadAutoBuyerSettings(UUID uuid);

    void saveAutoBuyerSetting(UUID uuid, String material, boolean enabled);

    int getSoldAmount(@NotNull UUID uuid, @NotNull String material);

    void addSoldAmount(@NotNull UUID uuid, @NotNull String material, int amount);

    void resetAllLimits();

    void resetLimitsForMaterial(@NotNull String material);

    @NotNull
    PlayerBooster getPlayerData(@NotNull UUID uuid);

    void save(@NotNull PlayerBooster booster);

    void evictPlayer(@NotNull UUID uuid);

    @NotNull
    List<Map.Entry<String, Long>> getTopPoints();

    void refreshTopPointsCache();

    int getTokens(@NotNull UUID uuid);

    void addTokens(@NotNull UUID uuid, int amount);

    void closeConnection();
}
