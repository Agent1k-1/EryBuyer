package com.agent1k.core.db.mysql.repository;

import com.agent1k.core.db.mysql.connection.MySQLConnection;

import com.agent1k.core.EryBuyer;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Map;
import java.util.UUID;

public final class AutoBuyerSettingsRepository {

    private final MySQLConnection storage;
    private final String autoBuyerTable;

    public AutoBuyerSettingsRepository(EryBuyer plugin, MySQLConnection storage) {
        this.storage = storage;
        this.autoBuyerTable = storage.getAutoBuyerTable();
    }

    public synchronized Map<String, Boolean> loadAutoBuyerSettings(UUID uuid) {
        Map<String, Boolean> result = new java.util.HashMap<>();
        String sql = "SELECT material, enabled FROM " + autoBuyerTable + " WHERE uuid = ?";
        try (PreparedStatement statement = storage.getConnection().prepareStatement(sql)) {
            statement.setString(1, uuid.toString());
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) result.put(rows.getString("material"), rows.getBoolean("enabled"));
            }
            return result;
        } catch (SQLException e) {
            throw new IllegalStateException("Не удалось загрузить настройки автоскупщика: " + uuid, e);
        }
    }

    public synchronized void saveAutoBuyerSetting(UUID uuid, String material, boolean enabled) {
        String sql = "INSERT INTO " + autoBuyerTable + " (uuid, material, enabled) VALUES (?, ?, ?) ON DUPLICATE KEY UPDATE enabled = VALUES(enabled)";
        try (PreparedStatement statement = storage.getConnection().prepareStatement(sql)) {
            statement.setString(1, uuid.toString());
            statement.setString(2, material);
            statement.setBoolean(3, enabled);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Не удалось сохранить настройки автоскупщика: " + uuid, e);
        }
    }
}
