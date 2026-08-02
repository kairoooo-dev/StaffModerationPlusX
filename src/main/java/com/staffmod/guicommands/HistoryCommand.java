package com.staffmod.guicommands;

import com.staffmod.StaffModerationPlus;
import com.staffmod.gui.StaffGUI;
import com.staffmod.models.Punishment;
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

public class HistoryCommand implements CommandExecutor, TabCompleter {
    private final StaffModerationPlus plugin;

    public HistoryCommand(StaffModerationPlus plugin) { this.plugin = plugin; }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (!sender.hasPermission("staffmod.history")) {
            sender.sendMessage(plugin.getConfigManager().getPrefixed("messages.no-permission"));
            return true;
        }
        if (args.length < 1) {
            sender.sendMessage("§cUsage: /history <player>");
            return true;
        }

        @SuppressWarnings("deprecation")
        OfflinePlayer target = Bukkit.getOfflinePlayer(args[0]);
        List<Punishment> punishments = plugin.getPunishmentManager().getAllPunishments(target.getUniqueId());

        if (punishments.isEmpty()) {
            sender.sendMessage(com.staffmod.utils.Legacy.color("&cNo punishments found for &f" + args[0]));
            return true;
        }

        if (sender instanceof Player player) {
            StaffGUI.openHistoryGUI(plugin, player, args[0], 1);
        } else {
            sender.sendMessage(com.staffmod.utils.Legacy.color("&7--- History for &f" + args[0] + " &7---"));
            for (Punishment p : punishments) {
                sender.sendMessage(com.staffmod.utils.Legacy.color(
                        "&7" + p.getType().name() + " | &f" + p.getReason()
                                + " | &7" + p.getCreatedAt().toString().substring(0, 10)
                                + " | " + (p.isActive() ? "&cActive" : "&7Pardoned")));
            }
        }
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                                @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1 && sender instanceof Player) {
            return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(n -> n.toLowerCase().startsWith(args[0].toLowerCase()))
                    .collect(java.util.stream.Collectors.toList());
        }
        return Collections.emptyList();
    }
}
