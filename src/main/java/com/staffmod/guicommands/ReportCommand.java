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
import java.util.stream.Collectors;

public class ReportCommand implements CommandExecutor, TabCompleter {
    private final StaffModerationPlus plugin;

    public ReportCommand(StaffModerationPlus plugin) { this.plugin = plugin; }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (!sender.hasPermission("staffmod.report")) {
            sender.sendMessage(plugin.getConfigManager().getPrefixed("messages.no-permission"));
            return true;
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage(plugin.getConfigManager().getPrefixed("messages.player-only"));
            return true;
        }
        if (args.length < 2) {
            sender.sendMessage(plugin.getConfigManager().prefix("&cUsage: /report <player> <reason>"));
            return true;
        }

        String targetName = args[0];
        String reason = String.join(" ", java.util.Arrays.copyOfRange(args, 1, args.length));

        Player target = Bukkit.getPlayer(targetName);
        if (target == null) {
            sender.sendMessage(plugin.getConfigManager().prefix("&cPlayer not found."));
            return true;
        }

        plugin.getReportManager().createReport(player, targetName, reason);
        player.sendMessage(plugin.getConfigManager().prefix("&aReport submitted."));

        for (Player staff : Bukkit.getOnlinePlayers()) {
            if (staff.hasPermission("staffmod.notify") && !staff.equals(player)) {
                staff.sendMessage(com.staffmod.utils.Legacy.color(
                        "&8[&cReport&8] &7" + player.getName() + " reported " + targetName + " &7(" + reason + "&7)"));
            }
        }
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
