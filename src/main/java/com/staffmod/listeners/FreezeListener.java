package com.staffmod.listeners;

import com.staffmod.StaffModerationPlus;
import com.staffmod.managers.PunishmentManager;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class FreezeListener implements Listener {
    private final StaffModerationPlus plugin;
    private boolean blockInteractions;
    private boolean actionBar;
    private final Set<UUID> actionBarTask = new HashSet<>();

    public FreezeListener(StaffModerationPlus plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        blockInteractions = plugin.getConfig().getBoolean("freeze.block-interactions", true);
        actionBar = plugin.getConfig().getBoolean("freeze.actionbar", true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlayerMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        if (!plugin.getPunishmentManager().isFrozen(player.getUniqueId())) return;
        if (player.hasPermission("staffmod.bypass")) {
            plugin.getPunishmentManager().unfreeze(player.getUniqueId());
            stopActionBar(player.getUniqueId());
            return;
        }
        Location from = event.getFrom();
        Location to = event.getTo();
        if (to == null) return;
        if (from.getBlockX() != to.getBlockX()
                || from.getBlockY() != to.getBlockY()
                || from.getBlockZ() != to.getBlockZ()) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (!blockInteractions) return;
        Player player = event.getPlayer();
        if (plugin.getPunishmentManager().isFrozen(player.getUniqueId())
                && !player.hasPermission("staffmod.bypass")) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onEntityInteract(EntityDamageByEntityEvent event) {
        if (!blockInteractions) return;
        if (event.getDamager() instanceof Player player
                && plugin.getPunishmentManager().isFrozen(player.getUniqueId())
                && !player.hasPermission("staffmod.bypass")) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        if (!blockInteractions) return;
        Player player = event.getPlayer();
        if (plugin.getPunishmentManager().isFrozen(player.getUniqueId())
                && !player.hasPermission("staffmod.bypass")) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        if (!blockInteractions) return;
        Player player = event.getPlayer();
        if (plugin.getPunishmentManager().isFrozen(player.getUniqueId())
                && !player.hasPermission("staffmod.bypass")) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInventoryOpen(InventoryOpenEvent event) {
        if (!blockInteractions) return;
        if (event.getPlayer() instanceof Player player
                && plugin.getPunishmentManager().isFrozen(player.getUniqueId())
                && !player.hasPermission("staffmod.bypass")) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onItemDrop(PlayerDropItemEvent event) {
        if (!blockInteractions) return;
        Player player = event.getPlayer();
        if (plugin.getPunishmentManager().isFrozen(player.getUniqueId())
                && !player.hasPermission("staffmod.bypass")) {
            event.setCancelled(true);
        }
    }

    public void startActionBar(UUID uuid) {
        if (!actionBar || !actionBarTask.add(uuid)) return;
        plugin.getServer().getScheduler().runTaskTimer(plugin, task -> {
            if (!actionBarTask.contains(uuid)) {
                task.cancel();
                return;
            }
            Player player = plugin.getServer().getPlayer(uuid);
            if (player == null || !player.isOnline()) {
                actionBarTask.remove(uuid);
                task.cancel();
                return;
            }
            player.sendActionBar(com.staffmod.utils.Legacy.color("&c&lYOU ARE FROZEN &8| &7Do not log out"));
        }, 0L, 20L);
    }

    public void stopActionBar(UUID uuid) {
        actionBarTask.remove(uuid);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        PunishmentManager pm = plugin.getPunishmentManager();
        UUID uuid = player.getUniqueId();
        if (pm.isFrozen(uuid)) {
            pm.unfreeze(uuid);
            stopActionBar(uuid);
            plugin.getServer().getOnlinePlayers().stream()
                    .filter(p -> p.hasPermission("staffmod.notify"))
                    .forEach(p -> p.sendMessage(plugin.getConfigManager().getPrefixed(
                            "freeze.logout-notify", "player", player.getName())));
        }
    }
}
