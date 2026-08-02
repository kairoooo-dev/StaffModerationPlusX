package com.staffmod.gui;

import com.staffmod.StaffModerationPlus;
import com.staffmod.models.PunishmentType;
import com.staffmod.utils.DurationParser;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.inventory.ItemStack;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class GUIListener implements Listener {
    private static final LegacyComponentSerializer AMPERSAND = LegacyComponentSerializer.legacyAmpersand();
    private static final LegacyComponentSerializer SECTION = LegacyComponentSerializer.legacySection();

    private final StaffModerationPlus plugin;
    private final Map<UUID, PendingAction> pendingActions = new ConcurrentHashMap<>();

    public GUIListener(StaffModerationPlus plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;

        String title = ChatColor.stripColor(SECTION.serialize(event.getView().title()));
        if (title == null) return;

        if (title.equals(StaffGUI.MAIN_TITLE)) {
            event.setCancelled(true);
            handleMainMenu(player, event.getSlot());
        } else if (title.startsWith("Punishing:")) {
            event.setCancelled(true);
            handlePunishMenu(player, title.replace("Punishing: ", "").trim(), event.getSlot());
        } else if (title.equals(StaffGUI.CHAT_TITLE)) {
            event.setCancelled(true);
            handleChatControl(player, event.getSlot());
        } else if (title.startsWith("History:")) {
            event.setCancelled(true);
            handleHistoryNav(player, title, event.getSlot());
        } else if (title.startsWith("Open Reports")) {
            event.setCancelled(true);
            handleReportsClick(player, event.getCurrentItem());
        } else if (title.startsWith("Alt Accounts:")) {
            event.setCancelled(true);
        } else if (title.startsWith(StaffGUI.PLAYER_INFO_TITLE)) {
            event.setCancelled(true);
            handlePlayerDetailsMenu(player, title.replace(StaffGUI.PLAYER_INFO_TITLE + ": ", "").trim(), event.getSlot());
        }
    }


    private void handlePlayerDetailsMenu(Player player, String targetName, int slot) {
        Player target = Bukkit.getPlayer(targetName);
        if (target == null) {
            player.sendMessage(plugin.getConfigManager().getPrefixed("messages.player-not-found"));
            player.closeInventory();
            return;
        }

        switch (slot) {
            case 9 -> StaffGUI.openPunishGUI(plugin, player, target);
            case 18 -> StaffGUI.openMainMenu(plugin, player);
            case 22 -> player.closeInventory();
        }
    }




    private void handleMainMenu(Player player, int slot) {
        switch (slot) {
            case 10 -> promptPlayerName(player, "player_hub");
            case 11 -> promptPlayerName(player, "freeze");
            case 12 -> promptPlayerName(player, "kick");
            case 13 -> promptPlayerName(player, "warn");
            case 14 -> promptPlayerName(player, "history");
            case 15 -> promptPlayerName(player, "alts");
            case 16 -> promptPlayerName(player, "note");
            case 19 -> {
                plugin.getMaintenanceManager().setMaintenanceMode(!plugin.getMaintenanceManager().isMaintenanceMode());
                boolean on = plugin.getMaintenanceManager().isMaintenanceMode();
                player.sendMessage(plugin.getConfigManager().prefix("&7Maintenance: " + (on ? "&aON" : "&cOFF")));
                StaffGUI.openMainMenu(plugin, player);
            }
            case 20 -> StaffGUI.openChatControlGUI(plugin, player);
            case 21 -> {
                if (!player.hasPermission("staffmod.vanish")) {
                    player.sendMessage(plugin.getConfigManager().getPrefixed("messages.no-permission"));
                    return;
                }
                plugin.getVanishManager().toggle(player);
                boolean vanished = plugin.getVanishManager().isVanished(player.getUniqueId());
                player.sendMessage(plugin.getConfigManager().prefix("&7Vanish: " + (vanished ? "&aON" : "&cOFF")));
                StaffGUI.openMainMenu(plugin, player);
            }
            case 22 -> {
                if (!player.hasPermission("staffmod.staffchat")) {
                    player.sendMessage(plugin.getConfigManager().getPrefixed("messages.no-permission"));
                    return;
                }
                boolean wasToggled = plugin.getStaffChatManager().isToggled(player.getUniqueId());
                plugin.getStaffChatManager().toggle(player.getUniqueId());
                player.sendMessage(plugin.getConfigManager().prefix(
                        "&7Staff chat: " + (!wasToggled ? "&aON" : "&cOFF")));
                StaffGUI.openMainMenu(plugin, player);
            }
            case 23 -> StaffGUI.openReportsGUI(plugin, player);
            case 24 -> sendStaffList(player);
            case 25 -> promptPlayerName(player, "ipview");
            case 49 -> player.closeInventory();
        }
    }

    private void handlePunishMenu(Player player, String targetName, int slot) {
        Player target = Bukkit.getPlayer(targetName);
        if (target == null) {
            player.sendMessage(plugin.getConfigManager().getPrefixed("messages.player-not-found"));
            return;
        }

        switch (slot) {
            case 9 -> executePunish(player, target, PunishmentType.BAN, null, "Banned via GUI");
            case 10 -> promptDuration(player, target, PunishmentType.TEMPBAN);
            case 11 -> executePunish(player, target, PunishmentType.BAN_IP, null, "IP banned via GUI");
            case 12 -> promptDuration(player, target, PunishmentType.TEMPBAN_IP);
            case 14 -> {
                target.kick(color("&cKicked by staff via GUI."));
                player.sendMessage(color("&aKicked " + target.getName()));
            }
            case 15 -> {
                plugin.getWarningManager().warn(target.getUniqueId(), target.getName(),
                        player.getUniqueId(), player.getName(), "Warned via GUI");
                target.sendMessage(color("&cYou have been warned by a staff member."));
                player.sendMessage(color("&aWarned " + target.getName()));
            }
            case 16 -> toggleFreeze(player, target);
            case 17 -> StaffGUI.openMainMenu(plugin, player);
        }
    }

    private void handleChatControl(Player player, int slot) {
        switch (slot) {
            case 11 -> {
                boolean locked = !plugin.getChatManager().isChatLocked();
                plugin.getChatManager().setChatLocked(locked);
                Bukkit.broadcast(color("&8[&cStaffMod&8] &7Chat " + (locked ? "&clocked" : "&aunlocked") + " &7by " + player.getName()));
                StaffGUI.openChatControlGUI(plugin, player);
            }
            case 13 -> {
                int current = plugin.getChatManager().getSlowChatSeconds();
                int next = current == 0 ? 3 : current == 3 ? 5 : current == 5 ? 10 : 0;
                plugin.getChatManager().setSlowChatSeconds(next);
                if (next > 0) {
                    Bukkit.broadcast(color("&8[&cStaffMod&8] &7Chat slowed to &e" + next + "s &7by " + player.getName()));
                } else {
                    Bukkit.broadcast(color("&8[&cStaffMod&8] &aSlow chat disabled by " + player.getName()));
                }
                StaffGUI.openChatControlGUI(plugin, player);
            }
            case 15 -> {
                for (int i = 0; i < 100; i++) Bukkit.broadcast(Component.text(""));
                Bukkit.broadcast(color("&8[&cStaffMod&8] &7Chat cleared by " + player.getName()));
            }
            case 22 -> StaffGUI.openMainMenu(plugin, player);
        }
    }

    private void handleHistoryNav(Player player, String title, int slot) {
        String[] parts = title.replace("History: ", "").split(" \\(");
        if (parts.length == 0) return;

        String targetName = parts[0];
        int page = 1;
        if (title.contains("Page ")) {
            page = Integer.parseInt(title.split("Page ")[1].split("/")[0]);
        }

        if (slot == 48) StaffGUI.openHistoryGUI(plugin, player, targetName, page - 1);
        else if (slot == 50) StaffGUI.openHistoryGUI(plugin, player, targetName, page + 1);
        else if (slot == 53) StaffGUI.openMainMenu(plugin, player);
    }

    private void handleReportsClick(Player player, ItemStack item) {
        if (item == null || item.getItemMeta() == null) return;
        String name = ChatColor.stripColor(item.getItemMeta().getDisplayName());
        if (name == null || !name.startsWith("Report #")) return;

        String idPrefix = name.replace("Report #", "").substring(0, 8);
        plugin.getReportManager().getOpenReports().stream()
                .filter(report -> report.getId().toString().startsWith(idPrefix))
                .findFirst()
                .ifPresent(report -> {
                    plugin.getReportManager().closeReport(report.getId());
                    player.sendMessage(color("&aReport closed."));
                    StaffGUI.openReportsGUI(plugin, player);
                });
    }

    private void promptPlayerName(Player player, String action) {
        pendingActions.put(player.getUniqueId(), new PendingAction(action, null, null));
        player.closeInventory();
        String prompt = switch (action) {
            case "note" -> "&aType player name and note text, or 'cancel' to cancel.";
            default -> "&aType the player's name, or 'cancel' to cancel.";
        };
        player.sendMessage(plugin.getConfigManager().prefix(prompt));
    }

    private void promptDuration(Player player, Player target, PunishmentType type) {
        pendingActions.put(player.getUniqueId(), new PendingAction("duration", target, type));
        player.closeInventory();
        player.sendMessage(plugin.getConfigManager().prefix("&aType duration (e.g. 30m, 1h, 7d) and reason separated by space, or 'cancel'."));
    }

    private void executePunish(Player player, Player target, PunishmentType type, Instant expires, String reason) {
        String ip = target.getAddress() != null ? target.getAddress().getAddress().getHostAddress() : "";
        plugin.getPunishmentManager().punish(type, target.getUniqueId(), target.getName(), ip,
                player.getUniqueId(), player.getName(), reason, expires);

        String kickMessage = switch (type) {
            case BAN -> plugin.getConfigManager().getKickMessage("punishments.ban-kick", "reason", reason);
            case TEMPBAN -> {
                String duration = DurationParser.formatDuration(Instant.now(), expires);
                yield plugin.getConfigManager().getKickMessage("punishments.tempban-kick", "reason", reason, "duration", duration, "expires", expires.toString());
            }
            case BAN_IP -> plugin.getConfigManager().getKickMessage("punishments.banip-kick", "reason", reason);
            case TEMPBAN_IP -> plugin.getConfigManager().getKickMessage("punishments.tempban-kick", "reason", reason);
        };

        target.kick(com.staffmod.utils.Legacy.section(kickMessage));
        player.sendMessage(color("&a" + type.name() + " applied to " + target.getName()));
    }

    @EventHandler
    public void onChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        PendingAction pending = pendingActions.get(player.getUniqueId());
        if (pending == null) return;

        event.setCancelled(true);
        String msg = event.getMessage().trim();

        if (msg.equalsIgnoreCase("cancel")) {
            pendingActions.remove(player.getUniqueId());
            player.sendMessage(color("&cCancelled."));
            return;
        }

        switch (pending.action) {
            case "player_hub" -> withOnlineTarget(player, msg, target -> StaffGUI.openPlayerInfoGUI(plugin, player, target));
            case "punish" -> withOnlineTarget(player, msg, target -> StaffGUI.openPunishGUI(plugin, player, target));
            case "freeze" -> withOnlineTarget(player, msg, target -> toggleFreeze(player, target));
            case "kick" -> withOnlineTarget(player, msg, target -> {
                String kickMsg = plugin.getConfigManager().getKickMessage("messages.kick-message", "reason", "Kicked by staff");
                target.kick(com.staffmod.utils.Legacy.section(kickMsg));
                player.sendMessage(color("&aKicked " + target.getName()));
            });
            case "warn" -> withOnlineTarget(player, msg, target -> {
                plugin.getWarningManager().warn(target.getUniqueId(), target.getName(),
                        player.getUniqueId(), player.getName(), "Warned by staff");
                target.sendMessage(color("&cYou have been warned by a staff member."));
                player.sendMessage(color("&aWarned " + target.getName()));
            });
            case "history" -> {
                pendingActions.remove(player.getUniqueId());
                Bukkit.getScheduler().runTask(plugin, () -> StaffGUI.openHistoryGUI(plugin, player, msg, 1));
            }
            case "alts" -> {
                pendingActions.remove(player.getUniqueId());
                Bukkit.getScheduler().runTask(plugin, () -> StaffGUI.openAltsGUI(plugin, player, msg));
            }
            case "note" -> handleNotePrompt(player, msg);
            case "ipview" -> withOnlineTarget(player, msg, target -> {
                String ip = target.getAddress() != null && target.getAddress().getAddress() != null
                        ? target.getAddress().getAddress().getHostAddress()
                        : "unknown";
                player.sendMessage(color("&8[&cStaffMod&8] &7IP for &f" + target.getName() + "&7: &f" + ip));
            });
            case "duration" -> handleDurationPrompt(player, pending, msg);
        }
    }

    private void handleDurationPrompt(Player player, PendingAction pending, String msg) {
        String[] split = msg.split(" ", 2);
        Instant expires = DurationParser.parseDuration(split[0]);
        if (expires == null) {
            player.sendMessage(plugin.getConfigManager().getPrefixed("messages.invalid-duration"));
            return;
        }

        pendingActions.remove(player.getUniqueId());
        String reason = split.length > 1 ? split[1] : "Punished via GUI";
        Bukkit.getScheduler().runTask(plugin, () -> executePunish(player, pending.target, pending.type, expires, reason));
    }

    private void handleNotePrompt(Player player, String msg) {
        String[] split = msg.split(" ", 2);
        if (split.length < 2) {
            player.sendMessage(plugin.getConfigManager().getPrefixed("messages.invalid-usage",
                    "usage", "<player> <note>"));
            return;
        }

        Player target = Bukkit.getPlayer(split[0]);
        if (target == null) {
            player.sendMessage(plugin.getConfigManager().getPrefixed("messages.player-not-found"));
            return;
        }

        pendingActions.remove(player.getUniqueId());
        Bukkit.getScheduler().runTask(plugin, () -> {
            plugin.getNoteManager().addNote(target.getUniqueId(), target.getName(), player.getName(), split[1]);
            player.sendMessage(color("&aAdded note for " + target.getName()));
        });
    }

    private void withOnlineTarget(Player player, String name, TargetAction action) {
        Player target = Bukkit.getPlayer(name);
        if (target == null) {
            player.sendMessage(plugin.getConfigManager().getPrefixed("messages.player-not-found"));
            return;
        }

        pendingActions.remove(player.getUniqueId());
        Bukkit.getScheduler().runTask(plugin, () -> action.run(target));
    }

    private void toggleFreeze(Player player, Player target) {
        if (target.hasPermission("staffmod.bypass") && !plugin.getPunishmentManager().isFrozen(target.getUniqueId())) {
            player.sendMessage(color("&8[&cStaffMod&8] &cCannot freeze that player."));
            return;
        }

        if (plugin.getPunishmentManager().isFrozen(target.getUniqueId())) {
            plugin.getPunishmentManager().unfreeze(target.getUniqueId());
            plugin.getFreezeListenerActionBar().stopActionBar(target.getUniqueId());
            for (Component line : plugin.getConfigManager().getMessageList("freeze.unfreeze-message")) {
                target.sendMessage(line);
            }
            player.sendMessage(color("&aUnfrozen " + target.getName()));
        } else {
            plugin.getPunishmentManager().freeze(target.getUniqueId(), player.getUniqueId());
            plugin.getFreezeListenerActionBar().startActionBar(target.getUniqueId());
            for (Component line : plugin.getConfigManager().getMessageList("freeze.freeze-message")) {
                target.sendMessage(line);
            }
            player.sendMessage(color("&aFrozen " + target.getName()));
        }
    }

    private void sendStaffList(Player player) {
        StringBuilder message = new StringBuilder("&8[&cStaffMod&8] &7Online staff: ");
        for (Player online : Bukkit.getOnlinePlayers()) {
            if (online.hasPermission("staffmod.notify") || online.hasPermission("staffmod.staffchat")) {
                message.append("&a").append(online.getName()).append("&7, ");
            }
        }

        if (message.toString().endsWith(", ")) {
            message.setLength(message.length() - 2);
        } else {
            message.append("&7None");
        }
        player.sendMessage(color(message.toString()));
    }

    private static Component color(String message) {
        return AMPERSAND.deserialize(message);
    }

    private record PendingAction(String action, Player target, PunishmentType type) {}

    @FunctionalInterface
    private interface TargetAction {
        void run(Player target);
    }
}
