package com.staffmod.commands;

import com.staffmod.StaffModerationPlus;
import com.staffmod.models.Punishment;
import com.staffmod.models.PunishmentType;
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

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

public class BanIpCommand implements CommandExecutor, TabCompleter {
    private final StaffModerationPlus plugin;

    public BanIpCommand(StaffModerationPlus plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (!sender.hasPermission("staffmod.banip")) {
            sender.sendMessage(plugin.getConfigManager().getPrefixed("messages.no-permission"));
            return true;
        }
        if (args.length < 1) {
            sender.sendMessage(plugin.getConfigManager().getPrefixed("messages.invalid-usage",
                    "usage", "/banip <player> [reason]"));
            return true;
        }

        @SuppressWarnings("deprecation")
        OfflinePlayer target = Bukkit.getOfflinePlayer(args[0]);
        if (target.getName() == null && !target.hasPlayedBefore()) {
            sender.sendMessage(plugin.getConfigManager().getPrefixed("messages.player-not-found"));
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

        String reason = args.length > 1
                ? String.join(" ", java.util.Arrays.copyOfRange(args, 1, args.length))
                : "IP banned by staff";
        boolean silent = false;
        if (args.length > 1 && (args[args.length - 1].equalsIgnoreCase("-s")
                || args[args.length - 1].equalsIgnoreCase("-silent"))) {
            silent = true;
            reason = String.join(" ", java.util.Arrays.copyOfRange(args, 1, args.length - 1));
        }
        String staffName = sender instanceof Player ? sender.getName() : "Console";

        Punishment punishment = plugin.getPunishmentManager().punish(
                PunishmentType.BAN_IP, target.getUniqueId(), target.getName(),
                ip, sender instanceof Player ? ((Player) sender).getUniqueId() : null,
                staffName, reason, null);

        if (onlineTarget != null) {
            String kickMsg = plugin.getConfigManager().getKickMessage("punishments.banip-kick",
                    "reason", reason);
            onlineTarget.kick(com.staffmod.utils.Legacy.section(kickMsg));
        }

        if (plugin.getConfig().getBoolean("punishments.broadcast", true) && !silent) {
            plugin.getConfigManager().broadcast("punishments.banip-broadcast",
                    "player", target.getName() != null ? target.getName() : args[0],
                    "staff", staffName, "reason", reason);
        } else if (silent) {
            com.staffmod.utils.StaffNotify.notifyStaff(plugin,
                    plugin.getConfigManager().getConfig().getString("messages.silent-punishment",
                            "&8[&cStaffMod&8] &7[Silent] &f%player% &7was banned by &f%staff%")
                            .replace("%player%", target.getName() != null ? target.getName() : args[0])
                            .replace("%staff%", staffName)
                            .replace("%reason%", reason));
        }

        sender.sendMessage(plugin.getConfigManager().prefix("&aIP-banned &f" + target.getName()));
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
