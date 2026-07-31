package com.kianit.streakplugin;

import com.kianit.streakplugin.database.StreakData;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

import java.lang.reflect.InvocationTargetException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class StreakManager {


    private final StreakPlugin plugin;
    private final Map<UUID, StreakData> cache = new HashMap<>();


    private boolean enabled;
    private int requiredDays;
    private int requiredTime;
    private int yellowPeriod;
    private int grayPeriod;
    private int totalResetTime;

    private String displayFormat;
    private String symbol;
    private String activeColor;
    private String inactiveColor;

    public StreakManager() {
        this.plugin = StreakPlugin.getInstance();
        loadConfig();

    }


    public void loadConfig() {
        FileConfiguration config = plugin.getConfig();

        enabled = config.getBoolean("enabled", true);
        requiredDays = config.getInt("streak.required-days", 2);
        requiredTime = config.getInt("streak.required-time",  1800);
        yellowPeriod = config.getInt("periods.yellow-period", 79200);
        grayPeriod = config.getInt("periods.gray-period", 14400);
        totalResetTime = yellowPeriod + grayPeriod;

        displayFormat = config.getString("display.format", "{symbol}{days}д&r ");
        symbol = ChatColor.translateAlternateColorCodes('&',
                config.getString("display.symbol", "🔥"));
        activeColor = ChatColor.translateAlternateColorCodes('&',
                config.getString("display.colors.active", "&6"));
        inactiveColor = ChatColor.translateAlternateColorCodes('&',
                config.getString("display.colors.inactive", "&7"));
    }

    public void reloadConfig() {
        loadConfig();
    }

    public CompletableFuture<StreakData> getPlayerData(UUID uuid) {
        if (cache.containsKey(uuid)) {
            return CompletableFuture.completedFuture(cache.get(uuid));
        }

        return plugin.getDatabase().getPlayerData(uuid).thenApply(data -> {
            cache.put(uuid, data);
            return data;
        });
    }

    public void savePlayerData(StreakData data) {
        cache.put(data.getPlayerUUID(), data);
        plugin.getDatabase().savePlayerData(data);
    }

    public String getStreakDisplay(UUID uuid) {
        if (!enabled) return "";

        Player player = Bukkit.getPlayer(uuid);
        if (player == null || !player.isOnline()) return "";

        StreakData data = cache.get(uuid);
        if (data == null || data.getStreakDays() < requiredDays) {
            return "";
        }

        long currentTime = System.currentTimeMillis() / 1000;
        long lastUpdate = data.getLastUpdateTime() / 1000;
        long timeDiff = currentTime - lastUpdate;

        String color;
        if (data.isTodayCompleted()) {
            color = activeColor;
        } else if (timeDiff <= yellowPeriod) {
            color = activeColor;
        } else if (timeDiff <= totalResetTime) {
            color = inactiveColor;
        } else {
            return "";
        }

        // Форматируем
        String display = displayFormat
                .replace("{symbol}", symbol)
                .replace("{days}", String.valueOf(data.getStreakDays()));

        return color + ChatColor.translateAlternateColorCodes('&', display);
    }

    public void updatePlayerPlayTime(UUID uuid, long seconds) {
        if (!enabled) return;

        // plugin.getLogger().info("Обновление времени для " + uuid + ": " + seconds + " сек");

        getPlayerData(uuid).thenAccept(data -> {
            long currentTime = System.currentTimeMillis() / 1000;
            long lastUpdate = data.getLastUpdateTime() / 1000;
            long timeDiff = currentTime - lastUpdate;

            if (data.getStreakDays() == 0) {
                data.addPlayTime(seconds);

                if (data.getTodayPlayTime() >= requiredTime) {
                    data.setStreakDays(1);
                    data.setTodayCompleted(true);
                    data.setLastUpdateTime(System.currentTimeMillis());

                    savePlayerData(data);

                } else {
                    savePlayerData(data);
                }
                return;
            }


            if (timeDiff > totalResetTime) {
                data.setStreakDays(0);
                data.resetToday();
                data.setLastUpdateTime(currentTime * 1000);
                savePlayerData(data);
                return;
            }

            if (data.isTodayCompleted()) {
                return;
            }

            if (timeDiff <= yellowPeriod) {
                return;
            }

            data.addPlayTime(seconds);

            if (data.getTodayPlayTime() >= requiredTime) {
                data.setStreakDays(data.getStreakDays() + 1);
                data.setTodayCompleted(true);
                data.setLastUpdateTime(System.currentTimeMillis());

                savePlayerData(data);

                Player player = Bukkit.getPlayer(uuid);
                if (player != null && player.isOnline() && data.getStreakDays() == requiredDays) {
                    player.sendMessage(ChatColor.GOLD + "🎉 Поздравляем! У вас появился огонек!");
                }
                if (player != null && player.isOnline()) {

                    Class<?> pointsAPIClass = null;
                    try {
                        pointsAPIClass = Class.forName("com.kianit.points.PointsAPI");
                    } catch (ClassNotFoundException e) {
                        throw new RuntimeException(e);
                    }
                    Object pointsAPI = Bukkit.getServicesManager().load(pointsAPIClass);

                        if (pointsAPI == null) {
                            plugin.getLogger().warning("PointsAPI не найден! Не могу выдать награды за серию");
                            return;
                        }
                        int reward;


                        switch (data.getStreakDays()) {
                            case 10, 35, 40:
                                reward = 25;
                                break;
                            case 15:
                                reward = 15;
                                break;
                            case 20:
                                reward = 20;
                                break;
                            case 30:
                                reward = 30;
                                break;
                            case 55:
                                reward = 25;
                                break;
                            case 60, 85:
                                reward = 35;
                                break;
                            case 70, 75, 80, 90:
                                reward = 60;
                                break;
                            case 50:
                                reward = 100;
                                break;
                            case 100:
                                reward = 150;
                                break;
                            default:
                                if (data.getStreakDays() < 100) {
                                    reward = 10;
                                }
                                else {
                                    reward = 15;
                                }
                        }

                    try {
                        pointsAPIClass.getMethod("addPoints", Player.class, int.class)
                                .invoke(pointsAPI, player, reward);
                    } catch (IllegalAccessException e) {
                        throw new RuntimeException(e);
                    } catch (InvocationTargetException e) {
                        throw new RuntimeException(e);
                    } catch (NoSuchMethodException e) {
                        throw new RuntimeException(e);
                    }
                    player.sendMessage(ChatColor.GOLD + "🔥 Серия увеличена!");
                        player.sendMessage(ChatColor.GOLD + "+ " + reward + " KeepCoins за серию из " + data.getStreakDays() + " дней!");
                        if (reward > 2) {
                            player.sendMessage(ChatColor.GOLD +  "Ваша серия уже §e" + data.getStreakDays() + " дней" + ChatColor.GOLD + ", поздравляем!");
                        }
                        plugin.getLogger().info("Выдано " + reward + " баллов игроку " + player.getName() + " за серию " + data.getStreakDays() + " дней");


                }
            } else {
                savePlayerData(data);
            }
        });
    }

    public void checkAllPlayersExpiry() {
        if (!enabled) return;

        long currentTime = System.currentTimeMillis() / 1000;

        for (Map.Entry<UUID, StreakData> entry : cache.entrySet()) {
            StreakData data = entry.getValue();
            if (data.getStreakDays() == 0) continue;

            long lastUpdate = data.getLastUpdateTime() / 1000;
            long timeDiff = currentTime - lastUpdate;

            if (timeDiff > totalResetTime) {
                data.setStreakDays(0);
                data.resetToday();
                savePlayerData(data);
                continue;
            }

            if (data.isTodayCompleted() && timeDiff > yellowPeriod) {
                data.setTodayCompleted(false);
                data.resetToday();
                savePlayerData(data);
            }
        }
    }

    public void clearCache(UUID uuid) {
        cache.remove(uuid);
    }

    public int getRequiredDays() { return requiredDays; }
    public int getRequiredTime() { return requiredTime; }
    public int getYellowPeriod() { return yellowPeriod; }
    public int getTotalResetTime() { return totalResetTime; }
}