package com.staffmod.guicommands;

import com.staffmod.StaffModerationPlus;
import com.staffmod.models.Punishment;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.List;

public class UnbanIpCommand implements CommandExecutor, TabCompleter {
    private final StaffModerationPlus plugin;

    public UnbanIpCommand(StaffModerationPlus plugin) { this.plugin = plugin; }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (!sender.hasPermission("staffmod.unbanip")) {
            sender.sendMessage(plugin.getConfigManager().getPrefixed("messages.no-permission"));
            return true;
        }
        if (args.length < 1) {
            sender.sendMessage(plugin.getConfigManager().prefix("&cUsage: /unbanip <player>"));
            return true;
        }

        @SuppressWarnings("deprecation")
        OfflinePlayer target = Bukkit.getOfflinePlayer(args[0]);
        List<Punishment> active = plugin.getPunishmentManager().getActivePunishments(target.getUniqueId());
        boolean found = false;
        for (Punishment p : active) {
            if (p.getType() == com.staffmod.models.PunishmentType.BAN_IP ||
                p.getType() == com.staffmod.models.PunishmentType.TEMPBAN_IP) {
                String staffName = sender instanceof org.bukkit.entity.Player ? sender.getName() : "Console";
                plugin.getPunishmentManager().pardon(p.getId(), "IP unbanned by " + staffName);
                found = true;
            }
        }
        if (found) {
            sender.sendMessage(plugin.getConfigManager().prefix("&aIP-unbanned &f" + target.getName()));
        } else {
            sender.sendMessage(plugin.getConfigManager().prefix("&cNo active IP ban found for &f" + args[0]));
        }
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                                @NotNull String alias, @NotNull String[] args) {
        return Collections.emptyList();
    }
}
