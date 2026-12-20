package com.agent1k.core.db.mysql.repository;

import com.agent1k.core.db.mysql.connection.MySQLConnection;

import com.agent1k.core.EryBuyer;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.jetbrains.annotations.NotNull;

public final class TokenRepository {

    private final EryBuyer plugin;
    private final Logger logger;
    private final MySQLConnection storage;
    private final String table;
    private final Map<UUID, Integer> tokensCache = new ConcurrentHashMap<>();

    public TokenRepository(EryBuyer plugin, MySQLConnection storage) {
        this.plugin = plugin;
        this.logger = plugin.getLogger();
        this.storage = storage;
        this.table = storage.getTable();
    }

    public int getTokens(@NotNull UUID uuid) {
        Integer cached = tokensCache.get(uuid);
        if (cached != null) return cached;
        if (!storage.isConnected()) {
            tokensCache.put(uuid, 0);
            return 0;
        }

        String sql = "SELECT tokens FROM " + table + " WHERE uuid = ?";
        try (PreparedStatement st = storage.getConnection().prepareStatement(sql)) {
            st.setString(1, uuid.toString());
            try (ResultSet rs = st.executeQuery()) {
                if (rs.next()) {
                    int value = rs.getInt("tokens");
                    tokensCache.put(uuid, value);
                    return value;
                }
            }
        } catch (SQLException e) {
            logger.log(Level.WARNING, "Ошибка загрузки жетонов " + uuid, e);
        }
        tokensCache.put(uuid, 0);
        return 0;
    }

    public void addTokens(@NotNull UUID uuid, int amount) {
        int updated = Math.max(0, getTokens(uuid) + amount);
        tokensCache.put(uuid, updated);

        plugin.getScheduler().runAsync(() -> writeTokens(uuid, updated));
    }

    private void writeTokens(@NotNull UUID uuid, int value) {
        if (!storage.isConnected()) return;

        String sql = "INSERT INTO " + table + " (uuid, tokens) VALUES (?, ?) " +
                "ON DUPLICATE KEY UPDATE tokens = VALUES(tokens)";
        try (PreparedStatement st = storage.getConnection().prepareStatement(sql)) {
            st.setString(1, uuid.toString());
            st.setInt(2, value);
            st.executeUpdate();
        } catch (SQLException e) {
            logger.log(Level.WARNING, "Ошибка сохранения жетонов " + uuid, e);
        }
    }
}
