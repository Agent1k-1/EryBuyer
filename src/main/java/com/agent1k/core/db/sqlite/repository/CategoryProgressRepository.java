package com.agent1k.core.db.sqlite.repository;

import com.agent1k.core.EryBuyer;
import com.agent1k.core.buyer.category.progress.PlayerCategoryProgress;
import com.agent1k.core.db.sqlite.connection.SQLiteConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;

public final class CategoryProgressRepository {
    private final SQLiteConnection storage;
    private final Logger logger;
    private final String table;
    private final boolean ready;
    private volatile List<Map.Entry<String, Long>> top = Collections.emptyList();

    public CategoryProgressRepository(EryBuyer plugin, SQLiteConnection storage) {
        this.storage = storage;
        logger = plugin.getLogger();
        table = "buyer_category_progress";
        ready = createTable();
        if (ready) refreshTopPointsCache();
    }

    private boolean createTable() {
        synchronized (storage) {
            Connection connection = storage.getConnection();
            if (connection == null) return false;
            try (Statement statement = connection.createStatement()) {
                statement.executeUpdate("CREATE TABLE IF NOT EXISTS " + table
                        + " (uuid TEXT NOT NULL, category VARCHAR(64) NOT NULL, points BIGINT NOT NULL, PRIMARY KEY(uuid, category))");
                return true;
            } catch (SQLException error) {
                report("создать таблицу", error);
                return false;
            }
        }
    }

    public boolean isReady() { return ready; }

    public Map<String, Long> load(UUID uuid) {
        synchronized (storage) {
            Connection connection = storage.getConnection();
            if (connection == null || !ready) return null;
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT category, points FROM " + table + " WHERE uuid = ?")) {
                statement.setString(1, uuid.toString());
                Map<String, Long> result = new HashMap<>();
                try (ResultSet rows = statement.executeQuery()) {
                    while (rows.next()) result.put(rows.getString("category"), rows.getLong("points"));
                }
                return result;
            } catch (SQLException error) {
                report("загрузить прогресс " + uuid, error);
                return null;
            }
        }
    }

    public boolean save(PlayerCategoryProgress progress) {
        synchronized (storage) {
            Connection connection = storage.getConnection();
            if (connection == null || !ready) return false;
            try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO " + table + " (uuid, category, points) VALUES (?, ?, ?) ON CONFLICT(uuid, category) DO UPDATE SET points = excluded.points")) {
                statement.setString(1, progress.getUuid().toString());
                statement.setString(2, progress.getCategoryId());
                statement.setLong(3, progress.getPoints());
                statement.executeUpdate();
                return true;
            } catch (SQLException error) {
                report("сохранить прогресс " + progress.getUuid(), error);
                return false;
            }
        }
    }

    public List<Map.Entry<String, Long>> getTopPoints() { return top; }

    public void refreshTopPointsCache() {
        synchronized (storage) {
            Connection connection = storage.getConnection();
            if (connection == null || !ready) return;
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT uuid, SUM(points) AS total FROM " + table
                            + " GROUP BY uuid HAVING SUM(points) > 0 ORDER BY total DESC LIMIT 100");
                 ResultSet rows = statement.executeQuery()) {
                List<Map.Entry<String, Long>> result = new ArrayList<>();
                while (rows.next()) result.add(new AbstractMap.SimpleImmutableEntry<>(rows.getString("uuid"), rows.getLong("total")));
                top = List.copyOf(result);
            } catch (SQLException error) {
                report("обновить топ", error);
            }
        }
    }

    private void report(String operation, SQLException error) {
        logger.severe("Категории: не удалось " + operation + ": " + error.getMessage());
    }
}
