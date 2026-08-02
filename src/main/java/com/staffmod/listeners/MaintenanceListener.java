package com.staffmod.listeners;

import com.staffmod.StaffModerationPlus;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.server.ServerListPingEvent;

public class MaintenanceListener implements Listener {
    private final StaffModerationPlus plugin;

    public MaintenanceListener(StaffModerationPlus plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onServerListPing(ServerListPingEvent event) {
        if (!plugin.getMaintenanceManager().isMaintenanceMode()) return;
        event.setMotd(plugin.getMaintenanceManager().getMaintenanceMOTD().replace("&", "\u00a7"));
        event.setMaxPlayers(0);
    }
}
