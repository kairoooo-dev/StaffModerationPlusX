package com.staffmod.commands;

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
import com.staffmod.managers.WebhookManager;

public class KickCommand implements CommandExecutor, TabCompleter {
    private final StaffModerationPlus plugin;

    public KickCommand(StaffModerationPlus plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (!sender.hasPermission("staffmod.kick")) {
            sender.sendMessage(plugin.getConfigManager().getPrefixed("messages.no-permission"));
            return true;
        }
        if (args.length < 1) {
            sender.sendMessage(plugin.getConfigManager().getPrefixed("messages.invalid-usage",
                    "usage", "/kick <player> [reason]"));
            return true;
        }

        Player target = Bukkit.getPlayer(args[0]);
        if (target == null) {
            sender.sendMessage(plugin.getConfigManager().getPrefixed("messages.player-not-found"));
            return true;
        }

        String reason = args.length > 1 ? String.join(" ", java.util.Arrays.copyOfRange(args, 1, args.length)) : "Kicked by staff";
        boolean silent = false;
        if (args.length > 1 && (args[args.length - 1].equalsIgnoreCase("-s")
                || args[args.length - 1].equalsIgnoreCase("-silent"))) {
            silent = true;
            reason = String.join(" ", java.util.Arrays.copyOfRange(args, 1, args.length - 1));
        }
        String kickMsg = plugin.getConfigManager().getKickMessage("messages.kick-message",
                "reason", reason);
        target.kick(com.staffmod.utils.Legacy.section(kickMsg));

        String staffName = sender instanceof Player ? sender.getName() : "Console";
        plugin.getWebhookManager().logWithStaff(WebhookManager.Action.KICK, target.getName(),
                staffName, "Reason", reason, "false");
        if (silent) {
            com.staffmod.utils.StaffNotify.notifyStaff(plugin,
                    plugin.getConfigManager().getConfig().getString("messages.silent-punishment",
                            "&8[&cStaffMod&8] &7[Silent] &f%player% &7was kicked by &f%staff%")
                            .replace("%player%", target.getName())
                            .replace("%staff%", staffName)
                            .replace("%reason%", reason));
        } else {
            plugin.getConfigManager().broadcast("messages.kick-broadcast",
                    "player", target.getName(), "staff", staffName, "reason", reason);
        }
        sender.sendMessage(plugin.getConfigManager().prefix("&aKicked &f" + target.getName()));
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
