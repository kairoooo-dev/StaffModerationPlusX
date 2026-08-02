package com.staffmod.managers;

import com.staffmod.StaffModerationPlus;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.time.Instant;
import java.util.*;
import java.util.logging.Level;
import java.util.stream.Collectors;

public class WarningManager {
    private final StaffModerationPlus plugin;
    private final Map<UUID, List<Warning>> warnings = new HashMap<>();
    private File storageFile;
    private YamlConfiguration storage;

    public WarningManager(StaffModerationPlus plugin) {
        this.plugin = plugin;
        loadStorage();
    }

    public void warn(UUID targetUUID, String targetName, UUID staffUUID, String staffName, String reason) {
        warnings.computeIfAbsent(targetUUID, k -> new ArrayList<>())
                .add(new Warning(UUID.randomUUID(), targetUUID, targetName, staffUUID, staffName, reason, Instant.now()));
        saveStorage();
        plugin.getWebhookManager().logWithStaff(WebhookManager.Action.WARN, targetName,
                staffName, "Reason", reason, "false");
    }

    public List<Warning> getWarnings(UUID targetUUID) {
        return warnings.getOrDefault(targetUUID, Collections.emptyList());
    }

    public List<Warning> getAllWarnings() {
        return warnings.values().stream().flatMap(Collection::stream).collect(Collectors.toList());
    }

    public boolean removeWarning(UUID warningId) {
        for (List<Warning> list : warnings.values()) {
            Iterator<Warning> it = list.iterator();
            while (it.hasNext()) {
                if (it.next().getId().equals(warningId)) { it.remove(); saveStorage(); return true; }
            }
        }
        return false;
    }

    public static class Warning {
        private final UUID id;
        private final UUID targetUUID;
        private final String targetName;
        private final UUID staffUUID;
        private final String staffName;
        private final String reason;
        private final Instant timestamp;

        public Warning(UUID id, UUID targetUUID, String targetName, UUID staffUUID,
                       String staffName, String reason, Instant timestamp) {
            this.id = id; this.targetUUID = targetUUID; this.targetName = targetName;
            this.staffUUID = staffUUID; this.staffName = staffName; this.reason = reason; this.timestamp = timestamp;
        }

        public UUID getId() { return id; }
        public UUID getTargetUUID() { return targetUUID; }
        public String getTargetName() { return targetName; }
        public String getStaffName() { return staffName; }
        public String getReason() { return reason; }
        public Instant getTimestamp() { return timestamp; }
    }

    private void loadStorage() {
        storageFile = new File(plugin.getDataFolder(), "warnings.yml");
        if (!storageFile.exists()) { try { storageFile.createNewFile(); } catch (IOException e) {} }
        storage = YamlConfiguration.loadConfiguration(storageFile);
        deserialize();
    }

    public void saveStorage() { serialize(); try { storage.save(storageFile); } catch (IOException e) { plugin.getLogger().log(Level.SEVERE, "Failed to save warnings", e); } }

    private void serialize() {
        List<Map<String, Object>> list = new ArrayList<>();
        for (List<Warning> warnList : warnings.values()) {
            for (Warning w : warnList) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", w.id.toString()); m.put("target-uuid", w.targetUUID.toString());
                m.put("target-name", w.targetName);
                m.put("staff-uuid", w.staffUUID != null ? w.staffUUID.toString() : "");
                m.put("staff-name", w.staffName); m.put("reason", w.reason);
                m.put("timestamp", w.timestamp.toEpochMilli());
                list.add(m);
            }
        }
        storage.set("warnings", list);
    }

    @SuppressWarnings("unchecked")
    private void deserialize() {
        warnings.clear();
        if (!storage.contains("warnings")) return;
        for (Map<?, ?> map : storage.getMapList("warnings")) {
            Map<String, Object> m = (Map<String, Object>) map;
            String staffUUIDValue = (String) m.getOrDefault("staff-uuid", "");
            UUID staffUUID = staffUUIDValue == null || staffUUIDValue.isBlank() ? null : UUID.fromString(staffUUIDValue);
            Warning w = new Warning(UUID.fromString((String) m.get("id")),
                    UUID.fromString((String) m.get("target-uuid")),
                    (String) m.get("target-name"),
                    staffUUID,
                    (String) m.get("staff-name"),
                    (String) m.get("reason"),
                    Instant.ofEpochMilli(((Number) m.get("timestamp")).longValue()));
            warnings.computeIfAbsent(w.targetUUID, k -> new ArrayList<>()).add(w);
        }
    }
}
