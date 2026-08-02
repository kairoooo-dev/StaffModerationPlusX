package com.staffmod.guicommands;

import com.staffmod.StaffModerationPlus;
import com.staffmod.managers.AltManager;
import com.staffmod.utils.Legacy;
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
import java.util.stream.Collectors;

public class AltsCommand implements CommandExecutor, TabCompleter {
    private final StaffModerationPlus plugin;

    public AltsCommand(StaffModerationPlus plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (!sender.hasPermission("staffmod.alts")) {
            sender.sendMessage(plugin.getConfigManager().getPrefixed("messages.no-permission"));
            return true;
        }
        if (args.length < 1) {
            sender.sendMessage(plugin.getConfigManager().prefix("&cUsage: /alts <player>"));
            return true;
        }

        @SuppressWarnings("deprecation")
        OfflinePlayer target = Bukkit.getOfflinePlayer(args[0]);
        AltManager altManager = plugin.getAltManager();
        AltManager.AltRecord record = altManager.getRecord(target.getUniqueId());

        List<AltManager.AltRecord> alts = altManager.findAlts(target.getUniqueId());

        StringBuilder sb = new StringBuilder();
        sb.append("&8[&cStaffMod&8] &7Alt accounts for &f").append(args[0]);
        if (record != null && !record.getIPs().isEmpty()) {
            sb.append(" &7(");
            boolean first = true;
            for (String ip : record.getIPs()) {
                if (!first) sb.append("&8, &7");
                sb.append(ip);
                first = false;
            }
            sb.append("&7)");
        }
        sb.append(":");

        if (alts.isEmpty()) {
            sb.append("\n&7  &8- &7None found");
        } else {
            for (AltManager.AltRecord alt : alts) {
                Player online = Bukkit.getPlayerExact(alt.getLastName());
                boolean onlineNow = online != null;
                sb.append("\n&7  &8- &e").append(alt.getLastName())
                        .append(onlineNow ? " &a(online)" : " &7(offline)");
                if (!alt.getIPs().isEmpty()) {
                    sb.append(" &8- &7");
                    int count = 0;
                    for (String ip : alt.getIPs()) {
                        if (count++ > 0) sb.append("&8, &7");
                        sb.append(ip);
                    }
                }
            }
        }

        sender.sendMessage(Legacy.color(sb.toString()));
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                                @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) {
            return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(n -> n.toLowerCase().startsWith(args[0].toLowerCase()))
                    .collect(Collectors.toList());
        }
        return Collections.emptyList();
    }
}
