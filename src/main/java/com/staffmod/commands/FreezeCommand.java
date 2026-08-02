package com.staffmod.commands;

import com.staffmod.StaffModerationPlus;
import com.staffmod.managers.PunishmentManager;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

public class FreezeCommand implements CommandExecutor, TabCompleter {
    private final StaffModerationPlus plugin;

    public FreezeCommand(StaffModerationPlus plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (!sender.hasPermission("staffmod.freeze")) {
            sender.sendMessage(plugin.getConfigManager().getPrefixed("messages.no-permission"));
            return true;
        }
        if (args.length < 1) {
            sender.sendMessage(plugin.getConfigManager().getPrefixed("messages.invalid-usage",
                    "usage", "/freeze <player>"));
            return true;
        }

        Player target = Bukkit.getPlayer(args[0]);
        if (target == null) {
            sender.sendMessage(plugin.getConfigManager().getPrefixed("messages.player-not-found"));
            return true;
        }

        PunishmentManager pm = plugin.getPunishmentManager();
        if (pm.isFrozen(target.getUniqueId())) {
            pm.unfreeze(target.getUniqueId());
            plugin.getFreezeListenerActionBar().stopActionBar(target.getUniqueId());
            for (Component line : plugin.getConfigManager().getMessageList("freeze.unfreeze-message")) {
                target.sendMessage(line);
            }
            sender.sendMessage(plugin.getConfigManager().prefix("&aUnfrozen &f" + target.getName()));
        } else {
            if (target.hasPermission("staffmod.bypass")) {
                sender.sendMessage(plugin.getConfigManager().prefix("&cCannot freeze that player."));
                return true;
            }
            pm.freeze(target.getUniqueId(), sender instanceof Player ? ((Player) sender).getUniqueId() : null);
            plugin.getFreezeListenerActionBar().startActionBar(target.getUniqueId());
            for (Component line : plugin.getConfigManager().getMessageList("freeze.freeze-message")) {
                target.sendMessage(line);
            }
            sender.sendMessage(plugin.getConfigManager().prefix("&aFrozen &f" + target.getName()));
        }
        return true;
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
