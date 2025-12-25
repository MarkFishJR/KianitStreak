package com.kianit.streakplugin.database;

import com.kianit.streakplugin.StreakPlugin;

import java.io.File;
import java.io.IOException;
import java.sql.*;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class Database {
    private Connection connection;
    private final StreakPlugin plugin;

    public Database() {
        this.plugin = StreakPlugin.getInstance();
        connect();
        createTable();
    }

    private void connect() {
        try {
            File dataFolder = plugin.getDataFolder();
            if (!dataFolder.exists()) {
                dataFolder.mkdirs();
            }

            File databaseFile = new File(dataFolder, "streaks.db");
            if (!databaseFile.exists()) {
                databaseFile.createNewFile();
            }

            String url = "jdbc:sqlite:" + databaseFile.getAbsolutePath();
            connection = DriverManager.getConnection(url);

            try (Statement stmt = connection.createStatement()) {
                stmt.execute("PRAGMA journal_mode = WAL");
                stmt.execute("PRAGMA synchronous = NORMAL");
                stmt.execute("PRAGMA cache_size = 10000");
            }

        } catch (SQLException | IOException e) {
            plugin.getLogger().severe("Ошибка подключения к базе данных: " + e.getMessage());
        }
    }

    private void createTable() {
        String sql = "CREATE TABLE IF NOT EXISTS player_streaks (" +
                "uuid TEXT PRIMARY KEY, " +
                "streak_days INTEGER DEFAULT 0, " +
                "last_update_time INTEGER, " +
                "today_play_time INTEGER DEFAULT 0, " +
                "today_completed BOOLEAN DEFAULT FALSE)";

        try (Statement stmt = connection.createStatement()) {
            stmt.execute(sql);
        } catch (SQLException e) {
            plugin.getLogger().severe("Ошибка создания таблицы: " + e.getMessage());
        }
    }

    public CompletableFuture<StreakData> getPlayerData(UUID uuid) {
        return CompletableFuture.supplyAsync(() -> {
            String sql = "SELECT * FROM player_streaks WHERE uuid = ?";
            try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
                pstmt.setString(1, uuid.toString());
                ResultSet rs = pstmt.executeQuery();

                if (rs.next()) {
                    return new StreakData(
                            uuid,
                            rs.getInt("streak_days"),
                            rs.getLong("last_update_time"),
                            rs.getLong("today_play_time"),
                            rs.getBoolean("today_completed")
                    );
                } else {
                    StreakData newData = new StreakData(uuid, 0, System.currentTimeMillis(), 0, false);
                    savePlayerData(newData);
                    return newData;
                }
            } catch (SQLException e) {
                plugin.getLogger().severe("Ошибка получения данных: " + e.getMessage());
                return new StreakData(uuid, 0, System.currentTimeMillis(), 0, false);
            }
        });
    }

    public void savePlayerData(StreakData data) {
        CompletableFuture.runAsync(() -> {
            String sql = "INSERT OR REPLACE INTO player_streaks (uuid, streak_days, last_update_time, today_play_time, today_completed) " +
                    "VALUES (?, ?, ?, ?, ?)";
            try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
                pstmt.setString(1, data.getPlayerUUID().toString());
                pstmt.setInt(2, data.getStreakDays());
                pstmt.setLong(3, data.getLastUpdateTime());
                pstmt.setLong(4, data.getTodayPlayTime());
                pstmt.setBoolean(5, data.isTodayCompleted());
                pstmt.executeUpdate();
            } catch (SQLException e) {
                plugin.getLogger().severe("Ошибка сохранения данных: " + e.getMessage());
            }
        });
    }

    public void close() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Ошибка закрытия базы данных: " + e.getMessage());
        }
    }
}