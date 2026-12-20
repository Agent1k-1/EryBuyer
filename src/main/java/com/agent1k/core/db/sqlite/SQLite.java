package com.agent1k.core.db.sqlite;

import com.agent1k.core.db.sqlite.connection.SQLiteConnection;
import com.agent1k.core.db.sqlite.repository.AutoBuyerSettingsRepository;
import com.agent1k.core.db.sqlite.repository.CategoryProgressRepository;
import com.agent1k.core.db.sqlite.repository.TokenRepository;

import com.agent1k.core.db.Database;
import com.agent1k.core.EryBuyer;
import com.agent1k.core.buyer.category.progress.PlayerCategoryProgress;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.jetbrains.annotations.NotNull;

public class SQLite implements Database {

    private final SQLiteConnection connection;
    private final CategoryProgressRepository categories;
    private final TokenRepository tokens;
    private final AutoBuyerSettingsRepository settings;

    public SQLite(@NotNull EryBuyer plugin) {
        this(plugin, "playerdata.db");
    }

    public SQLite(@NotNull EryBuyer plugin, @NotNull String fileName) {
        connection = new SQLiteConnection(plugin, fileName);
        categories = new CategoryProgressRepository(plugin, connection);
        tokens = new TokenRepository(plugin, connection);
        settings = new AutoBuyerSettingsRepository(plugin, connection);
    }

    @Override
    public boolean isConnected() {
        return connection.isConnected() && categories.isReady();
    }

    @Override
    public Map<String, Long> loadCategoryPoints(@NotNull UUID uuid) {
        return categories.load(uuid);
    }

    @Override
    public boolean saveCategoryProgress(@NotNull PlayerCategoryProgress progress) {
        return categories.save(progress);
    }

    @Override
    public List<Map.Entry<String, Long>> getTopPoints() {
        return categories.getTopPoints();
    }

    @Override
    public void refreshTopPointsCache() {
        categories.refreshTopPointsCache();
    }

    @Override
    public int getTokens(@NotNull UUID uuid) {
        return tokens.getTokens(uuid);
    }

    @Override
    public void addTokens(@NotNull UUID uuid, int amount) {
        tokens.addTokens(uuid, amount);
    }

    @Override
    public Map<String, Boolean> loadAutoBuyerSettings(UUID uuid) {
        return settings.loadAutoBuyerSettings(uuid);
    }

    @Override
    public void saveAutoBuyerSetting(UUID uuid, String material, boolean enabled) {
        settings.saveAutoBuyerSetting(uuid, material, enabled);
    }

    @Override
    public void closeConnection() {
        connection.closeConnection();
    }
}
