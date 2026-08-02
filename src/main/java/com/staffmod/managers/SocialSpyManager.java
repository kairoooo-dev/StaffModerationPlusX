package com.staffmod.managers;

import com.staffmod.StaffModerationPlus;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class SocialSpyManager {
    private final StaffModerationPlus plugin;
    private final Set<UUID> spies = Collections.newSetFromMap(new ConcurrentHashMap<>());

    public SocialSpyManager(StaffModerationPlus plugin) {
        this.plugin = plugin;
    }

    public boolean isSpying(UUID uuid) {
        return spies.contains(uuid);
    }

    /** @return true if the spy state changed. */
    public boolean toggle(UUID uuid) {
        if (!spies.add(uuid)) {
            spies.remove(uuid);
            return false;
        }
        return true;
    }

    public void handleQuit(UUID uuid) {
        spies.remove(uuid);
    }

    public boolean hasSpies() {
        return !spies.isEmpty();
    }

    public Set<UUID> getSpies() {
        return Collections.unmodifiableSet(spies);
    }

    public void sendSpy(Component message) {
        if (spies.isEmpty()) return;
        Runnable task = () -> {
            for (Player spy : Bukkit.getOnlinePlayers()) {
                if (spies.contains(spy.getUniqueId())) {
                    spy.sendMessage(message);
                }
            }
            Bukkit.getConsoleSender().sendMessage(message);
        };
        if (Bukkit.isPrimaryThread()) {
            task.run();
        } else {
            Bukkit.getScheduler().runTask(plugin, task);
        }
    }
}
