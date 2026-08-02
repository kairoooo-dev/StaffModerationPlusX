package com.staffmod.guicommands;

import com.staffmod.StaffModerationPlus;
import com.staffmod.managers.AltManager;
import com.staffmod.utils.TimeUtil;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

public class SeenCommand implements CommandExecutor, TabCompleter {
    private final StaffModerationPlus plugin;

    public SeenCommand(StaffModerationPlus plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (!sender.hasPermission("staffmod.seen")) {
            sender.sendMessage(plugin.getConfigManager().getPrefixed("messages.no-permission"));
            return true;
        }
        if (args.length < 1) {
            sender.sendMessage(plugin.getConfigManager().getPrefixed("messages.invalid-usage",
                    "usage", "/seen <player>"));
            return true;
        }

        String name = args[0];
        Player online = Bukkit.getPlayerExact(name);
        AltManager.AltRecord record = online != null
                ? plugin.getAltManager().getRecord(online.getUniqueId())
                : plugin.getAltManager().getRecordByName(name);

        UUID uuid;
        if (online != null) {
            uuid = online.getUniqueId();
        } else if (record != null) {
            uuid = record.getUUID();
        } else {
            @SuppressWarnings("deprecation")
            OfflinePlayer offline = Bukkit.getOfflinePlayer(name);
            if (!offline.hasPlayedBefore() && offline.getName() == null) {
                sender.sendMessage(plugin.getConfigManager().getPrefixed("messages.player-not-found"));
                return true;
            }
            uuid = offline.getUniqueId();
        }

        @SuppressWarnings("deprecation")
        OfflinePlayer offline = Bukkit.getOfflinePlayer(uuid);

        boolean isOnline = offline.isOnline();
        long firstSeen = 0;
        long lastSeen = 0;
        String lastIp = null;

        if (record != null) {
            firstSeen = record.getFirstSeen() > 0 ? record.getFirstSeen() : offline.getFirstPlayed();
            lastSeen = isOnline ? System.currentTimeMillis() : record.getLastLogout();
            lastIp = record.getLastIP();
        } else {
            firstSeen = offline.getFirstPlayed();
            lastSeen = isOnline ? System.currentTimeMillis() : offline.getLastPlayed();
        }

        String displayName = online != null ? online.getName() : (record != null ? record.getLastName() : offline.getName());
        sender.sendMessage(plugin.getConfigManager().getMessage("seen.header", "player", String.valueOf(displayName)));
        sender.sendMessage(plugin.getConfigManager().getMessage("seen.status",
                "status", isOnline ? plugin.getConfigManager().getConfig().getString("seen.online-text", "Online")
                        : plugin.getConfigManager().getConfig().getString("seen.offline-text", "Offline")));
        sender.sendMessage(plugin.getConfigManager().getMessage("seen.first-seen",
                "time", TimeUtil.format(firstSeen), "ago", TimeUtil.ago(firstSeen)));
        sender.sendMessage(plugin.getConfigManager().getMessage("seen.last-seen",
                "time", TimeUtil.format(lastSeen), "ago", TimeUtil.ago(lastSeen)));
        sender.sendMessage(plugin.getConfigManager().getMessage("seen.last-ip",
                "ip", lastIp != null ? lastIp : plugin.getConfigManager().getConfig().getString("seen.unknown-text", "Unknown")));
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                                @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) {
            return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(name -> name.toLowerCase().startsWith(args[0].toLowerCase()))
                    .collect(Collectors.toList());
        }
        return Collections.emptyList();
    }
}
