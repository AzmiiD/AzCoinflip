package io.github.AzmiiD.azCoinflip.managers;

import io.github.AzmiiD.azCoinflip.AzCoinflip;
import io.github.AzmiiD.azCoinflip.models.PlayerStats;
import org.bukkit.Bukkit;

import java.io.File;
import java.sql.*;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Manages database connections and player statistics
 */
public class DatabaseManager {

    private final AzCoinflip plugin;
    private Connection connection;
    private final Map<UUID, PlayerStats> statsCache = new HashMap<>();

    public DatabaseManager(AzCoinflip plugin) {
        this.plugin = plugin;
    }

    public void initialize() {
        String type = plugin.getConfigManager().getConfig().getString("database.type", "sqlite");

        try {
            if (type.equalsIgnoreCase("mysql")) {
                connectMySQL();
            } else {
                connectSQLite();
            }
            createTables();
            plugin.getLogger().info("Database connected successfully!");
        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to connect to database: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void connectSQLite() throws SQLException {
        File dataFolder = plugin.getDataFolder();
        if (!dataFolder.exists()) {
            dataFolder.mkdirs();
        }

        String url = "jdbc:sqlite:" + dataFolder.getAbsolutePath() + "/data.db";
        connection = DriverManager.getConnection(url);
    }

    private void connectMySQL() throws SQLException {
        String host = plugin.getConfigManager().getConfig().getString("database.mysql.host");
        int port = plugin.getConfigManager().getConfig().getInt("database.mysql.port");
        String database = plugin.getConfigManager().getConfig().getString("database.mysql.database");
        String username = plugin.getConfigManager().getConfig().getString("database.mysql.username");
        String password = plugin.getConfigManager().getConfig().getString("database.mysql.password");

        String url = "jdbc:mysql://" + host + ":" + port + "/" + database + "?autoReconnect=true&useSSL=false";
        connection = DriverManager.getConnection(url, username, password);
    }

    private void createTables() throws SQLException {
        String sql = "CREATE TABLE IF NOT EXISTS player_stats (" +
                "uuid VARCHAR(36) PRIMARY KEY," +
                "name VARCHAR(16)," +
                "wins INT DEFAULT 0," +
                "losses INT DEFAULT 0," +
                "total_won DOUBLE DEFAULT 0," +
                "total_lost DOUBLE DEFAULT 0" +
                ")";

        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate(sql);
        }
    }

    public void loadPlayerStats(UUID uuid, String name) {
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                String sql = "SELECT * FROM player_stats WHERE uuid = ?";
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    statement.setString(1, uuid.toString());
                    ResultSet rs = statement.executeQuery();

                    if (rs.next()) {
                        PlayerStats stats = new PlayerStats(
                                uuid,
                                name,
                                rs.getInt("wins"),
                                rs.getInt("losses"),
                                rs.getDouble("total_won"),
                                rs.getDouble("total_lost")
                        );
                        statsCache.put(uuid, stats);
                    } else {
                        PlayerStats stats = new PlayerStats(uuid, name, 0, 0, 0, 0);
                        statsCache.put(uuid, stats);
                        createPlayerStats(stats);
                    }
                }
            } catch (SQLException e) {
                plugin.getLogger().severe("Failed to load player stats: " + e.getMessage());
            }
        });
    }

    private void createPlayerStats(PlayerStats stats) {
        try {
            String sql = "INSERT INTO player_stats (uuid, name, wins, losses, total_won, total_lost) VALUES (?, ?, ?, ?, ?, ?)";
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, stats.getUuid().toString());
                statement.setString(2, stats.getName());
                statement.setInt(3, 0);
                statement.setInt(4, 0);
                statement.setDouble(5, 0);
                statement.setDouble(6, 0);
                statement.executeUpdate();
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to create player stats: " + e.getMessage());
        }
    }

    public void savePlayerStats(PlayerStats stats) {
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                String sql = "UPDATE player_stats SET name = ?, wins = ?, losses = ?, total_won = ?, total_lost = ? WHERE uuid = ?";
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    statement.setString(1, stats.getName());
                    statement.setInt(2, stats.getWins());
                    statement.setInt(3, stats.getLosses());
                    statement.setDouble(4, stats.getTotalWon());
                    statement.setDouble(5, stats.getTotalLost());
                    statement.setString(6, stats.getUuid().toString());
                    statement.executeUpdate();
                }
            } catch (SQLException e) {
                plugin.getLogger().severe("Failed to save player stats: " + e.getMessage());
            }
        });
    }

    public PlayerStats getStats(UUID uuid) {
        return statsCache.getOrDefault(uuid, new PlayerStats(uuid, "Unknown", 0, 0, 0, 0));
    }

    public void close() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to close database connection: " + e.getMessage());
        }
    }
}

