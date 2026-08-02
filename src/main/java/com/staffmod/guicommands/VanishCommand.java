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
import com.staffmod.managers.WebhookManager;

public class VanishCommand implements CommandExecutor, TabCompleter {
    private final StaffModerationPlus plugin;

    public VanishCommand(StaffModerationPlus plugin) { this.plugin = plugin; }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(plugin.getConfigManager().getPrefixed("messages.player-only"));
            return true;
        }
        if (!sender.hasPermission("staffmod.vanish")) {
            sender.sendMessage(plugin.getConfigManager().getPrefixed("messages.no-permission"));
            return true;
        }

        boolean vanished = plugin.getVanishManager().isVanished(player.getUniqueId());
        plugin.getVanishManager().setVanished(player, !vanished);
        player.sendMessage(plugin.getConfigManager().prefix(
                "&7Vanish: " + (!vanished ? "&aENABLED" : "&cDISABLED")));
        plugin.getWebhookManager().logWithStaff(WebhookManager.Action.VANISH, null,
                player.getName(), "State", !vanished ? "Enabled" : "Disabled", "true");
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                                @NotNull String alias, @NotNull String[] args) {
        return Collections.emptyList();
    }
}
