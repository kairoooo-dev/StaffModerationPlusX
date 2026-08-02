package com.staffmod.managers;

import com.staffmod.StaffModerationPlus;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class StaffChatManager {
    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacyAmpersand();

    private final StaffModerationPlus plugin;
    private final Set<UUID> staffChatToggled = Collections.newSetFromMap(new ConcurrentHashMap<>());
    private final String format = "&8[&cStaff&8] &7%player%&8: &f%message%";

    public StaffChatManager(StaffModerationPlus plugin) {
        this.plugin = plugin;
    }

    public boolean isToggled(UUID uuid) { return staffChatToggled.contains(uuid); }
    public void toggle(UUID uuid) {
        if (!staffChatToggled.add(uuid)) staffChatToggled.remove(uuid);
    }

    public void sendStaffChat(CommandSender sender, String message) {
        Runnable broadcast = () -> {
            Component msg = LEGACY.deserialize(format
                    .replace("%player%", sender.getName())
                    .replace("%message%", message));
            for (Player staff : Bukkit.getOnlinePlayers()) {
                if (staff.hasPermission("staffmod.staffchat") || staff.hasPermission("staffmod.notify")) {
                    staff.sendMessage(msg);
                }
            }
            Bukkit.getConsoleSender().sendMessage(msg);
        };

        if (Bukkit.isPrimaryThread()) {
            broadcast.run();
        } else {
            Bukkit.getScheduler().runTask(plugin, broadcast);
        }
    }
}
