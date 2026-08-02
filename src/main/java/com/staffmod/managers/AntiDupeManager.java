package com.staffmod.managers;

import com.staffmod.StaffModerationPlus;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

/**
 * Anti-duplication logic.
 *
 * The reliable dupe vector in vanilla Paper is "drop items, then disconnect" (items are
 * stored in the world on disconnect but also restored on reconnect). We detect it by
 * snapshotting the inventory on quit and comparing it against the inventory on the next
 * join: a player can never legitimately GAIN items while offline, so any increase is a
 * dupe attempt and gets rolled back.
 */
public class AntiDupeManager {
    private final StaffModerationPlus plugin;
    private final Map<UUID, InventorySnapshot> baseline = new ConcurrentHashMap<>();
    private final Map<UUID, InventorySnapshot> lastQuit = new ConcurrentHashMap<>();
    private final Map<UUID, Long> lastDropTime = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> dropCount = new ConcurrentHashMap<>();
    private File storageFile;
    private YamlConfiguration storage;
    private boolean enabled;
    private int dropQuitWindow;
    private boolean autoRollback;
    private boolean notifyStaff;
    private boolean rollbackOnJoin;
    private final Object saveLock = new Object();

    private record InventorySnapshot(ItemStack[] contents, ItemStack[] armor, ItemStack[] extra) {}

    public AntiDupeManager(StaffModerationPlus plugin) {
        this.plugin = plugin;
        loadConfig();
        loadStorage();
    }

    public void reload() {
        loadConfig();
    }

    private void loadConfig() {
        var config = plugin.getConfig();
        enabled = config.getBoolean("anti-dupe.enabled", true);
        dropQuitWindow = config.getInt("anti-dupe.drop-quit-window-seconds", 30);
        autoRollback = config.getBoolean("anti-dupe.auto-rollback", true);
        notifyStaff = config.getBoolean("anti-dupe.notify-staff", true);
        rollbackOnJoin = config.getBoolean("anti-dupe.rollback-on-join", true);
    }

    public boolean isEnabled() { return enabled; }

    /** Called on join: compares the current inventory against the last quit snapshot. */
    public void onPlayerJoin(Player player) {
        if (!enabled) return;
        UUID uuid = player.getUniqueId();
        InventorySnapshot quit = lastQuit.remove(uuid);
        InventorySnapshot current = snapshot(player);

        if (quit != null && rollbackOnJoin) {
            Material[] gained = diff(quit, current);
            if (gained.length > 0) {
                if (autoRollback) {
                    rollback(player, quit);
                    current = snapshot(player);
                }
                if (notifyStaff) {
                    notifyStaff("&c[AntiDupe] &f" + player.getName()
                            + " &7joined with " + formatGained(gained)
                            + " &7more than when they left (dupe attempt)."
                            + (autoRollback ? " &7Rolled back." : ""));
                }
            }
        }
        baseline.put(uuid, current);
        dropCount.remove(uuid);
        lastDropTime.remove(uuid);
    }

    /** Called on quit: stores the final inventory state for comparison on the next join. */
    public void onPlayerQuit(Player player) {
        if (!enabled) return;
        UUID uuid = player.getUniqueId();
        baseline.remove(uuid);
        if (checkDropQuit(uuid)) {
            lastQuit.put(uuid, snapshot(player));
            saveStorage();
        } else {
            lastQuit.remove(uuid);
        }
    }

    /** Called shortly after death to re-baseline the inventory. */
    public void refreshBaseline(Player player) {
        if (!enabled) return;
        baseline.put(player.getUniqueId(), snapshot(player));
    }

    public void recordDrop(Player player) {
        if (!enabled) return;
        UUID uuid = player.getUniqueId();
        long now = System.currentTimeMillis();
        Long lastDrop = lastDropTime.get(uuid);

        if (lastDrop != null && (now - lastDrop) < 1000) {
            dropCount.merge(uuid, 1, Integer::sum);
        } else {
            dropCount.put(uuid, 1);
        }
        lastDropTime.put(uuid, now);

        if (dropCount.get(uuid) >= 10) {
            if (notifyStaff) {
                notifyStaff("&c[AntiDupe] &f" + player.getName()
                        + " &7is rapidly dropping items (possible dupe attempt).");
            }
            dropCount.put(uuid, 0);
        }
    }

    private boolean checkDropQuit(UUID uuid) {
        Long lastDrop = lastDropTime.get(uuid);
        if (lastDrop == null) return false;
        return (System.currentTimeMillis() - lastDrop) < (dropQuitWindow * 1000L);
    }

    public void clearPlayerData(UUID uuid) {
        baseline.remove(uuid);
        lastQuit.remove(uuid);
        lastDropTime.remove(uuid);
        dropCount.remove(uuid);
    }

    private InventorySnapshot snapshot(Player player) {
        return new InventorySnapshot(
                copyArray(player.getInventory().getContents()),
                copyArray(player.getInventory().getArmorContents()),
                copyArray(player.getInventory().getExtraContents()));
    }

    private ItemStack[] copyArray(ItemStack[] source) {
        ItemStack[] copy = new ItemStack[source.length];
        for (int i = 0; i < source.length; i++) {
            if (source[i] != null) {
                copy[i] = source[i].clone();
            }
        }
        return copy;
    }

    /** Returns the materials that increased between the two snapshots. */
    private Material[] diff(InventorySnapshot before, InventorySnapshot after) {
        Map<Material, Integer> beforeCounts = new HashMap<>();
        Map<Material, Integer> afterCounts = new HashMap<>();
        addTo(beforeCounts, before.contents());
        addTo(beforeCounts, before.armor());
        addTo(beforeCounts, before.extra());
        addTo(afterCounts, after.contents());
        addTo(afterCounts, after.armor());
        addTo(afterCounts, after.extra());

        List<Material> gained = new ArrayList<>();
        for (Map.Entry<Material, Integer> entry : afterCounts.entrySet()) {
            int prevCount = beforeCounts.getOrDefault(entry.getKey(), 0);
            if (entry.getValue() > prevCount) {
                gained.add(entry.getKey());
            }
        }
        return gained.toArray(new Material[0]);
    }

    private void addTo(Map<Material, Integer> counts, ItemStack[] items) {
        for (ItemStack item : items) {
            if (item != null && item.getType() != Material.AIR) {
                counts.merge(item.getType(), item.getAmount(), Integer::sum);
            }
        }
    }

    private String formatGained(Material[] gained) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < Math.min(gained.length, 5); i++) {
            if (i > 0) sb.append(", ");
            sb.append(gained[i].name());
        }
        if (gained.length > 5) sb.append(" (+").append(gained.length - 5).append(" more)");
        return sb.toString();
    }

    private void rollback(Player player, InventorySnapshot snapshot) {
        player.getInventory().setContents(snapshot.contents());
        player.getInventory().setArmorContents(snapshot.armor());
        player.getInventory().setExtraContents(snapshot.extra());
        player.updateInventory();
        player.sendMessage(com.staffmod.utils.Legacy.color("&c[AntiDupe] &7Your inventory was rolled back (duplicate items detected)."));
    }    private void notifyStaff(String message) {
        Component msg = com.staffmod.utils.Legacy.color(message);
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.hasPermission("staffmod.antidupe.notify")) {
                player.sendMessage(msg);
            }
        }
    }

    public void saveStorage() {
        synchronized (saveLock) {
            storage.set("last-quit", null);
            for (Map.Entry<UUID, InventorySnapshot> entry : lastQuit.entrySet()) {
                String path = "last-quit." + entry.getKey().toString();
                storage.set(path + ".contents", serializeItemArray(entry.getValue().contents()));
                storage.set(path + ".armor", serializeItemArray(entry.getValue().armor()));
                storage.set(path + ".extra", serializeItemArray(entry.getValue().extra()));
            }
            try {
                storage.save(storageFile);
            } catch (IOException e) {
                plugin.getLogger().log(Level.SEVERE, "Failed to save anti-dupe data", e);
            }
        }
    }

    private void loadStorage() {
        storageFile = new File(plugin.getDataFolder(), "anti-dupe-data.yml");
        if (!storageFile.exists()) {
            try {
                storageFile.createNewFile();
            } catch (IOException e) {
                plugin.getLogger().log(Level.SEVERE, "Could not create anti-dupe-data.yml", e);
            }
        }
        storage = YamlConfiguration.loadConfiguration(storageFile);
        lastQuit.clear();
        if (storage.contains("last-quit")) {
            for (String uuidStr : storage.getConfigurationSection("last-quit").getKeys(false)) {
                try {
                    UUID uuid = UUID.fromString(uuidStr);
                    ItemStack[] contents = deserializeItemArray(storage.getMapList("last-quit." + uuidStr + ".contents"));
                    ItemStack[] armor = deserializeItemArray(storage.getMapList("last-quit." + uuidStr + ".armor"));
                    ItemStack[] extra = deserializeItemArray(storage.getMapList("last-quit." + uuidStr + ".extra"));
                    lastQuit.put(uuid, new InventorySnapshot(contents, armor, extra));
                } catch (Exception e) {
                    plugin.getLogger().warning("Failed to load anti-dupe snapshot for " + uuidStr + ": " + e.getMessage());
                }
            }
        }
    }

    private List<Map<String, Object>> serializeItemArray(ItemStack[] items) {
        List<Map<String, Object>> list = new ArrayList<>();
        for (int i = 0; i < items.length; i++) {
            if (items[i] != null && items[i].getType() != Material.AIR) {
                Map<String, Object> itemMap = new LinkedHashMap<>();
                itemMap.put("slot", i);
                itemMap.put("item", items[i].serialize());
                list.add(itemMap);
            }
        }
        return list;
    }

    @SuppressWarnings("unchecked")
    private ItemStack[] deserializeItemArray(List<Map<?, ?>> items) {
        ItemStack[] array = new ItemStack[41];
        for (Map<?, ?> raw : items) {
            try {
                Map<String, Object> itemMap = (Map<String, Object>) raw;
                int slot = ((Number) itemMap.get("slot")).intValue();
                Map<String, Object> serialized = (Map<String, Object>) itemMap.get("item");
                if (slot >= 0 && slot < array.length) {
                    array[slot] = ItemStack.deserialize(serialized);
                }
            } catch (Exception ignored) {
            }
        }
        return array;
    }
}
