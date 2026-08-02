package com.staffmod.managers;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class VanishManager {
    private final Set<UUID> vanished = ConcurrentHashMap.newKeySet();

    public boolean isVanished(UUID uuid) { return vanished.contains(uuid); }

    public void setVanished(Player player, boolean vanish) {
        if (vanish) {
            vanished.add(player.getUniqueId());
            for (Player online : Bukkit.getOnlinePlayers()) {
                if (!canSeeVanish(online)) {
                    online.hidePlayer(player);
                }
            }
        } else {
            vanished.remove(player.getUniqueId());
            for (Player online : Bukkit.getOnlinePlayers()) {
                online.showPlayer(player);
            }
        }
    }

    public void toggle(Player player) {
        setVanished(player, !isVanished(player.getUniqueId()));
    }

    /** Hides all vanished players from a newly joined player. */
    public void handleJoin(Player joined) {
        if (canSeeVanish(joined)) return;
        for (UUID uuid : vanished) {
            Player vanishedPlayer = Bukkit.getPlayer(uuid);
            if (vanishedPlayer != null) {
                joined.hidePlayer(vanishedPlayer);
            }
        }
    }

    /** Cleans up the vanished set when a vanished player leaves. */
    public void handleQuit(Player quitter) {
        if (vanished.remove(quitter.getUniqueId())) {
            for (Player online : Bukkit.getOnlinePlayers()) {
                online.showPlayer(quitter);
            }
        }
    }

    private boolean canSeeVanish(Player player) {
        return player.hasPermission("staffmod.notify") || player.hasPermission("staffmod.vanish.see");
    }
}
