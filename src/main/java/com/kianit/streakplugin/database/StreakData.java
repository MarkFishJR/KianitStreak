package com.kianit.streakplugin.database;

import java.util.UUID;

public class StreakData {
    private final UUID playerUUID;
    private int streakDays;
    private long lastUpdateTime;
    private long todayPlayTime;
    private boolean todayCompleted;

    public StreakData(UUID playerUUID, int streakDays, long lastUpdateTime, long todayPlayTime, boolean todayCompleted) {
        this.playerUUID = playerUUID;
        this.streakDays = streakDays;
        this.lastUpdateTime = lastUpdateTime;
        this.todayPlayTime = todayPlayTime;
        this.todayCompleted = todayCompleted;
    }

    public UUID getPlayerUUID() { return playerUUID; }
    public int getStreakDays() { return streakDays; }
    public void setStreakDays(int streakDays) { this.streakDays = streakDays; }
    public long getLastUpdateTime() { return lastUpdateTime; }
    public void setLastUpdateTime(long lastUpdateTime) { this.lastUpdateTime = lastUpdateTime; }
    public long getTodayPlayTime() { return todayPlayTime; }
    public void setTodayPlayTime(long todayPlayTime) { this.todayPlayTime = todayPlayTime; }
    public boolean isTodayCompleted() { return todayCompleted; }
    public void setTodayCompleted(boolean todayCompleted) { this.todayCompleted = todayCompleted; }

    public void addPlayTime(long seconds) {
        this.todayPlayTime += seconds;
    }

    public void resetToday() {
        this.todayPlayTime = 0;
        this.todayCompleted = false;
    }
}