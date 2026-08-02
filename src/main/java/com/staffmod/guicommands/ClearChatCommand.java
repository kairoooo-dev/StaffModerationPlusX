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

import java.util.Collections;
import java.util.List;
import com.staffmod.managers.WebhookManager;

public class ClearChatCommand implements CommandExecutor, TabCompleter {
    private final StaffModerationPlus plugin;

    public ClearChatCommand(StaffModerationPlus plugin) { this.plugin = plugin; }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (!sender.hasPermission("staffmod.clearchat")) {
            sender.sendMessage(plugin.getConfigManager().getPrefixed("messages.no-permission"));
            return true;
        }
        for (int i = 0; i < 100; i++) Bukkit.broadcast(Component.text(""));
        Bukkit.broadcast(com.staffmod.utils.Legacy.color("&8[&cStaffMod&8] &7Chat cleared by " + sender.getName()));
        plugin.getWebhookManager().logWithStaff(WebhookManager.Action.CHAT_CLEAR,
                null, sender.getName());
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                                @NotNull String alias, @NotNull String[] args) {
        return Collections.emptyList();
    }
}
