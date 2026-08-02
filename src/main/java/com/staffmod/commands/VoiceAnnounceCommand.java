package com.staffmod.commands;

import com.staffmod.StaffModerationPlus;
import com.staffmod.voice.VoiceAnnounceManager;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

public class VoiceAnnounceCommand implements CommandExecutor, TabCompleter {
    private final StaffModerationPlus plugin;

    public VoiceAnnounceCommand(StaffModerationPlus plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (!sender.hasPermission("staffmod.voiceannounce")) {
            sender.sendMessage(plugin.getConfigManager().getPrefixed("messages.no-permission"));
            return true;
        }

        VoiceAnnounceManager vm = plugin.getVoiceAnnounceManager();
        if (!vm.isConnected()) {
            sender.sendMessage(plugin.getConfigManager().getPrefixed("voice-announce.messages.not-connected"));
            return true;
        }

        // /voiceannounce list
        if (args.length == 1 && args[0].equalsIgnoreCase("list")) {
            sendList(sender, vm);
            return true;
        }

        Player target = resolveTarget(sender, args);
        if (target == null) {
            if (!(sender instanceof Player)) {
                sender.sendMessage(plugin.getConfigManager().getPrefixed("messages.player-only"));
            } else {
                sender.sendMessage(plugin.getConfigManager().getPrefixed("messages.player-not-found"));
            }
            return true;
        }

        boolean newState;
        if (args.length == 0) {
            newState = !vm.isActive(target.getUniqueId());
        } else if (args.length == 1 && isStateArg(args[0])) {
            newState = parseState(target, args[0]);
        } else if (args.length == 1) {
            newState = !vm.isActive(target.getUniqueId());
        } else if (args.length == 2 && (isStateArg(args[0]) || isStateArg(args[1]))) {
            newState = parseState(target, isStateArg(args[1]) ? args[1] : args[0]);
        } else {
            sender.sendMessage(plugin.getConfigManager().getPrefixed("messages.invalid-usage",
                    "usage", "/voiceannounce [player] [on|off|toggle]"));
            return true;
        }

        vm.setActive(target.getUniqueId(), newState);

        if (target.equals(sender) || !(sender instanceof Player)) {
            sender.sendMessage(plugin.getConfigManager().getPrefixed(
                    newState ? "voice-announce.messages.enabled" : "voice-announce.messages.disabled"));
        } else {
            sender.sendMessage(plugin.getConfigManager().getPrefixed(
                    newState ? "voice-announce.messages.enabled-other" : "voice-announce.messages.disabled-other",
                    "player", target.getName()));
            target.sendMessage(plugin.getConfigManager().getPrefixed(
                    newState ? "voice-announce.messages.enabled" : "voice-announce.messages.disabled"));
        }
        return true;
    }

    private Player resolveTarget(CommandSender sender, String[] args) {
        if (args.length == 0) {
            return sender instanceof Player ? (Player) sender : null;
        }
        if (isStateArg(args[0])) {
            if (args.length == 1) {
                return sender instanceof Player ? (Player) sender : null;
            }
            return Bukkit.getPlayer(args[1]);
        }
        return Bukkit.getPlayer(args[0]);
    }

    private boolean isStateArg(String value) {
        return value.equalsIgnoreCase("on") || value.equalsIgnoreCase("off")
                || value.equalsIgnoreCase("toggle");
    }

    private boolean parseState(Player target, String value) {
        return switch (value.toLowerCase()) {
            case "toggle" -> !plugin.getVoiceAnnounceManager().isActive(target.getUniqueId());
            case "off" -> false;
            default -> true; // "on"
        };
    }

    private void sendList(CommandSender sender, VoiceAnnounceManager vm) {
        sender.sendMessage(plugin.getConfigManager().getMessage("voice-announce.messages.list-header"));
        List<UUID> active = new ArrayList<>(vm.getActiveAnnouncers());
        if (active.isEmpty()) {
            sender.sendMessage(plugin.getConfigManager().getMessage("voice-announce.messages.list-empty"));
            return;
        }
        for (UUID uuid : active) {
            Player player = Bukkit.getPlayer(uuid);
            String name = player != null ? player.getName() : "Unknown";
            sender.sendMessage(plugin.getConfigManager().getMessage(
                    "voice-announce.messages.list-entry", "player", name));
        }
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                                @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) {
            List<String> options = new ArrayList<>(Arrays.asList("on", "off", "toggle", "list"));
            options.addAll(Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .collect(Collectors.toList()));
            String prefix = args[0].toLowerCase();
            return options.stream()
                    .filter(name -> name.toLowerCase().startsWith(prefix))
                    .collect(Collectors.toList());
        }
        if (args.length == 2) {
            String prefix = args[1].toLowerCase();
            return Arrays.stream(new String[]{"on", "off", "toggle"})
                    .filter(value -> value.startsWith(prefix))
                    .collect(Collectors.toList());
        }
        return Collections.emptyList();
    }
}
