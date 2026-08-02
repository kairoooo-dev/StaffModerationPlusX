package com.staffmod.models;

import java.time.Instant;
import java.util.UUID;

public class Punishment {
    private final UUID id;
    private final PunishmentType type;
    private final UUID targetUUID;
    private final String targetName;
    private final String targetIP;
    private final UUID staffUUID;
    private final String staffName;
    private final String reason;
    private final Instant createdAt;
    private final Instant expiresAt;
    private boolean active;
    private Instant pardonedAt;
    private String pardonReason;

    public Punishment(PunishmentType type, UUID targetUUID, String targetName, String targetIP,
                      UUID staffUUID, String staffName, String reason, Instant expiresAt) {
        this.id = UUID.randomUUID();
        this.type = type;
        this.targetUUID = targetUUID;
        this.targetName = targetName;
        this.targetIP = targetIP;
        this.staffUUID = staffUUID;
        this.staffName = staffName;
        this.reason = reason;
        this.createdAt = Instant.now();
        this.expiresAt = expiresAt;
        this.active = true;
    }

    public UUID getId() { return id; }
    public PunishmentType getType() { return type; }
    public UUID getTargetUUID() { return targetUUID; }
    public String getTargetName() { return targetName; }
    public String getTargetIP() { return targetIP; }
    public UUID getStaffUUID() { return staffUUID; }
    public String getStaffName() { return staffName; }
    public String getReason() { return reason; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getExpiresAt() { return expiresAt; }
    public boolean isActive() { return active; }
    public boolean isExpired() { return expiresAt != null && Instant.now().isAfter(expiresAt); }
    public boolean isPermanent() { return expiresAt == null; }
    public Instant getPardonedAt() { return pardonedAt; }
    public String getPardonReason() { return pardonReason; }

    public void pardon(String reason) {
        this.active = false;
        this.pardonedAt = Instant.now();
        this.pardonReason = reason;
    }

    public void restorePardon(Instant pardonedAt, String reason) {
        this.active = false;
        this.pardonedAt = pardonedAt;
        this.pardonReason = reason;
    }

    public void setActive(boolean active) { this.active = active; }
}
