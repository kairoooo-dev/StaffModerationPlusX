package com.staffmod.managers;

import com.staffmod.StaffModerationPlus;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.time.Instant;
import java.util.*;
import java.util.logging.Level;

public class NoteManager {
    private final StaffModerationPlus plugin;
    private final Map<UUID, List<Note>> notes = new HashMap<>();
    private File storageFile;
    private YamlConfiguration storage;

    public NoteManager(StaffModerationPlus plugin) { this.plugin = plugin; loadStorage(); }

    public void addNote(UUID targetUUID, String targetName, String staffName, String note) {
        notes.computeIfAbsent(targetUUID, k -> new ArrayList<>())
                .add(new Note(UUID.randomUUID(), targetUUID, targetName, staffName, note, Instant.now()));
        saveStorage();
        plugin.getWebhookManager().logWithStaff(WebhookManager.Action.NOTE, targetName,
                staffName, "Note", note, "false");
    }

    public List<Note> getNotes(UUID targetUUID) {
        return notes.getOrDefault(targetUUID, Collections.emptyList());
    }

    public boolean removeNote(UUID noteId) {
        for (List<Note> list : notes.values()) {
            Iterator<Note> it = list.iterator();
            while (it.hasNext()) { if (it.next().getId().equals(noteId)) { it.remove(); saveStorage(); return true; } }
        }
        return false;
    }

    public static class Note {
        private final UUID id; private final UUID targetUUID; private final String targetName;
        private final String staffName; private final String content; private final Instant timestamp;
        public Note(UUID id, UUID targetUUID, String targetName, String staffName, String content, Instant timestamp) {
            this.id = id; this.targetUUID = targetUUID; this.targetName = targetName;
            this.staffName = staffName; this.content = content; this.timestamp = timestamp;
        }
        public UUID getId() { return id; } public UUID getTargetUUID() { return targetUUID; }
        public String getTargetName() { return targetName; } public String getStaffName() { return staffName; }
        public String getContent() { return content; } public Instant getTimestamp() { return timestamp; }
    }

    private void loadStorage() {
        storageFile = new File(plugin.getDataFolder(), "notes.yml");
        if (!storageFile.exists()) { try { storageFile.createNewFile(); } catch (IOException e) {} }
        storage = YamlConfiguration.loadConfiguration(storageFile);
        deserialize();
    }

    public void saveStorage() { serialize(); try { storage.save(storageFile); } catch (IOException e) { plugin.getLogger().log(Level.SEVERE, "Failed to save notes", e); } }

    private void serialize() {
        List<Map<String, Object>> list = new ArrayList<>();
        for (List<Note> noteList : notes.values()) {
            for (Note n : noteList) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", n.id.toString()); m.put("target-uuid", n.targetUUID.toString());
                m.put("target-name", n.targetName); m.put("staff-name", n.staffName);
                m.put("content", n.content); m.put("timestamp", n.timestamp.toEpochMilli());
                list.add(m);
            }
        }
        storage.set("notes", list);
    }

    @SuppressWarnings("unchecked")
    private void deserialize() {
        notes.clear();
        if (!storage.contains("notes")) return;
        for (Map<?, ?> map : storage.getMapList("notes")) {
            Map<String, Object> m = (Map<String, Object>) map;
            Note n = new Note(UUID.fromString((String) m.get("id")),
                    UUID.fromString((String) m.get("target-uuid")),
                    (String) m.get("target-name"), (String) m.get("staff-name"),
                    (String) m.get("content"),
                    Instant.ofEpochMilli(((Number) m.get("timestamp")).longValue()));
            notes.computeIfAbsent(n.targetUUID, k -> new ArrayList<>()).add(n);
        }
    }
}
