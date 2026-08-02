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

public class LockChatCommand implements CommandExecutor, TabCompleter {
    private final StaffModerationPlus plugin;

    public LockChatCommand(StaffModerationPlus plugin) { this.plugin = plugin; }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (!sender.hasPermission("staffmod.lockchat")) {
            sender.sendMessage(plugin.getConfigManager().getPrefixed("messages.no-permission"));
            return true;
        }
        boolean locked = !plugin.getChatManager().isChatLocked();
        plugin.getChatManager().setChatLocked(locked);
        Bukkit.broadcast(com.staffmod.utils.Legacy.color("&8[&cStaffMod&8] &7Chat " + (locked ? "&clocked" : "&aunlocked") +
                " &7by " + sender.getName()));
        plugin.getWebhookManager().logWithStaff(
                locked ? WebhookManager.Action.CHAT_LOCK : WebhookManager.Action.CHAT_UNLOCK,
                null, sender.getName());
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                                @NotNull String alias, @NotNull String[] args) {
        return Collections.emptyList();
    }
}
