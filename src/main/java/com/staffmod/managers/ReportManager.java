package com.staffmod.managers;

import com.staffmod.StaffModerationPlus;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.time.Instant;
import java.util.*;
import java.util.logging.Level;
import java.util.stream.Collectors;

public class ReportManager {
    private final StaffModerationPlus plugin;
    private final List<Report> reports = Collections.synchronizedList(new ArrayList<>());
    private File storageFile;
    private YamlConfiguration storage;

    public ReportManager(StaffModerationPlus plugin) {
        this.plugin = plugin;
        loadStorage();
    }

    public void createReport(Player reporter, String targetName, String reason) {
        reports.add(new Report(UUID.randomUUID(), reporter.getName(), reporter.getUniqueId(),
                targetName, reason, Instant.now(), false));
        saveStorage();
        plugin.getWebhookManager().logWithStaff(WebhookManager.Action.REPORT, targetName,
                reporter.getName(), "Reason", reason, "false");
    }

    public List<Report> getOpenReports() {
        return reports.stream().filter(r -> !r.isClosed()).collect(Collectors.toList());
    }

    public List<Report> getAllReports() {
        return new ArrayList<>(reports);
    }

    public boolean closeReport(UUID id) {
        for (Report r : reports) {
            if (r.id.equals(id) && !r.closed) {
                r.closed = true;
                saveStorage();
                return true;
            }
        }
        return false;
    }

    public static class Report {
        private final UUID id;
        private final String reporterName;
        private final UUID reporterUUID;
        private final String targetName;
        private final String reason;
        private final Instant timestamp;
        private boolean closed;

        public Report(UUID id, String reporterName, UUID reporterUUID, String targetName,
                      String reason, Instant timestamp, boolean closed) {
            this.id = id;
            this.reporterName = reporterName;
            this.reporterUUID = reporterUUID;
            this.targetName = targetName;
            this.reason = reason;
            this.timestamp = timestamp;
            this.closed = closed;
        }

        public UUID getId() { return id; }
        public String getReporterName() { return reporterName; }
        public UUID getReporterUUID() { return reporterUUID; }
        public String getTargetName() { return targetName; }
        public String getReason() { return reason; }
        public Instant getTimestamp() { return timestamp; }
        public boolean isClosed() { return closed; }
    }

    private void loadStorage() {
        storageFile = new File(plugin.getDataFolder(), "reports.yml");
        if (!storageFile.exists()) {
            try { storageFile.createNewFile(); } catch (IOException e) { plugin.getLogger().log(Level.SEVERE, "Failed to create reports.yml", e); }
        }
        storage = YamlConfiguration.loadConfiguration(storageFile);
        deserialize();
    }

    public void saveStorage() {
        serialize();
        try { storage.save(storageFile); }
        catch (IOException e) { plugin.getLogger().log(Level.SEVERE, "Failed to save reports", e); }
    }

    private void serialize() {
        List<Map<String, Object>> list = new ArrayList<>();
        for (Report r : reports) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", r.id.toString());
            m.put("reporter-name", r.reporterName);
            m.put("reporter-uuid", r.reporterUUID.toString());
            m.put("target", r.targetName);
            m.put("reason", r.reason);
            m.put("timestamp", r.timestamp.toEpochMilli());
            m.put("closed", r.closed);
            list.add(m);
        }
        storage.set("reports", list);
    }

    @SuppressWarnings("unchecked")
    private void deserialize() {
        reports.clear();
        if (!storage.contains("reports")) return;
        for (Map<?, ?> map : storage.getMapList("reports")) {
            Map<String, Object> m = (Map<String, Object>) map;
            reports.add(new Report(
                    UUID.fromString((String) m.get("id")),
                    (String) m.get("reporter-name"),
                    UUID.fromString((String) m.get("reporter-uuid")),
                    (String) m.get("target"),
                    (String) m.get("reason"),
                    Instant.ofEpochMilli(((Number) m.get("timestamp")).longValue()),
                    (boolean) m.getOrDefault("closed", false)
            ));
        }
    }
}
