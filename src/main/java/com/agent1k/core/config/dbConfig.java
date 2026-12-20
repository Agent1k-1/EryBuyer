package com.agent1k.core.config;

import com.agent1k.core.EryBuyer;
import com.agent1k.core.db.Database;
import com.agent1k.core.db.sqlite.SQLite;
import com.agent1k.core.db.mysql.MySQL;
import com.agent1k.core.db.type.DatabaseType;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.NotNull;

import java.io.File;

public class dbConfig {

    private final Database database;
    private final DatabaseType type;
    private final String fileName;

    public dbConfig(@NotNull EryBuyer plugin) {
        File file = new File(plugin.getDataFolder(), "db.yml");
        if (!file.exists()) plugin.saveResource("db.yml", false);
        YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
        this.type = DatabaseType.fromName(config.getString("database-type.type"));
        if (this.type == DatabaseType.MYSQL) {
            ConfigurationSection section = config.getConfigurationSection("mysql");
            if (section == null) section = config.createSection("mysql");
            this.fileName = section.getString("database");
            this.database = new MySQL(plugin, section);
        } else {
            this.fileName = config.getString("sqlite.file");
            this.database = new SQLite(plugin);
        }
    }

    @NotNull
    public Database getDatabase() {
        return database;
    }

    @NotNull
    public DatabaseType getType() {
        return type;
    }

    @NotNull
    public String getFileName() {
        return fileName;
    }

    public void close() {
        database.closeConnection();
    }
}
