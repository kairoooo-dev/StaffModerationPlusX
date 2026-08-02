package com.staffmod.guicommands;

import com.staffmod.StaffModerationPlus;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.List;

public class StaffListCommand implements CommandExecutor, TabCompleter {
    private final StaffModerationPlus plugin;

    public StaffListCommand(StaffModerationPlus plugin) { this.plugin = plugin; }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (!sender.hasPermission("staffmod.stafflist")) {
            sender.sendMessage(plugin.getConfigManager().getPrefixed("messages.no-permission"));
            return true;
        }
        StringBuilder sb = new StringBuilder("&8[&cStaffMod&8] &7Online staff: ");
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p.hasPermission("staffmod.notify") || p.hasPermission("staffmod.staffchat")) {
                sb.append("&a").append(p.getName()).append("&7, ");
            }
        }
        if (sb.toString().endsWith(", ")) sb.setLength(sb.length() - 2);
        else sb.append("&7None");
        sender.sendMessage(com.staffmod.utils.Legacy.color(sb.toString()));
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                                @NotNull String alias, @NotNull String[] args) {
        return Collections.emptyList();
    }
}
