package com.staffmod.utils;

import com.staffmod.StaffModerationPlus;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public final class StaffNotify {
    private StaffNotify() {}

    /** Sends a message to every player with staffmod.notify and the console. */
    public static void notifyStaff(StaffModerationPlus plugin, String legacyMessage) {
        Component msg = Legacy.color(legacyMessage);
        for (Player staff : Bukkit.getOnlinePlayers()) {
            if (staff.hasPermission("staffmod.notify")) {
                staff.sendMessage(msg);
            }
        }
        Bukkit.getConsoleSender().sendMessage(msg);
    }
}
