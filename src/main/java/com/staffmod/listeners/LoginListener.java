package com.staffmod.listeners;

import com.staffmod.StaffModerationPlus;
import com.staffmod.managers.MaintenanceManager;
import com.staffmod.managers.PunishmentManager;
import com.staffmod.models.Punishment;
import com.staffmod.utils.DurationParser;
import net.kyori.adventure.text.Component;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerLoginEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Optional;

public class LoginListener implements Listener {
    private final StaffModerationPlus plugin;

    public LoginListener(StaffModerationPlus plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        PunishmentManager pm = plugin.getPunishmentManager();

        Optional<Punishment> ban = pm.getActiveBan(event.getUniqueId());
        if (ban.isPresent()) {
            Punishment p = ban.get();
            String msg;
            if (p.isPermanent()) {
                msg = plugin.getConfigManager().getKickMessage("punishments.ban-kick",
                        "reason", p.getReason());
            } else {
                String duration = DurationParser.formatDuration(p.getCreatedAt(), p.getExpiresAt());
                msg = plugin.getConfigManager().getKickMessage("punishments.tempban-kick",
                        "reason", p.getReason(), "duration", duration,
                        "expires", p.getExpiresAt().toString());
            }
            event.disallow(AsyncPlayerPreLoginEvent.Result.KICK_BANNED,
                    com.staffmod.utils.Legacy.section(msg));
            return;
        }

        String ip = event.getAddress().getHostAddress();
        Optional<Punishment> ipBan = pm.getActiveIPBan(ip);
        if (ipBan.isPresent()) {
            Punishment p = ipBan.get();
            String msg;
            if (p.isPermanent()) {
                msg = plugin.getConfigManager().getKickMessage("punishments.banip-kick",
                        "reason", p.getReason());
            } else {
                String duration = DurationParser.formatDuration(p.getCreatedAt(), p.getExpiresAt());
                msg = plugin.getConfigManager().getKickMessage("punishments.tempban-kick",
                        "reason", p.getReason(), "duration", duration,
                        "expires", p.getExpiresAt().toString());
            }
            event.disallow(AsyncPlayerPreLoginEvent.Result.KICK_BANNED,
                    com.staffmod.utils.Legacy.section(msg));
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onLogin(PlayerLoginEvent event) {
        MaintenanceManager mm = plugin.getMaintenanceManager();
        if (mm.isMaintenanceMode()) {
            if (!event.getPlayer().hasPermission("staffmod.bypass")
                    && !mm.isWhitelisted(event.getPlayer().getUniqueId())) {
                String msg = plugin.getConfigManager().getKickMessage("maintenance.kick-message");
                event.disallow(PlayerLoginEvent.Result.KICK_WHITELIST,
                        com.staffmod.utils.Legacy.section(msg));
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        plugin.getVanishManager().handleJoin(event.getPlayer());
        String ip = event.getPlayer().getAddress() != null
                ? event.getPlayer().getAddress().getAddress().getHostAddress()
                : null;
        if (ip != null) {
            plugin.getAltManager().recordLogin(
                    event.getPlayer().getUniqueId(), event.getPlayer().getName(), ip);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        plugin.getVanishManager().handleQuit(event.getPlayer());
        plugin.getAltManager().recordLogout(event.getPlayer().getUniqueId());
        plugin.getSocialSpyManager().handleQuit(event.getPlayer().getUniqueId());
    }
}
