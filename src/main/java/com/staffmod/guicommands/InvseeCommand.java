package com.staffmod.guicommands;

import com.staffmod.StaffModerationPlus;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

public class InvseeCommand implements CommandExecutor, TabCompleter, Listener {
    private static final int ROWS = 5;
    private static final int SIZE = ROWS * 9;
    private static final int OFFHAND_SLOT = 40;

    private final StaffModerationPlus plugin;
    private final Map<UUID, UUID> openViews = new ConcurrentHashMap<>();

    public InvseeCommand(StaffModerationPlus plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player staff)) {
            sender.sendMessage(plugin.getConfigManager().getPrefixed("messages.player-only"));
            return true;
        }
        if (!staff.hasPermission("staffmod.invsee")) {
            staff.sendMessage(plugin.getConfigManager().getPrefixed("messages.no-permission"));
            return true;
        }
        if (args.length < 1) {
            staff.sendMessage(plugin.getConfigManager().getPrefixed("messages.invalid-usage",
                    "usage", "/invsee <player>"));
            return true;
        }

        Player target = Bukkit.getPlayer(args[0]);
        if (target == null) {
            staff.sendMessage(plugin.getConfigManager().getPrefixed("messages.player-not-found"));
            return true;
        }
        if (target.equals(staff)) {
            staff.sendMessage(plugin.getConfigManager().getPrefixed("invsee.cannot-open-self"));
            return true;
        }

        openInventory(staff, target);
        staff.sendMessage(plugin.getConfigManager().getPrefixed("invsee.opened", "player", target.getName()));
        return true;
    }

    private void openInventory(Player staff, Player target) {
        Inventory gui = Bukkit.createInventory(null, SIZE,
                Component.text("Inventory of " + target.getName()));

        for (int i = 0; i < 36; i++) {
            ItemStack item = target.getInventory().getItem(i);
            gui.setItem(i, item != null ? item.clone() : null);
        }
        ItemStack[] armor = target.getInventory().getArmorContents();
        for (int i = 0; i < 4; i++) {
            gui.setItem(36 + i, armor[i] != null ? armor[i].clone() : null);
        }
        ItemStack offHand = target.getInventory().getItemInOffHand();
        gui.setItem(OFFHAND_SLOT, offHand != null ? offHand.clone() : null);

        staff.openInventory(gui);
        openViews.put(staff.getUniqueId(), target.getUniqueId());
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        Player staff = (Player) event.getPlayer();
        UUID targetUuid = openViews.remove(staff.getUniqueId());
        if (targetUuid == null) return;

        Player target = Bukkit.getPlayer(targetUuid);
        if (target == null || !target.isOnline()) {
            staff.sendMessage(plugin.getConfigManager().getPrefixed("invsee.target-offline"));
            return;
        }

        Inventory gui = event.getInventory();
        for (int i = 0; i < 36; i++) {
            target.getInventory().setItem(i, gui.getItem(i));
        }
        ItemStack[] armor = new ItemStack[4];
        for (int i = 0; i < 4; i++) {
            armor[i] = gui.getItem(36 + i);
        }
        target.getInventory().setArmorContents(armor);
        target.getInventory().setItemInOffHand(gui.getItem(OFFHAND_SLOT));
        target.updateInventory();

        staff.sendMessage(plugin.getConfigManager().getPrefixed("invsee.synced", "player", target.getName()));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        openViews.remove(event.getPlayer().getUniqueId());
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                                @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) {
            return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(name -> name.toLowerCase().startsWith(args[0].toLowerCase()))
                    .collect(Collectors.toList());
        }
        return Collections.emptyList();
    }
}
