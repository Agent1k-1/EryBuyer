package com.agent1k.core.db.mysql.connection;

import com.agent1k.core.EryBuyer;
import com.mysql.cj.jdbc.Driver;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;

public final class MySQLConnection {

    private final EryBuyer plugin;
    private final Logger logger;
    private final String url;
    private final Properties properties = new Properties();
    private final String table;
    private final String autoBuyerTable;

    private Connection connection;

    public MySQLConnection(@NotNull EryBuyer plugin, @NotNull ConfigurationSection section) {
        this.plugin = plugin;
        this.logger = plugin.getLogger();

        String host = section.getString("host");
        int port = section.getInt("port");
        String database = section.getString("database");
        boolean useSsl = section.getBoolean("use-ssl");
        String prefix = section.getString("table-prefix");

        this.url = "jdbc:mysql://" + host + ":" + port + "/" + database
                + "?useSSL=" + useSsl
                + "&allowPublicKeyRetrieval=true"
                + "&useUnicode=true&characterEncoding=utf8"
                + "&serverTimezone=UTC";
        properties.setProperty("user", section.getString("username"));
        properties.setProperty("password", section.getString("password"));

        this.table = prefix + "buyer_players";
        this.autoBuyerTable = prefix + "buyer_autobuyer_items";

        connect();
        if (isConnected()) {
            createTable();
            migrateTokensColumn();
        }
    }

    private void connect() {
        try {
            connection = new Driver().connect(url, properties);
            logger.info("База данных MySQL подключена");
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Ошибка подключения к базе данных MySQL", e);
        }
    }

    public synchronized Connection getConnection() {
        try {
            if (connection == null || connection.isClosed() || !connection.isValid(2)) connect();
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Ошибка проверки соединения с базой данных MySQL", e);
        }
        return connection;
    }

    public boolean isConnected() {
        try {
            return connection != null && !connection.isClosed();
        } catch (SQLException e) {
            return false;
        }
    }

    private void createTable() {
        String create = "CREATE TABLE IF NOT EXISTS " + table + " (" +
                "uuid VARCHAR(36) NOT NULL PRIMARY KEY, " +
                "booster_level INT NOT NULL DEFAULT 0, " +
                "total_points BIGINT NOT NULL DEFAULT 0, " +
                "tokens INT NOT NULL DEFAULT 0) DEFAULT CHARSET=utf8mb4";

        try (Statement st = getConnection().createStatement()) {
            st.executeUpdate(create);
            st.executeUpdate("CREATE TABLE IF NOT EXISTS " + autoBuyerTable + " (uuid VARCHAR(36) NOT NULL, material VARCHAR(64) NOT NULL, enabled INTEGER NOT NULL, PRIMARY KEY(uuid, material))");
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Ошибка создания таблицы базы данных MySQL", e);
        }
    }

    private void migrateTokensColumn() {
        try (Statement st = getConnection().createStatement()) {
            st.executeUpdate("ALTER TABLE " + table + " ADD COLUMN tokens INT NOT NULL DEFAULT 0");
        } catch (SQLException ignored) {
        }
    }

    public void closeConnection() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
                logger.info("Соединение с базой данных MySQL закрыто");
            }
        } catch (SQLException e) {
            logger.log(Level.WARNING, "Ошибка закрытия соединения с базой данных MySQL", e);
        }
    }
    public String getTable() {
        return table;
    }

    public String getAutoBuyerTable() {
        return autoBuyerTable;
    }

}
