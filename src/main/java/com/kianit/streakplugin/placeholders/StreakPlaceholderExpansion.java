package com.kianit.streakplugin.placeholders;

import com.kianit.streakplugin.StreakPlugin;
import com.kianit.streakplugin.StreakManager;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class StreakPlaceholderExpansion extends PlaceholderExpansion {

    private final StreakPlugin plugin;
    private final StreakManager streakManager;

    public StreakPlaceholderExpansion() {
        this.plugin = StreakPlugin.getInstance();
        this.streakManager = plugin.getStreakManager();
    }

    @Override
    public @NotNull String getIdentifier() {
        return "streak";
    }

    @Override
    public @NotNull String getAuthor() {
        return "Kianit";
    }

    @Override
    public @NotNull String getVersion() {
        return plugin.getDescription().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public boolean canRegister() {
        return true;
    }

    @Override
    public String onRequest(OfflinePlayer offlinePlayer, @NotNull String params) {
        if (!params.equalsIgnoreCase("display")) {
            return null;
        }

        if (offlinePlayer == null) {
            return "";
        }

        Player onlinePlayer = offlinePlayer.getPlayer();

        if (onlinePlayer != null) {
            return streakManager.getStreakDisplay(offlinePlayer.getUniqueId());
        }

        return "";
    }

    @Override
    public String onPlaceholderRequest(Player player, @NotNull String params) {
        if (!params.equalsIgnoreCase("display")) {
            return null;
        }

        if (player == null) {
            return "";
        }

        return streakManager.getStreakDisplay(player.getUniqueId());
    }
}