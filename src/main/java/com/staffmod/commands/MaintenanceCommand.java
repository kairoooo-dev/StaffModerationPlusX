package com.staffmod.commands;

import com.staffmod.StaffModerationPlus;
import com.staffmod.managers.MaintenanceManager;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import com.staffmod.managers.WebhookManager;

public class MaintenanceCommand implements CommandExecutor, TabCompleter {
    private final StaffModerationPlus plugin;

    public MaintenanceCommand(StaffModerationPlus plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (!sender.hasPermission("staffmod.maintenance")) {
            sender.sendMessage(plugin.getConfigManager().getPrefixed("messages.no-permission"));
            return true;
        }

        MaintenanceManager mm = plugin.getMaintenanceManager();

        if (args.length == 0 || args[0].equalsIgnoreCase("status")) {
            boolean enabled = mm.isMaintenanceMode();
            sender.sendMessage(plugin.getConfigManager().prefix(
                    "&7Maintenance mode: " + (enabled ? "&aENABLED" : "&cDISABLED")));
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "on" -> {
                if (mm.isMaintenanceMode()) {
                    sender.sendMessage(plugin.getConfigManager().prefix("&cMaintenance already enabled."));
                    return true;
                }
                mm.setMaintenanceMode(true);
                plugin.getConfigManager().broadcast("messages.maintenance-enabled");
                plugin.getWebhookManager().logWithStaff(WebhookManager.Action.MAINTENANCE_ON,
                        null, sender.getName());
            }
            case "off" -> {
                if (!mm.isMaintenanceMode()) {
                    sender.sendMessage(plugin.getConfigManager().prefix("&cMaintenance already disabled."));
                    return true;
                }
                mm.setMaintenanceMode(false);
                plugin.getConfigManager().broadcast("messages.maintenance-disabled");
                plugin.getWebhookManager().logWithStaff(WebhookManager.Action.MAINTENANCE_OFF,
                        null, sender.getName());
            }
            case "whitelist" -> handleWhitelist(sender, args);
            default -> sender.sendMessage(plugin.getConfigManager().getPrefixed("messages.invalid-usage",
                    "usage", "/maintenance [on|off|status|whitelist <add|remove|list> [player]]"));
        }
        return true;
    }

    private void handleWhitelist(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(plugin.getConfigManager().getPrefixed("messages.invalid-usage",
                    "usage", "/maintenance whitelist <add|remove|list> [player]"));
            return;
        }

        MaintenanceManager mm = plugin.getMaintenanceManager();
        switch (args[1].toLowerCase()) {
            case "list" -> {
                Map<UUID, String> whitelist = mm.getWhitelisted();
                if (whitelist.isEmpty()) {
                    sender.sendMessage(plugin.getConfigManager().prefix("&7No whitelisted players."));
                    return;
                }
                StringBuilder sb = new StringBuilder("&7Whitelisted:");
                whitelist.forEach((uuid, name) -> sb.append(" &a").append(name));
                sender.sendMessage(plugin.getConfigManager().prefix(sb.toString()));
            }
            case "add", "remove" -> {
                if (args.length < 3) {
                    sender.sendMessage(plugin.getConfigManager().getPrefixed("messages.invalid-usage",
                            "usage", "/maintenance whitelist " + args[1] + " <player>"));
                    return;
                }
                @SuppressWarnings("deprecation")
                OfflinePlayer target = Bukkit.getOfflinePlayer(args[2]);
                if (args[1].equalsIgnoreCase("add")) {
                    mm.addWhitelisted(target.getUniqueId(), args[2]);
                    sender.sendMessage(plugin.getConfigManager().prefix("&aAdded &f" + args[2] + " &ato the maintenance whitelist."));
                } else {
                    mm.removeWhitelisted(target.getUniqueId());
                    sender.sendMessage(plugin.getConfigManager().prefix("&aRemoved &f" + args[2] + " &afrom the maintenance whitelist."));
                }
            }
            default -> sender.sendMessage(plugin.getConfigManager().getPrefixed("messages.invalid-usage",
                    "usage", "/maintenance whitelist <add|remove|list> [player]"));
        }
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                                @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) {
            return Arrays.asList("on", "off", "status", "whitelist");
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("whitelist")) {
            return Arrays.asList("add", "remove", "list");
        }
        if (args.length == 3 && (args[1].equalsIgnoreCase("add") || args[1].equalsIgnoreCase("remove"))) {
            return new ArrayList<>(Bukkit.getOnlinePlayers().stream()
                    .map(org.bukkit.entity.Player::getName)
                    .toList());
        }
        return Collections.emptyList();
    }
}
