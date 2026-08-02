package com.staffmod.guicommands;

import com.staffmod.StaffModerationPlus;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.List;

public class StaffChatCommand implements CommandExecutor, TabCompleter {
    private final StaffModerationPlus plugin;

    public StaffChatCommand(StaffModerationPlus plugin) { this.plugin = plugin; }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (!sender.hasPermission("staffmod.staffchat")) {
            sender.sendMessage(plugin.getConfigManager().getPrefixed("messages.no-permission"));
            return true;
        }

        if (args.length == 0) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(plugin.getConfigManager().getPrefixed("messages.player-only"));
                return true;
            }
            boolean toggled = plugin.getStaffChatManager().isToggled(player.getUniqueId());
            plugin.getStaffChatManager().toggle(player.getUniqueId());
            player.sendMessage(plugin.getConfigManager().prefix(
                    "&7Staff chat: " + (!toggled ? "&aON" : "&cOFF")));
            return true;
        }

        plugin.getStaffChatManager().sendStaffChat(sender, String.join(" ", args));
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                                @NotNull String alias, @NotNull String[] args) {
        return Collections.emptyList();
    }
}
