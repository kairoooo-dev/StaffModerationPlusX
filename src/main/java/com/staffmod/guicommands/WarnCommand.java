package com.staffmod.guicommands;

import com.staffmod.StaffModerationPlus;
import net.kyori.adventure.text.Component;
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

public class WarnCommand implements CommandExecutor, TabCompleter {
    private final StaffModerationPlus plugin;

    public WarnCommand(StaffModerationPlus plugin) { this.plugin = plugin; }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (!sender.hasPermission("staffmod.warn")) {
            sender.sendMessage(plugin.getConfigManager().getPrefixed("messages.no-permission"));
            return true;
        }
        if (args.length < 1) {
            sender.sendMessage(plugin.getConfigManager().prefix("&cUsage: /warn <player> [reason]"));
            return true;
        }

        Player target = Bukkit.getPlayer(args[0]);
        if (target == null) {
            sender.sendMessage(plugin.getConfigManager().getPrefixed("messages.player-not-found"));
            return true;
        }

        String reason = args.length > 1 ? String.join(" ", java.util.Arrays.copyOfRange(args, 1, args.length)) : "Warned by staff";
        String staffName = sender instanceof Player ? sender.getName() : "Console";

        plugin.getWarningManager().warn(target.getUniqueId(), target.getName(),
                sender instanceof Player ? ((Player) sender).getUniqueId() : null,
                staffName, reason);

        target.sendMessage(plugin.getConfigManager().getMessage("messages.warn-target",
                "reason", reason, "staff", staffName));
        sender.sendMessage(plugin.getConfigManager().prefix("&aWarned &f" + target.getName() + " &a(" + plugin.getWarningManager().getWarnings(target.getUniqueId()).size() + " total)"));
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
