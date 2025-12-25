package com.kianit.streakplugin.listeners;

import com.kianit.streakplugin.StreakPlugin;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class PlayerListener implements Listener {

    private final StreakPlugin plugin;
    private final Map<UUID, Long> joinTimes = new HashMap<>();
    private final Map<UUID, Integer> taskIds = new HashMap<>();

    public PlayerListener() {
        this.plugin = StreakPlugin.getInstance();
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();

        joinTimes.put(uuid, System.currentTimeMillis());

        plugin.getStreakManager().getPlayerData(uuid);

        int taskId = new BukkitRunnable() {
            @Override
            public void run() {
                if (!player.isOnline()) {
                    cancel();
                    return;
                }

                Long joinTime = joinTimes.get(uuid);
                if (joinTime != null) {
                    long playTimeSeconds = (System.currentTimeMillis() - joinTime) / 1000;

                    if (playTimeSeconds >= 30) {
                        plugin.getStreakManager().updatePlayerPlayTime(uuid, playTimeSeconds);
                        joinTimes.put(uuid, System.currentTimeMillis()); // Сбрасываем счетчик
                    }
                }
            }
        }.runTaskTimer(plugin, 600L, 600L).getTaskId(); // Каждые 30 секунд

        taskIds.put(uuid, taskId);
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();

        Long joinTime = joinTimes.remove(uuid);
        if (joinTime != null) {
            long playTimeSeconds = (System.currentTimeMillis() - joinTime) / 1000;
            if (playTimeSeconds > 0) {
                plugin.getStreakManager().updatePlayerPlayTime(uuid, playTimeSeconds);
            }
        }

        Integer taskId = taskIds.remove(uuid);
        if (taskId != null) {
            plugin.getServer().getScheduler().cancelTask(taskId);
        }

        plugin.getStreakManager().clearCache(uuid);
    }
}