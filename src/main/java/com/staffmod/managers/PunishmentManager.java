package com.staffmod.managers;

import com.staffmod.StaffModerationPlus;
import com.staffmod.models.Punishment;
import com.staffmod.models.PunishmentType;
import com.staffmod.utils.DurationParser;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.stream.Collectors;

public class PunishmentManager {
    private final StaffModerationPlus plugin;
    private final Map<UUID, List<Punishment>> punishments = new ConcurrentHashMap<>();
    private final Map<String, List<Punishment>> ipIndex = new ConcurrentHashMap<>();
    private final Map<UUID, Instant> frozenPlayers = new ConcurrentHashMap<>();
    private File storageFile;
    private YamlConfiguration storage;
    private final Object saveLock = new Object();

    public PunishmentManager(StaffModerationPlus plugin) {
        this.plugin = plugin;
        loadStorage();
    }

    private void loadStorage() {
        storageFile = new File(plugin.getDataFolder(), "punishments.yml");
        if (!storageFile.exists()) {
            plugin.saveResource("punishments.yml", false);
        }
        storage = YamlConfiguration.loadConfiguration(storageFile);
        deserializePunishments();
    }

    public void saveStorage() {
        synchronized (saveLock) {
            serializePunishments();
            try {
                storage.save(storageFile);
            } catch (IOException e) {
                plugin.getLogger().log(Level.SEVERE, "Failed to save punishments", e);
            }
        }
    }

    public Punishment punish(PunishmentType type, UUID targetUUID, String targetName,
                             String targetIP, UUID staffUUID, String staffName,
                             String reason, Instant expiresAt) {
        // Deactivate any previous active ban of the same kind so there is only ever one active ban.
        for (Punishment p : getActivePunishments(targetUUID)) {
            if (p.getType() == type) {
                p.pardon("Superseded by a newer " + type.name() + ".");
            }
        }
        Punishment punishment = new Punishment(type, targetUUID, targetName, targetIP,
                staffUUID, staffName, reason, expiresAt);
        punishments.computeIfAbsent(targetUUID, k -> Collections.synchronizedList(new ArrayList<>())).add(punishment);
        if (isIpBan(type) && targetIP != null && !targetIP.isBlank()) {
            ipIndex.computeIfAbsent(targetIP, k -> Collections.synchronizedList(new ArrayList<>())).add(punishment);
        }
        saveStorage();
        logPunishmentAction(punishment, null);
        return punishment;
    }

    private void logPunishmentAction(Punishment p, String pardonReason) {
        boolean isPardon = pardonReason != null;
        WebhookManager.Action action = switch (p.getType()) {
            case BAN -> isPardon ? WebhookManager.Action.UNBAN : WebhookManager.Action.BAN;
            case TEMPBAN -> isPardon ? WebhookManager.Action.UNBAN : WebhookManager.Action.TEMPBAN;
            case BAN_IP -> isPardon ? WebhookManager.Action.UNBAN_IP : WebhookManager.Action.BAN_IP;
            case TEMPBAN_IP -> isPardon ? WebhookManager.Action.UNBAN_IP : WebhookManager.Action.TEMPBAN_IP;
        };
        List<String> f = new ArrayList<>();
        f.add("Reason"); f.add(isPardon ? pardonReason : p.getReason()); f.add("false");
        if (!isPardon && p.getExpiresAt() != null) {
            f.add("Duration"); f.add(DurationParser.formatDuration(p.getCreatedAt(), p.getExpiresAt())); f.add("true");
            f.add("Expires");  f.add(p.getExpiresAt().toString()); f.add("true");
        }
        plugin.getWebhookManager().logWithStaff(action, p.getTargetName(), p.getStaffName(),
                f.toArray(new String[0]));
    }

    private static boolean isIpBan(PunishmentType type) {
        return type == PunishmentType.BAN_IP || type == PunishmentType.TEMPBAN_IP;
    }

    public List<Punishment> getActivePunishments(UUID playerUUID) {
        List<Punishment> list = punishments.get(playerUUID);
        if (list == null) return Collections.emptyList();
        synchronized (list) {
            return list.stream()
                    .filter(p -> p.isActive() && !p.isExpired())
                    .collect(Collectors.toList());
        }
    }

    public Optional<Punishment> getActiveBan(UUID playerUUID) {
        return getActivePunishments(playerUUID).stream()
                .filter(p -> p.getType() == PunishmentType.BAN || p.getType() == PunishmentType.TEMPBAN)
                .findFirst();
    }

    public Optional<Punishment> getActiveIPBan(String ip) {
        List<Punishment> list = ipIndex.get(ip);
        if (list == null) return Optional.empty();
        synchronized (list) {
            return list.stream()
                    .filter(p -> p.isActive() && !p.isExpired())
                    .findFirst();
        }
    }

    public boolean pardon(UUID punishmentId, String reason) {
        for (List<Punishment> list : punishments.values()) {
            synchronized (list) {
                for (Punishment p : list) {
                    if (p.getId().equals(punishmentId) && p.isActive()) {
                        p.pardon(reason);
                        saveStorage();
                        logPunishmentAction(p, reason);
                        return true;
                    }
                }
            }
        }
        return false;
    }

    public void unfreeze(UUID playerUUID) {
        frozenPlayers.remove(playerUUID);
        Player player = Bukkit.getPlayer(playerUUID);
        plugin.getWebhookManager().logWithTarget(WebhookManager.Action.UNFREEZE,
                player != null ? player.getName() : String.valueOf(playerUUID));
    }

    public boolean isFrozen(UUID playerUUID) {
        return frozenPlayers.containsKey(playerUUID);
    }

    public boolean freeze(UUID playerUUID, UUID staffUUID) {
        if (isFrozen(playerUUID)) return false;
        frozenPlayers.put(playerUUID, Instant.now());
        String staffName = staffUUID != null ? nameOf(staffUUID) : "Console";
        Player player = Bukkit.getPlayer(playerUUID);
        plugin.getWebhookManager().logWithStaff(WebhookManager.Action.FREEZE,
                player != null ? player.getName() : String.valueOf(playerUUID),
                staffName);
        return true;
    }

    private static String nameOf(UUID uuid) {
        Player player = Bukkit.getPlayer(uuid);
        if (player != null) return player.getName();
        @SuppressWarnings("deprecation")
        OfflinePlayer offline = Bukkit.getOfflinePlayer(uuid);
        return offline.getName() != null ? offline.getName() : uuid.toString();
    }

    private void deserializePunishments() {
        punishments.clear();
        ipIndex.clear();
        if (!storage.contains("punishments")) return;
        List<Map<?, ?>> serialized = storage.getMapList("punishments");
        for (Map<?, ?> map : serialized) {
            try {
                Punishment p = deserializePunishment((Map<String, Object>) map);
                punishments.computeIfAbsent(p.getTargetUUID(), k -> Collections.synchronizedList(new ArrayList<>())).add(p);
                if (isIpBan(p.getType()) && p.getTargetIP() != null && !p.getTargetIP().isBlank()) {
                    ipIndex.computeIfAbsent(p.getTargetIP(), k -> Collections.synchronizedList(new ArrayList<>())).add(p);
                }
            } catch (Exception e) {
                plugin.getLogger().warning("Failed to deserialize punishment: " + e.getMessage());
            }
        }
    }

    private void serializePunishments() {
        List<Map<String, Object>> serialized = new ArrayList<>();
        for (List<Punishment> list : punishments.values()) {
            synchronized (list) {
                for (Punishment p : list) {
                    serialized.add(serializePunishment(p));
                }
            }
        }
        storage.set("punishments", serialized);
    }

    private Map<String, Object> serializePunishment(Punishment p) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", p.getId().toString());
        map.put("type", p.getType().name());
        map.put("target-uuid", p.getTargetUUID().toString());
        map.put("target-name", p.getTargetName());
        map.put("target-ip", p.getTargetIP() != null ? p.getTargetIP() : "");
        map.put("staff-uuid", p.getStaffUUID() != null ? p.getStaffUUID().toString() : "");
        map.put("staff-name", p.getStaffName());
        map.put("reason", p.getReason());
        map.put("created-at", p.getCreatedAt().toEpochMilli());
        map.put("expires-at", p.getExpiresAt() != null ? p.getExpiresAt().toEpochMilli() : 0);
        map.put("active", p.isActive());
        map.put("pardoned-at", p.getPardonedAt() != null ? p.getPardonedAt().toEpochMilli() : 0);
        map.put("pardon-reason", p.getPardonReason() != null ? p.getPardonReason() : "");
        return map;
    }

    @SuppressWarnings("unchecked")
    private Punishment deserializePunishment(Map<String, Object> map) {
        PunishmentType type = PunishmentType.valueOf((String) map.get("type"));
        UUID targetUUID = UUID.fromString((String) map.get("target-uuid"));
        String targetName = (String) map.get("target-name");
        String targetIP = (String) map.getOrDefault("target-ip", "");
        String staffUUIDValue = (String) map.getOrDefault("staff-uuid", "");
        UUID staffUUID = staffUUIDValue == null || staffUUIDValue.isBlank() ? null : UUID.fromString(staffUUIDValue);
        String staffName = (String) map.get("staff-name");
        String reason = (String) map.get("reason");
        long expiresAtMillis = ((Number) map.getOrDefault("expires-at", 0)).longValue();
        Instant expiresAt = expiresAtMillis > 0 ? Instant.ofEpochMilli(expiresAtMillis) : null;

        Punishment p = new Punishment(type, targetUUID, targetName, targetIP,
                staffUUID, staffName, reason, expiresAt);
        p.setActive((boolean) map.getOrDefault("active", true));
        long pardonedAtMillis = ((Number) map.getOrDefault("pardoned-at", 0)).longValue();
        if (pardonedAtMillis > 0) {
            p.restorePardon(Instant.ofEpochMilli(pardonedAtMillis), (String) map.getOrDefault("pardon-reason", ""));
        }
        return p;
    }

    public List<Punishment> getAllPunishments(UUID playerUUID) {
        List<Punishment> list = punishments.get(playerUUID);
        if (list == null) return Collections.emptyList();
        synchronized (list) {
            return new ArrayList<>(list);
        }
    }

    public List<Punishment> getAllPunishments(String targetName) {
        return punishments.values().stream()
                .flatMap(Collection::stream)
                .filter(p -> p.getTargetName().equalsIgnoreCase(targetName))
                .collect(Collectors.toList());
    }

    public void cleanupExpired() {
        for (List<Punishment> list : punishments.values()) {
            synchronized (list) {
                list.removeIf(p -> p.isActive() && p.isExpired());
            }
        }
        for (List<Punishment> list : ipIndex.values()) {
            synchronized (list) {
                list.removeIf(p -> p.isActive() && p.isExpired());
            }
        }
        punishments.entrySet().removeIf(entry -> entry.getValue().isEmpty());
        ipIndex.entrySet().removeIf(entry -> entry.getValue().isEmpty());
        saveStorage();
    }

    public void reload() {
        saveStorage();
        loadStorage();
    }
}
