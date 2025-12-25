package com.kianit.streakplugin.commands;

import com.kianit.streakplugin.StreakPlugin;
import com.kianit.streakplugin.StreakManager;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.util.*;

public class StreakCommand implements CommandExecutor, TabCompleter {

    private final StreakPlugin plugin;
    private final StreakManager streakManager;
    private FileConfiguration messages;

    public StreakCommand() {
        this.plugin = StreakPlugin.getInstance();
        this.streakManager = plugin.getStreakManager();
        loadMessages();
    }

    private void loadMessages() {
        File messagesFile = new File(plugin.getDataFolder(), "messages.yml");
        if (messagesFile.exists()) {
            messages = YamlConfiguration.loadConfiguration(messagesFile);
        } else {
            messages = new YamlConfiguration();
        }
    }

    private String getMessage(String path) {
        String message = messages.getString(path);
        if (message == null) return path;
        return ChatColor.translateAlternateColorCodes('&',
                messages.getString("prefix", "&6[Огонек] &f") + message);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            if (!(sender instanceof Player)) {
                sender.sendMessage("Эта команда только для игроков!");
                return true;
            }
            showStreakStatus(sender, (Player) sender);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "reload":
                if (!sender.hasPermission("streak.admin")) {
                    sender.sendMessage(getMessage("no-permission"));
                    return true;
                }
                plugin.reload();
                loadMessages();
                sender.sendMessage(getMessage("config-reloaded"));
                return true;

            case "check":
                if (args.length < 2) {
                    sender.sendMessage("Использование: /streak check <игрок>");
                    return true;
                }
                if (!sender.hasPermission("streak.admin")) {
                    sender.sendMessage(getMessage("no-permission"));
                    return true;
                }
                checkPlayerStreak(sender, args[1]);
                return true;

            case "reset":
                if (args.length < 2) {
                    sender.sendMessage("Использование: /streak reset <игрок>");
                    return true;
                }
                if (!sender.hasPermission("streak.admin")) {
                    sender.sendMessage(getMessage("no-permission"));
                    return true;
                }
                resetPlayerStreak(sender, args[1]);
                return true;

            case "set":
                if (args.length < 3) {
                    sender.sendMessage("Использование: /streak set <игрок> <дни>");
                    return true;
                }
                if (!sender.hasPermission("streak.admin")) {
                    sender.sendMessage(getMessage("no-permission"));
                    return true;
                }
                setPlayerStreak(sender, args[1], args[2]);
                return true;

            case "add":
                if (args.length < 3) {
                    sender.sendMessage("Использование: /streak add <игрок> <дни>");
                    return true;
                }
                if (!sender.hasPermission("streak.admin")) {
                    sender.sendMessage(getMessage("no-permission"));
                    return true;
                }
                addPlayerStreak(sender, args[1], args[2]);
                return true;

            default:
                sender.sendMessage("Неизвестная подкоманда. Используйте: /streak [check|reset|set|add|reload]");
                return true;
        }
    }

    private void showStreakStatus(CommandSender sender, Player player) {
        streakManager.getPlayerData(player.getUniqueId()).thenAccept(data -> {
            long currentTime = System.currentTimeMillis() / 1000;
            long lastUpdate = data.getLastUpdateTime() / 1000;
            long timeDiff = currentTime - lastUpdate;

            String status;
            if (data.getStreakDays() < streakManager.getRequiredDays()) {
                status = getMessage("streak.status.no-streak");
            } else if (timeDiff <= streakManager.getYellowPeriod()) {
                status = getMessage("streak.status.active");
            } else {
                status = getMessage("streak.status.inactive");
            }

            long timeLeft = Math.max(0, streakManager.getTotalResetTime() - timeDiff);
            long nextIncrease = Math.max(0, streakManager.getYellowPeriod() - timeDiff);

            String message = getMessage("streak.current")
                    .replace("{current_days}", String.valueOf(data.getStreakDays()))
                    .replace("{required_days}", String.valueOf(streakManager.getRequiredDays()))
                    .replace("{status}", status)
                    .replace("{played_time}", String.valueOf(data.getTodayPlayTime() / 60))
                    .replace("{required_time}", String.valueOf(streakManager.getRequiredTime() / 60))
                    .replace("{time_left}", String.format("%.1f", timeLeft / 3600.0))
                    .replace("{next_increase}", String.format("%.1f", Math.max(0, nextIncrease) / 3600.0));

            sender.sendMessage(message);
        });
    }

    private void checkPlayerStreak(CommandSender sender, String playerName) {
        Player target = Bukkit.getPlayer(playerName);
        if (target == null) {
            sender.sendMessage(getMessage("player-not-found"));
            return;
        }

        streakManager.getPlayerData(target.getUniqueId()).thenAccept(data -> {
            long currentTime = System.currentTimeMillis() / 1000;
            long lastUpdate = data.getLastUpdateTime() / 1000;
            long timeDiff = currentTime - lastUpdate;

            String status;
            if (data.getStreakDays() == 0) {
                status = getMessage("streak.status.no-streak");
            } else if (timeDiff <= streakManager.getYellowPeriod()) {
                status = getMessage("streak.status.active");
            } else {
                status = getMessage("streak.status.inactive");
            }

            long timeLeft = Math.max(0, streakManager.getTotalResetTime() - timeDiff);
            long nextIncrease = Math.max(0, streakManager.getYellowPeriod() - timeDiff);

            String message = getMessage("streak.current")
                    .replace("{current_days}", String.valueOf(data.getStreakDays()))
                    .replace("{required_days}", String.valueOf(streakManager.getRequiredDays()))
                    .replace("{status}", status)
                    .replace("{played_time}", String.valueOf(data.getTodayPlayTime() / 60))
                    .replace("{required_time}", String.valueOf(streakManager.getRequiredTime() / 60))
                    .replace("{time_left}", String.format("%.1f", timeLeft / 3600.0))
                    .replace("{next_increase}", String.format("%.1f", Math.max(0, nextIncrease) / 3600.0));

            sender.sendMessage(message);
        });
    }

    private void resetPlayerStreak(CommandSender sender, String playerName) {
        Player target = Bukkit.getPlayer(playerName);
        if (target == null) {
            sender.sendMessage(getMessage("player-not-found"));
            return;
        }

        streakManager.getPlayerData(target.getUniqueId()).thenAccept(data -> {
            data.setStreakDays(0);
            data.resetToday();
            streakManager.savePlayerData(data);

            String message = getMessage("streak.reset")
                    .replace("{player}", target.getName());
            sender.sendMessage(message);
        });
    }

    private void setPlayerStreak(CommandSender sender, String playerName, String daysStr) {
        try {
            int days = Integer.parseInt(daysStr);
            if (days < 0) throw new NumberFormatException();

            Player target = Bukkit.getPlayer(playerName);
            if (target == null) {
                sender.sendMessage(getMessage("player-not-found"));
                return;
            }

            streakManager.getPlayerData(target.getUniqueId()).thenAccept(data -> {
                data.setStreakDays(days);
                data.setLastUpdateTime(System.currentTimeMillis());
                streakManager.savePlayerData(data);

                String message = getMessage("streak.set")
                        .replace("{player}", target.getName())
                        .replace("{days}", String.valueOf(days));
                sender.sendMessage(message);
            });
        } catch (NumberFormatException e) {
            sender.sendMessage(getMessage("invalid-number"));
        }
    }

    private void addPlayerStreak(CommandSender sender, String playerName, String daysStr) {
        try {
            int days = Integer.parseInt(daysStr);
            if (days < 0) throw new NumberFormatException();

            Player target = Bukkit.getPlayer(playerName);
            if (target == null) {
                sender.sendMessage(getMessage("player-not-found"));
                return;
            }

            streakManager.getPlayerData(target.getUniqueId()).thenAccept(data -> {
                data.setStreakDays(data.getStreakDays() + days);
                data.setLastUpdateTime(System.currentTimeMillis());
                streakManager.savePlayerData(data);

                String message = getMessage("streak.add")
                        .replace("{player}", target.getName())
                        .replace("{days}", String.valueOf(days));
                sender.sendMessage(message);
            });
        } catch (NumberFormatException e) {
            sender.sendMessage(getMessage("invalid-number"));
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            List<String> completions = new ArrayList<>(Arrays.asList("check", "reset", "set", "add", "reload"));
            if (!sender.hasPermission("streak.admin")) {
                completions.removeIf(cmd -> !cmd.equals("check"));
            }
            return completions;
        }

        if (args.length == 2) {
            if (args[0].equalsIgnoreCase("reload")) {
                return Collections.emptyList();
            }
            // Предлагаем имена игроков для других команд
            List<String> playerNames = new ArrayList<>();
            for (Player player : Bukkit.getOnlinePlayers()) {
                playerNames.add(player.getName());
            }
            return playerNames;
        }

        return Collections.emptyList();
    }
}