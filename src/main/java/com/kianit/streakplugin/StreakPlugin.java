package com.kianit.streakplugin;


import com.kianit.streakplugin.commands.StreakCommand;
import com.kianit.streakplugin.database.Database;
import com.kianit.streakplugin.listeners.PlayerListener;
import com.kianit.streakplugin.placeholders.StreakPlaceholderExpansion;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class StreakPlugin extends JavaPlugin {

    private static StreakPlugin instance;
    private Database database;
    private StreakManager streakManager;
    private ScheduledExecutorService scheduler;
    private StreakPlaceholderExpansion placeholderExpansion;



    @Override
    public void onEnable() {
        instance = this;

        this.streakManager = new StreakManager();
        saveDefaultConfig();
        saveResource("messages.yml", false);

        this.database = new Database();

        getCommand("streak").setExecutor(new StreakCommand());
        getServer().getPluginManager().registerEvents(new PlayerListener(), this);


        setupPlaceholderAPI();


        startScheduler();

    }



    private void setupPlaceholderAPI() {
        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
            getLogger().info("Найден PlaceholderAPI, регистрирую плейсхолдеры...");
            this.placeholderExpansion = new StreakPlaceholderExpansion();
            if (placeholderExpansion.register()) {
                getLogger().info("✓ Плейсхолдеры успешно зарегистрированы!");
                getLogger().info("  Доступен: %streak_display%");
            } else {
                getLogger().warning("✗ Не удалось зарегистрировать плейсхолдеры!");
            }
        } else {
            getLogger().warning("PlaceholderAPI не найден! Плейсхолдеры недоступны.");
        }
    }

    private void startScheduler() {
        scheduler = Executors.newSingleThreadScheduledExecutor();
        // Каждую минуту проверяем истечение периодов
        scheduler.scheduleAtFixedRate(() -> {
            streakManager.checkAllPlayersExpiry();
        }, 1, 1, TimeUnit.MINUTES);
    }

    @Override
    public void onDisable() {
        if (scheduler != null) {
            scheduler.shutdown();
        }
        if (database != null) {
            database.close();
        }

        if (placeholderExpansion != null) {
            placeholderExpansion.unregister();
        }
        getLogger().info("Плагин KianitStreak отключен!");
    }

    // ========== ГЕТТЕРЫ ==========

    public static StreakPlugin getInstance() {
        return instance;
    }

    public Database getDatabase() {
        return database;
    }

    public StreakManager getStreakManager() {
        return streakManager;
    }

    public void reload() {
        reloadConfig();
        if (streakManager != null) {
            streakManager.reloadConfig();
        }
        getLogger().info("Конфиг перезагружен");
    }
}