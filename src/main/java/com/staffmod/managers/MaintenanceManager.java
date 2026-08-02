package com.staffmod.managers;

import com.staffmod.StaffModerationPlus;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

public class MaintenanceManager {
    private final StaffModerationPlus plugin;
    private boolean maintenanceMode = false;
    private final Map<UUID, String> whitelisted = new ConcurrentHashMap<>();
    private File storageFile;
    private YamlConfiguration storage;
    private final Object saveLock = new Object();

    public MaintenanceManager(StaffModerationPlus plugin) {
        this.plugin = plugin;
        loadStorage();
    }

    public boolean isMaintenanceMode() { return maintenanceMode; }

    public void setMaintenanceMode(boolean enabled) {
        this.maintenanceMode = enabled;
        saveStorage();
        if (enabled) {
            String kickMsg = plugin.getConfigManager().getKickMessage("maintenance.kick-message");
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (!player.hasPermission("staffmod.bypass") && !isWhitelisted(player.getUniqueId())) {
                    player.kick(com.staffmod.utils.Legacy.section(kickMsg));
                }
            }
        }
    }

    public boolean isWhitelisted(UUID uuid) {
        return whitelisted.containsKey(uuid);
    }

    public void addWhitelisted(UUID uuid, String name) {
        whitelisted.put(uuid, name);
        saveStorage();
    }

    public void removeWhitelisted(UUID uuid) {
        whitelisted.remove(uuid);
        saveStorage();
    }

    public Map<UUID, String> getWhitelisted() {
        return whitelisted;
    }

    public String getMaintenanceMOTD() {
        String motd = plugin.getConfig().getString("maintenance.motd",
                "&c&lMAINTENANCE MODE &7- &f%server%");
        return motd.replace("%server%", Bukkit.getServer().getName())
                .replace("&", "\u00a7");
    }

    private void loadStorage() {
        storageFile = new File(plugin.getDataFolder(), "maintenance.yml");
        if (!storageFile.exists()) {
            try {
                storageFile.createNewFile();
            } catch (IOException e) {
                plugin.getLogger().log(Level.SEVERE, "Could not create maintenance.yml", e);
            }
        }
        storage = YamlConfiguration.loadConfiguration(storageFile);
        maintenanceMode = storage.getBoolean("maintenance-mode", false);
        whitelisted.clear();
        if (storage.contains("whitelist")) {
            for (String uuidStr : storage.getConfigurationSection("whitelist").getKeys(false)) {
                try {
                    whitelisted.put(UUID.fromString(uuidStr),
                            storage.getString("whitelist." + uuidStr, "Unknown"));
                } catch (Exception ignored) {
                }
            }
        }
    }

    public void saveStorage() {
        synchronized (saveLock) {
            storage.set("maintenance-mode", maintenanceMode);
            storage.set("whitelist", null);
            for (Map.Entry<UUID, String> entry : whitelisted.entrySet()) {
                storage.set("whitelist." + entry.getKey().toString(), entry.getValue());
            }
            try {
                storage.save(storageFile);
            } catch (IOException e) {
                plugin.getLogger().log(Level.SEVERE, "Failed to save maintenance.yml", e);
            }
        }
    }
}
