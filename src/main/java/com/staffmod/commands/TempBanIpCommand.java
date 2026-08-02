package com.staffmod.commands;

import com.staffmod.StaffModerationPlus;
import com.staffmod.models.Punishment;
import com.staffmod.models.PunishmentType;
import com.staffmod.utils.DurationParser;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

public class TempBanIpCommand implements CommandExecutor, TabCompleter {
    private final StaffModerationPlus plugin;

    public TempBanIpCommand(StaffModerationPlus plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (!sender.hasPermission("staffmod.tempbanip")) {
            sender.sendMessage(plugin.getConfigManager().getPrefixed("messages.no-permission"));
            return true;
        }
        if (args.length < 2) {
            sender.sendMessage(plugin.getConfigManager().getPrefixed("messages.invalid-usage",
                    "usage", "/tempbanip <player> <duration> [reason]"));
            return true;
        }

        @SuppressWarnings("deprecation")
        OfflinePlayer target = Bukkit.getOfflinePlayer(args[0]);
        if (target.getName() == null && !target.hasPlayedBefore()) {
            sender.sendMessage(plugin.getConfigManager().getPrefixed("messages.player-not-found"));
            return true;
        }

        Instant expiresAt = DurationParser.parseDuration(args[1]);
        if (expiresAt == null) {
            sender.sendMessage(plugin.getConfigManager().getPrefixed("messages.invalid-duration"));
            return true;
        }

        Player onlineTarget = target.getPlayer();
        String ip = "";
        if (onlineTarget != null && onlineTarget.getAddress() != null) {
            ip = onlineTarget.getAddress().getAddress().getHostAddress();
        } else {
            sender.sendMessage(plugin.getConfigManager().prefix("&cCannot resolve IP for that player (not online)."));
            return true;
        }

        String reason = args.length > 2
                ? String.join(" ", Arrays.copyOfRange(args, 2, args.length))
                : "IP temp-banned by staff";
        boolean silent = false;
        if (args.length > 2 && (args[args.length - 1].equalsIgnoreCase("-s")
                || args[args.length - 1].equalsIgnoreCase("-silent"))) {
            silent = true;
            reason = String.join(" ", Arrays.copyOfRange(args, 2, args.length - 1));
        }
        String staffName = sender instanceof Player ? sender.getName() : "Console";

        String durationStr = DurationParser.formatDuration(Instant.now(), expiresAt);
        Punishment punishment = plugin.getPunishmentManager().punish(
                PunishmentType.TEMPBAN_IP, target.getUniqueId(), target.getName(),
                ip, sender instanceof Player ? ((Player) sender).getUniqueId() : null,
                staffName, reason, expiresAt);

        if (onlineTarget != null) {
            String kickMsg = plugin.getConfigManager().getKickMessage("punishments.tempban-kick",
                    "reason", reason, "duration", durationStr,
                    "expires", expiresAt.toString());
            onlineTarget.kick(com.staffmod.utils.Legacy.section(kickMsg));
        }

        if (plugin.getConfig().getBoolean("punishments.broadcast", true) && !silent) {
            plugin.getConfigManager().broadcast("punishments.tempbanip-broadcast",
                    "player", target.getName() != null ? target.getName() : args[0],
                    "staff", staffName, "duration", durationStr, "reason", reason);
        } else if (silent) {
            com.staffmod.utils.StaffNotify.notifyStaff(plugin,
                    plugin.getConfigManager().getConfig().getString("messages.silent-punishment",
                            "&8[&cStaffMod&8] &7[Silent] &f%player% &7was banned by &f%staff%")
                            .replace("%player%", target.getName() != null ? target.getName() : args[0])
                            .replace("%staff%", staffName)
                            .replace("%reason%", reason));
        }

        sender.sendMessage(plugin.getConfigManager().prefix(
                "&aIP temp-banned &f" + target.getName() + " &afor &f" + durationStr));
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
        if (args.length == 2) {
            return Arrays.asList("30m", "1h", "6h", "12h", "1d", "3d", "7d", "14d", "30d");
        }
        return Collections.emptyList();
    }
}
