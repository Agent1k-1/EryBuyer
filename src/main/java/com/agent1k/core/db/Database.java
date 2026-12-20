package com.agent1k.core.db;

import com.agent1k.core.buyer.category.progress.PlayerCategoryProgress;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public interface Database {

    boolean isConnected();

    Map<String, Boolean> loadAutoBuyerSettings(UUID uuid);

    void saveAutoBuyerSetting(UUID uuid, String material, boolean enabled);

    @Nullable
    Map<String, Long> loadCategoryPoints(@NotNull UUID uuid);

    boolean saveCategoryProgress(@NotNull PlayerCategoryProgress progress);

    @NotNull
    List<Map.Entry<String, Long>> getTopPoints();

    void refreshTopPointsCache();

    int getTokens(@NotNull UUID uuid);

    void addTokens(@NotNull UUID uuid, int amount);

    void closeConnection();
}
