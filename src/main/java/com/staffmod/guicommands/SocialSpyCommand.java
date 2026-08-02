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

public class SocialSpyCommand implements CommandExecutor, TabCompleter {
    private final StaffModerationPlus plugin;

    public SocialSpyCommand(StaffModerationPlus plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(plugin.getConfigManager().getPrefixed("messages.player-only"));
            return true;
        }
        if (!player.hasPermission("staffmod.socialspy")) {
            player.sendMessage(plugin.getConfigManager().getPrefixed("messages.no-permission"));
            return true;
        }

        boolean enabled = plugin.getSocialSpyManager().toggle(player.getUniqueId());
        player.sendMessage(plugin.getConfigManager().getPrefixed(
                enabled ? "socialspy.enabled" : "socialspy.disabled"));
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                                @NotNull String alias, @NotNull String[] args) {
        return Collections.emptyList();
    }
}
