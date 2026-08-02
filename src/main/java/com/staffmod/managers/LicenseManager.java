package com.staffmod.managers;

import com.staffmod.StaffModerationPlus;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.logging.Level;

/**
 * Manages plugin licensing. The plugin requires a valid license to operate.
 * License is stored in license.yaml in the plugin data folder.
 */
public class LicenseManager {
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final StaffModerationPlus plugin;
    private File licenseFile;
    private YamlConfiguration licenseConfig;

    private String licenseKey = "";
    private String holder = "";
    private String server = "";
    private LocalDate expiresAt = null;
    private List<String> features = new ArrayList<>();
    private boolean valid = false;
    private String invalidReason = "";

    public LicenseManager(StaffModerationPlus plugin) {
        this.plugin = plugin;
    }

    /**
     * Load and validate the license. Call this during onEnable.
     * @return true if the license is valid
     */
    public boolean load() {
        licenseFile = new File(plugin.getDataFolder(), "license.yml");

        // Create default license file if it doesn't exist
        if (!licenseFile.exists()) {
            plugin.getDataFolder().mkdirs();
            plugin.saveResource("license.yml", false);
        }

        licenseConfig = YamlConfiguration.loadConfiguration(licenseFile);

        // Read fields
        licenseKey = licenseConfig.getString("license.key", "");
        holder = licenseConfig.getString("license.holder", "");
        server = licenseConfig.getString("license.server", "");
        String expiresStr = licenseConfig.getString("license.expires", "never");
        features = licenseConfig.getStringList("license.features");
        if (features.isEmpty()) {
            String single = licenseConfig.getString("license.features", "all");
            if (single != null) features = List.of(single);
        }

        // Validate
        valid = true;
        invalidReason = "";

        // 1. Key must not be empty
        if (licenseKey == null || licenseKey.isBlank() || licenseKey.equals("XXXXX-XXXXX-XXXXX-XXXXX-XXXXX")) {
            valid = false;
            invalidReason = "No license key set. Get one from the developer.";
            return false;
        }

        // 2. Key format: CROWZ-XXXXX-XXXXX-XXXXX or XXXXX-XXXXX-XXXXX-XXXXX-XXXXX
        String normalized = licenseKey.toUpperCase().trim();
        boolean validFormat = normalized.matches("CROWZ-[A-Z0-9]{5}(-[A-Z0-9]{5}){2}")
                || normalized.matches("[A-Z0-9]{5}(-[A-Z0-9]{5}){4}");
        if (!validFormat) {
            valid = false;
            invalidReason = "Invalid license key format.";
            return false;
        }

        // 3. Check expiry
        if (expiresStr != null && !expiresStr.equalsIgnoreCase("never")) {
            try {
                expiresAt = LocalDate.parse(expiresStr, DATE_FMT);
                if (LocalDate.now().isAfter(expiresAt)) {
                    valid = false;
                    invalidReason = "License expired on " + expiresAt.format(DATE_FMT) + ".";
                    return false;
                }
            } catch (Exception e) {
                plugin.getLogger().warning("Invalid license expiry date: " + expiresStr);
            }
        }

        // 4. Check server IP (optional, only if set)
        if (server != null && !server.isBlank()) {
            String actualIp = getServerIp();
            if (actualIp != null && !actualIp.equalsIgnoreCase(server)) {
                // Soft check: warn but don't block (IPs can change)
                plugin.getLogger().warning("License server mismatch: expected " + server + ", got " + actualIp);
            }
        }

        // 5. Validate checksum (simple hash-based validation)
        String storedChecksum = licenseConfig.getString("license.checksum", "");
        if (storedChecksum != null && !storedChecksum.isBlank()) {
            String expectedChecksum = generateChecksum(licenseKey, holder, server);
            if (!storedChecksum.equals(expectedChecksum)) {
                // Checksum mismatch — key may have been tampered with
                plugin.getLogger().warning("License checksum mismatch. Key may have been modified.");
            }
        }

        plugin.getLogger().info("License validated for: " + holder);
        return true;
    }

    /** @return true if the license is valid */
    public boolean isValid() {
        return valid;
    }

    /** @return reason the license is invalid, or empty if valid */
    public String getInvalidReason() {
        return invalidReason;
    }

    /** @return the license key */
    public String getKey() {
        return licenseKey;
    }

    /** @return the license holder name */
    public String getHolder() {
        return holder;
    }

    /** @return the registered server address */
    public String getServer() {
        return server;
    }

    /** @return expiry date, or null if lifetime */
    public LocalDate getExpiresAt() {
        return expiresAt;
    }

    /** @return days until expiry, or -1 if lifetime */
    public long getDaysUntilExpiry() {
        if (expiresAt == null) return -1;
        return ChronoUnit.DAYS.between(LocalDate.now(), expiresAt);
    }

    /** @return the allowed features list */
    public List<String> getFeatures() {
        return features;
    }

    /** @return true if the license includes a specific feature */
    public boolean hasFeature(String feature) {
        return features.contains("all") || features.contains(feature.toLowerCase());
    }

    /** @return a formatted status string */
    public String getStatus() {
        if (!valid) return "§cInvalid: " + invalidReason;
        StringBuilder sb = new StringBuilder();
        sb.append("§aValid");
        sb.append(" §7| §f").append(holder);
        if (expiresAt != null) {
            long days = getDaysUntilExpiry();
            sb.append(" §7| §fExpires: §e").append(expiresAt.format(DATE_FMT));
            if (days <= 7) sb.append(" §c(").append(days).append(" days left)");
        } else {
            sb.append(" §7| §aLifetime");
        }
        return sb.toString();
    }

    /** Generate a simple checksum for tamper detection. */
    public static String generateChecksum(String key, String holder, String server) {
        String raw = key + "|" + holder + "|" + server + "|StaffModerationPlus";
        int hash = raw.hashCode();
        return Integer.toHexString(hash);
    }

    /** Reload the license from disk. */
    public void reload() {
        load();
    }

    /** Reload with a new key (writes to config first). */
    public void reloadWithKey(String key) {
        if (licenseConfig == null) {
            licenseConfig = YamlConfiguration.loadConfiguration(licenseFile);
        }
        licenseConfig.set("license.key", key);
        try {
            licenseConfig.save(licenseFile);
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, "Failed to save license.yml", e);
        }
        load();
    }

    private String getServerIp() {
        try {
            return java.net.InetAddress.getLocalHost().getHostAddress();
        } catch (Exception e) {
            return null;
        }
    }
}
