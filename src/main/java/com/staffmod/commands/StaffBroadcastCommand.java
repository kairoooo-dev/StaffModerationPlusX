package com.staffmod.commands;

import com.staffmod.StaffModerationPlus;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class StaffBroadcastCommand implements CommandExecutor {
    private final StaffModerationPlus plugin;

    public StaffBroadcastCommand(StaffModerationPlus plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("staffmod.broadcast")) {
            sender.sendMessage(plugin.getConfigManager().getPrefixed("messages.no-permission"));
            return true;
        }

        if (args.length == 0) {
            sender.sendMessage(plugin.getConfigManager().prefix("&cUsage: /staffbroadcast <message>"));
            return true;
        }

        String message = String.join(" ", args);
        String staffName = sender instanceof Player ? sender.getName() : "Console";
        Component broadcast = plugin.getConfigManager().getMessage("messages.staff-broadcast",
                "message", message, "staff", staffName);

        Bukkit.broadcast(broadcast);
        sender.sendMessage(plugin.getConfigManager().prefix("&aBroadcast sent!"));
        
        return true;
    }
}
