package com.staffmod.gui;

import com.staffmod.StaffModerationPlus;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public class StaffGUI {
    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacyAmpersand();
    public static final String MAIN_TITLE = "Staff Control Center";
    public static final String CHAT_TITLE = "Chat Management";
    public static final String PLAYER_INFO_TITLE = "Player Details";

    public static void openMainMenu(StaffModerationPlus plugin, Player staff) {
        Inventory inv = Bukkit.createInventory(null, 54, Component.text(MAIN_TITLE));

        fillFrame(inv);
        setItem(inv, 4, Material.NETHER_STAR, "&c&lStaffModeration+", "&7Version " + plugin.getDescription().getVersion(), "&7Welcome, " + staff.getName());

        // Central Hub
        setItem(inv, 10, Material.PLAYER_HEAD, "&c&lPlayer Hub", "&7Manage specific players", "&eClick to select target");
        setItem(inv, 11, Material.ICE, "&b&lFreeze Tool", "&7Quickly freeze/unfreeze");
        setItem(inv, 12, Material.IRON_SWORD, "&e&lQuick Kick", "&7Instantly kick a player");
        setItem(inv, 13, Material.BOOK, "&6&lWarnings", "&7Manage player warnings");
        setItem(inv, 14, Material.WRITABLE_BOOK, "&e&lHistory", "&7Check punishment logs");
        setItem(inv, 15, Material.CHEST, "&7&lAlts Search", "&7Check for alternative accounts");
        setItem(inv, 16, Material.NAME_TAG, "&d&lStaff Notes", "&7Add or view notes");

        // System Controls
        setItem(inv, 19, Material.REDSTONE_BLOCK, "&c&lMaintenance", "&7Status: " + (plugin.getMaintenanceManager().isMaintenanceMode() ? "&aEnabled" : "&cDisabled"));
        setItem(inv, 20, Material.PAPER, "&d&lChat Controls", "&7Lock, Slow, Clear");
        setItem(inv, 21, Material.ENDER_EYE, "&3&lVanish", "&7Current: " + (plugin.getVanishManager().isVanished(staff.getUniqueId()) ? "&aActive" : "&cInactive"));
        setItem(inv, 22, Material.FEATHER, "&b&lStaff Chat", "&7Mode: " + (plugin.getStaffChatManager().isToggled(staff.getUniqueId()) ? "&aEnabled" : "&cDisabled"));
        setItem(inv, 23, Material.BOOKSHELF, "&a&lReport Center", "&7View open reports");
        setItem(inv, 24, Material.COMPARATOR, "&5&lStaff Roster", "&7Online staff members");
        setItem(inv, 25, Material.COMPASS, "&9&lIP View", "&7IP & Connection details");

        setItem(inv, 49, Material.BARRIER, "&c&lClose Menu");

        staff.openInventory(inv);
    }


    public static void openPunishGUI(StaffModerationPlus plugin, Player staff, Player target) {
        Inventory inv = Bukkit.createInventory(null, 27, Component.text("Punishing: " + target.getName()));

        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta headMeta = (SkullMeta) head.getItemMeta();
        headMeta.setOwningPlayer(target);
        headMeta.displayName(LEGACY.deserialize("&6&l" + target.getName()));
        headMeta.lore(List.of(LEGACY.deserialize("&7Select a punishment below")));
        head.setItemMeta(headMeta);
        inv.setItem(13, head);

        setItem(inv, 9, Material.DIAMOND_SWORD, "&c&lPermanent Ban", "&7Ban this player forever");
        setItem(inv, 10, Material.GOLDEN_SWORD, "&6&lTemporary Ban", "&7Set a ban duration");
        setItem(inv, 11, Material.NETHERITE_SWORD, "&4&lIP Ban", "&7Block this IP address");
        setItem(inv, 12, Material.NETHER_BRICK, "&c&lTemp IP Ban", "&7Temporary IP block");
        setItem(inv, 14, Material.IRON_SWORD, "&e&lKick Player", "&7Disconnect from server");
        setItem(inv, 15, Material.BOOK, "&6&lIssue Warning", "&7Add a warning to file");
        setItem(inv, 16, Material.ICE, "&b&lFreeze Player", "&7Lock them in place");
        setItem(inv, 17, Material.REDSTONE, "&c&lCancel");

        staff.openInventory(inv);
    }

    public static void openPlayerInfoGUI(StaffModerationPlus plugin, Player staff, Player target) {
        Inventory inv = Bukkit.createInventory(null, 27, Component.text(PLAYER_INFO_TITLE + ": " + target.getName()));

        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta headMeta = (SkullMeta) head.getItemMeta();
        headMeta.setOwningPlayer(target);
        headMeta.displayName(LEGACY.deserialize("&e&l" + target.getName()));
        head.setItemMeta(headMeta);
        inv.setItem(13, head);

        String ip = target.getAddress() != null ? target.getAddress().getAddress().getHostAddress() : "Unknown";

        setItem(inv, 10, Material.NAME_TAG, "&fIP Address", "&7" + ip);
        setItem(inv, 11, Material.APPLE, "&fHealth & Food", "&7Health: &c" + (int) target.getHealth() + "/20", "&7Food: &e" + target.getFoodLevel() + "/20");
        setItem(inv, 12, Material.BOOK, "&fWarnings", "&7Count: " + plugin.getWarningManager().getWarnings(target.getUniqueId()).size());
        setItem(inv, 14, Material.CLOCK, "&fSession Time", "&7Active since: " + java.time.Instant.ofEpochMilli(target.getFirstPlayed()).toString().substring(0, 10));
        setItem(inv, 15, Material.ICE, "&fFreeze Status", "&7" + (plugin.getPunishmentManager().isFrozen(target.getUniqueId()) ? "&cFrozen" : "&aNot Frozen"));
        setItem(inv, 16, Material.PAPER, "&fNotes", "&7Check /note " + target.getName());

        // Navigation and Action Buttons
        setItem(inv, 9, Material.DIAMOND_SWORD, "&c&lPunish Actions", "&7Click to ban, kick, freeze, or warn");
        setItem(inv, 18, Material.ARROW, "&a&lBack to Main Menu", "&7Return to main controls");
        setItem(inv, 22, Material.BARRIER, "&c&lClose");

        staff.openInventory(inv);
    }



    public static void openChatControlGUI(StaffModerationPlus plugin, Player staff) {
        Inventory inv = Bukkit.createInventory(null, 27, Component.text(CHAT_TITLE));
        setItem(inv, 11, Material.REDSTONE_BLOCK, "&c&lLock Chat", "&7" + (plugin.getChatManager().isChatLocked() ? "&aUnlock" : "&cLock") + " the chat");
        setItem(inv, 13, Material.CLOCK, "&e&lSlow Chat", "&7Current: " + plugin.getChatManager().getSlowChatSeconds() + "s");
        setItem(inv, 15, Material.WATER_BUCKET, "&b&lClear Chat", "&7Clear the chat for everyone");
        setItem(inv, 22, Material.BARRIER, "&c&lClose");
        staff.openInventory(inv);
    }

    public static void openHistoryGUI(StaffModerationPlus plugin, Player staff, String targetName, int page) {
        List<com.staffmod.models.Punishment> allPunishments = plugin.getPunishmentManager().getAllPunishments(targetName);
        int maxPage = Math.max(1, (int) Math.ceil(allPunishments.size() / 45.0));
        page = Math.max(1, Math.min(page, maxPage));

        Inventory inv = Bukkit.createInventory(null, 54,
                Component.text("History: " + targetName + " (Page " + page + "/" + maxPage + ")"));

        int startIndex = (page - 1) * 45;
        int endIndex = Math.min(startIndex + 45, allPunishments.size());

        for (int i = startIndex; i < endIndex; i++) {
            com.staffmod.models.Punishment p = allPunishments.get(i);
            Material mat = switch (p.getType()) {
                case BAN, TEMPBAN -> Material.REDSTONE_BLOCK;
                case BAN_IP, TEMPBAN_IP -> Material.OBSIDIAN;
            };
            String status = p.isActive() ? "&cActive" : "&7Pardoned";
            String expiry = p.isPermanent() ? "Permanent" : p.getExpiresAt().toString();
            ItemStack item = new ItemStack(mat);
            ItemMeta meta = item.getItemMeta();
            meta.displayName(LEGACY.deserialize("&6" + p.getType().name()));
            meta.lore(Arrays.asList(
                    LEGACY.deserialize("&7Staff: &f" + p.getStaffName()),
                    LEGACY.deserialize("&7Reason: &f" + p.getReason()),
                    LEGACY.deserialize("&7Date: &f" + p.getCreatedAt().toString().substring(0, 10)),
                    LEGACY.deserialize("&7Expiry: &f" + expiry),
                    LEGACY.deserialize("&7Status: " + status)));
            item.setItemMeta(meta);
            inv.setItem(i - startIndex, item);
        }

        if (page > 1) setItem(inv, 48, Material.ARROW, "&a&lPrevious Page");
        if (page < maxPage) setItem(inv, 50, Material.ARROW, "&a&lNext Page");
        setItem(inv, 53, Material.BARRIER, "&c&lClose");

        staff.openInventory(inv);
    }

    public static void openReportsGUI(StaffModerationPlus plugin, Player staff) {
        List<com.staffmod.managers.ReportManager.Report> reports = plugin.getReportManager().getOpenReports();
        int size = Math.min(54, Math.max(9, ((reports.size() / 9) + 1) * 9));
        Inventory inv = Bukkit.createInventory(null, size, Component.text("Open Reports (" + reports.size() + ")"));

        for (int i = 0; i < Math.min(reports.size(), size - 1); i++) {
            com.staffmod.managers.ReportManager.Report r = reports.get(i);
            ItemStack item = new ItemStack(Material.PAPER);
            ItemMeta meta = item.getItemMeta();
            meta.displayName(LEGACY.deserialize("&6Report #" + r.getId().toString().substring(0, 8)));
            meta.lore(Arrays.asList(
                    LEGACY.deserialize("&7Reporter: &f" + r.getReporterName()),
                    LEGACY.deserialize("&7Target: &f" + r.getTargetName()),
                    LEGACY.deserialize("&7Reason: &f" + r.getReason()),
                    LEGACY.deserialize("&7Time: &f" + r.getTimestamp().toString().substring(0, 19)),
                    LEGACY.deserialize(""),
                    LEGACY.deserialize("&eClick to close")));
            item.setItemMeta(meta);
            inv.setItem(i, item);
        }

        setItem(inv, size - 1, Material.BARRIER, "&c&lClose");
        staff.openInventory(inv);
    }

    public static void openAltsGUI(StaffModerationPlus plugin, Player staff, String targetName) {
        Inventory inv = Bukkit.createInventory(null, 27, Component.text("Alt Accounts: " + targetName));

        setItem(inv, 13, Material.PLAYER_HEAD, "&6&l" + targetName, "&7Primary account");
        setItem(inv, 22, Material.BARRIER, "&c&lClose");
        staff.openInventory(inv);
    }

    private static void fillFrame(Inventory inv) {

        ItemStack filler = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta meta = filler.getItemMeta();
        meta.displayName(LEGACY.deserialize("&7"));
        filler.setItemMeta(meta);

        for (int i = 0; i < inv.getSize(); i++) {
            int row = i / 9;
            int col = i % 9;
            if (row == 0 || row == 5 || col == 0 || col == 8) {
                inv.setItem(i, filler);
            }
        }
    }

    private static void setItem(Inventory inv, int slot, Material material, String name, String... lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(LEGACY.deserialize(name));
        if (lore.length > 0) {
            meta.lore(Arrays.stream(lore).map(LEGACY::deserialize).collect(Collectors.toList()));
        }
        item.setItemMeta(meta);
        inv.setItem(slot, item);
    }
}
