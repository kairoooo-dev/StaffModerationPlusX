package com.staffmod.managers;

import com.staffmod.StaffModerationPlus;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.stream.Collectors;

public class AltManager {
    public static final int MAX_IPS_PER_PLAYER = 10;

    private final StaffModerationPlus plugin;
    private final Map<UUID, AltRecord> records = new ConcurrentHashMap<>();
    private File storageFile;
    private YamlConfiguration storage;
    private final Object saveLock = new Object();
    private boolean enabled;

    public AltManager(StaffModerationPlus plugin) {
        this.plugin = plugin;
        this.enabled = plugin.getConfig().getBoolean("alts.track-ips", true);
        loadStorage();
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void reload() {
        enabled = plugin.getConfig().getBoolean("alts.track-ips", true);
        loadStorage();
    }

    public void recordLogin(UUID uuid, String name, String ip) {
        if (!enabled || uuid == null || ip == null || ip.isBlank()) return;
        AltRecord record = records.computeIfAbsent(uuid, k -> new AltRecord(uuid, name));
        record.lastName = name;
        record.lastSeen = System.currentTimeMillis();
        if (record.firstSeen == 0) {
            record.firstSeen = record.lastSeen;
        }
        record.lastLogout = 0;
        if (record.ips.add(ip) || record.lastNameChanged(name)) {
            while (record.ips.size() > MAX_IPS_PER_PLAYER) {
                record.ips.remove(record.ips.iterator().next());
            }
            saveStorage();
        }
    }

    public void recordLogout(UUID uuid) {
        if (!enabled || uuid == null) return;
        AltRecord record = records.get(uuid);
        if (record == null) return;
        record.lastSeen = System.currentTimeMillis();
        record.lastLogout = record.lastSeen;
        saveStorage();
    }

    /** Returns every player who has shared an IP with the given player at some point. */
    public List<AltRecord> findAlts(UUID uuid) {
        AltRecord target = records.get(uuid);
        if (target == null || target.ips.isEmpty()) return Collections.emptyList();
        Set<String> targetIps = target.ips;
        return records.values().stream()
                .filter(record -> !record.uuid.equals(uuid))
                .filter(record -> record.ips.stream().anyMatch(targetIps::contains))
                .sorted(Comparator.comparingLong(r -> -r.lastSeen))
                .collect(Collectors.toList());
    }

    public AltRecord getRecord(UUID uuid) {
        return records.get(uuid);
    }

    /** Returns the most recently seen record whose stored name matches. */
    public AltRecord getRecordByName(String name) {
        if (name == null) return null;
        AltRecord best = null;
        for (AltRecord record : records.values()) {
            if (record.lastName != null && record.lastName.equalsIgnoreCase(name)) {
                if (best == null || record.lastSeen > best.lastSeen) {
                    best = record;
                }
            }
        }
        return best;
    }

    public List<AltRecord> findAllByIp(String ip) {
        return records.values().stream()
                .filter(record -> record.ips.contains(ip))
                .sorted(Comparator.comparingLong(r -> -r.lastSeen))
                .collect(Collectors.toList());
    }

    public static final class AltRecord {
        private final UUID uuid;
        private String lastName;
        private long lastSeen;
        private long firstSeen;
        private long lastLogout;
        private final Set<String> ips = new LinkedHashSet<>();

        private AltRecord(UUID uuid, String lastName) {
            this.uuid = uuid;
            this.lastName = lastName;
        }

        private boolean lastNameChanged(String newName) {
            if (lastName == null) return newName != null;
            return !lastName.equals(newName);
        }

        public UUID getUUID() { return uuid; }
        public String getLastName() { return lastName; }
        public long getLastSeen() { return lastSeen; }
        public long getFirstSeen() { return firstSeen; }
        public long getLastLogout() { return lastLogout; }
        public String getLastIP() {
            if (ips.isEmpty()) return null;
            String last = null;
            for (String ip : ips) last = ip;
            return last;
        }
        public Set<String> getIPs() { return Collections.unmodifiableSet(ips); }
    }

    private void loadStorage() {
        storageFile = new File(plugin.getDataFolder(), "alts.yml");
        if (!storageFile.exists()) {
            try {
                storageFile.createNewFile();
            } catch (IOException e) {
                plugin.getLogger().log(Level.SEVERE, "Could not create alts.yml", e);
            }
        }
        storage = YamlConfiguration.loadConfiguration(storageFile);
        records.clear();
        if (storage.contains("alts")) {
            for (String uuidStr : storage.getConfigurationSection("alts").getKeys(false)) {
                try {
                    UUID uuid = UUID.fromString(uuidStr);
                    String name = storage.getString("alts." + uuidStr + ".name", "Unknown");
                    long lastSeen = storage.getLong("alts." + uuidStr + ".last-seen", 0);
                    long firstSeen = storage.getLong("alts." + uuidStr + ".first-seen", lastSeen);
                    long lastLogout = storage.getLong("alts." + uuidStr + ".last-logout", 0);
                    List<String> ips = storage.getStringList("alts." + uuidStr + ".ips");
                    if (ips.isEmpty()) continue;
                    AltRecord record = new AltRecord(uuid, name);
                    record.lastSeen = lastSeen;
                    record.firstSeen = firstSeen;
                    record.lastLogout = lastLogout;
                    record.ips.addAll(ips);
                    records.put(uuid, record);
                } catch (Exception e) {
                    plugin.getLogger().warning("Failed to load alt record " + uuidStr + ": " + e.getMessage());
                }
            }
        }
    }

    public void saveStorage() {
        if (!enabled) return;
        synchronized (saveLock) {
            storage.set("alts", null);
            for (AltRecord record : records.values()) {
                String path = "alts." + record.uuid.toString();
                storage.set(path + ".name", record.lastName);
                storage.set(path + ".last-seen", record.lastSeen);
                storage.set(path + ".first-seen", record.firstSeen);
                storage.set(path + ".last-logout", record.lastLogout);
                storage.set(path + ".ips", new ArrayList<>(record.ips));
            }
            try {
                storage.save(storageFile);
            } catch (IOException e) {
                plugin.getLogger().log(Level.SEVERE, "Failed to save alts.yml", e);
            }
        }
    }
}
