package com.agent1k.core.db.sqlite.connection;

import com.agent1k.core.EryBuyer;
import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.jetbrains.annotations.NotNull;
import org.sqlite.SQLiteConfig;

public final class SQLiteConnection {

    private static final String DB_FILE = "playerdata.db";
    private static final String TABLE = "buyer_players";

    private final EryBuyer plugin;
    private final Logger logger;
    private final File dbFile;

    private Connection connection;

    public SQLiteConnection(@NotNull EryBuyer plugin) {
        this(plugin, DB_FILE);
    }

    public SQLiteConnection(@NotNull EryBuyer plugin, @NotNull String fileName) {
        this.plugin = plugin;
        this.logger = plugin.getLogger();
        File folder = plugin.getDataFolder();
        if (!folder.exists()) folder.mkdirs();
        this.dbFile = new File(folder, fileName);

        connect();
        if (isConnected()) {
            createTable();
            migrateTokensColumn();
        }
    }

    private void connect() {
        try {
            SQLiteConfig config = new SQLiteConfig();
            config.setJournalMode(SQLiteConfig.JournalMode.DELETE);
            config.setSynchronous(SQLiteConfig.SynchronousMode.NORMAL);

            connection = DriverManager.getConnection("jdbc:sqlite:" + dbFile.getAbsolutePath(), config.toProperties());
            logger.info("База данных SQLite подключена: " + dbFile.getName());
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Ошибка подключения к базе данных", e);
        }
    }

    public synchronized Connection getConnection() {
        try {
            if (connection == null || connection.isClosed()) connect();
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Ошибка проверки соединения с базой данных", e);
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
        String create = "CREATE TABLE IF NOT EXISTS " + TABLE + " (" +
                "uuid TEXT PRIMARY KEY NOT NULL, " +
                "booster_level INTEGER NOT NULL DEFAULT 0, " +
                "total_points INTEGER NOT NULL DEFAULT 0, " +
                "tokens INTEGER NOT NULL DEFAULT 0)";

        try (Statement st = getConnection().createStatement()) {
            st.executeUpdate(create);
            st.executeUpdate("CREATE TABLE IF NOT EXISTS " + "buyer_autobuyer_items" + " (uuid VARCHAR(36) NOT NULL, material VARCHAR(64) NOT NULL, enabled INTEGER NOT NULL, PRIMARY KEY(uuid, material))");
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Ошибка создания таблицы базы данных", e);
        }
    }

    private void migrateTokensColumn() {
        try (Statement st = getConnection().createStatement()) {
            st.executeUpdate("ALTER TABLE " + TABLE + " ADD COLUMN tokens INTEGER NOT NULL DEFAULT 0");
        } catch (SQLException ignored) {
        }
    }

    public void closeConnection() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
                logger.info("Соединение с базой данных закрыто");
            }
        } catch (SQLException e) {
            logger.log(Level.WARNING, "Ошибка закрытия соединения с базой данных", e);
        }
    }
}
