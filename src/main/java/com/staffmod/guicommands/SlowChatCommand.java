package com.staffmod.guicommands;

import com.staffmod.StaffModerationPlus;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import com.staffmod.managers.WebhookManager;

public class SlowChatCommand implements CommandExecutor, TabCompleter {
    private final StaffModerationPlus plugin;

    public SlowChatCommand(StaffModerationPlus plugin) { this.plugin = plugin; }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (!sender.hasPermission("staffmod.slowchat")) {
            sender.sendMessage(plugin.getConfigManager().getPrefixed("messages.no-permission"));
            return true;
        }
        if (args.length < 1) {
            sender.sendMessage("§cUsage: /slowchat <seconds|off>");
            return true;
        }

        if (args[0].equalsIgnoreCase("off")) {
            plugin.getChatManager().disableSlowChat();
            Bukkit.broadcast(com.staffmod.utils.Legacy.color("&8[&cStaffMod&8] &aSlow chat disabled by " + sender.getName()));
            plugin.getWebhookManager().logWithStaff(WebhookManager.Action.SLOW_CHAT,
                    null, sender.getName(), "Action", "Disabled", "false");
        } else {
            try {
                int seconds = Integer.parseInt(args[0]);
                if (seconds < 1) { sender.sendMessage("§cMust be at least 1 second."); return true; }
                plugin.getChatManager().setSlowChatSeconds(seconds);
                Bukkit.broadcast(com.staffmod.utils.Legacy.color("&8[&cStaffMod&8] &7Chat slowed to &e" + seconds + "s &7by " + sender.getName()));
                plugin.getWebhookManager().logWithStaff(WebhookManager.Action.SLOW_CHAT,
                        null, sender.getName(), "Duration", seconds + " seconds", "false");
            } catch (NumberFormatException e) {
                sender.sendMessage("§cInvalid number.");
            }
        }
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                                @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) return Arrays.asList("3", "5", "10", "30", "off");
        return Collections.emptyList();
    }
}
