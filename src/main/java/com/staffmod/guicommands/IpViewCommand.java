package com.staffmod.guicommands;

import com.staffmod.StaffModerationPlus;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.net.InetSocketAddress;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

public class IpViewCommand implements CommandExecutor, TabCompleter {
    private final StaffModerationPlus plugin;

    public IpViewCommand(StaffModerationPlus plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (!sender.hasPermission("staffmod.ipview")) {
            sender.sendMessage(plugin.getConfigManager().getPrefixed("messages.no-permission"));
            return true;
        }
        if (args.length < 1) {
            sender.sendMessage(Component.text("Usage: /ipview <player>"));
            return true;
        }

        Player target = Bukkit.getPlayer(args[0]);
        if (target == null) {
            sender.sendMessage(Component.text("Player not found or not online."));
            return true;
        }

        InetSocketAddress address = target.getAddress();
        if (address == null || address.getAddress() == null) {
            sender.sendMessage(Component.text("Cannot resolve IP for " + target.getName() + "."));
            return true;
        }

        String ip = address.getAddress().getHostAddress();
        int port = address.getPort();
        String hostname = address.getHostString();
        String protocol = target.getProtocolVersion() > 0 ? String.valueOf(target.getProtocolVersion()) : "Unknown";
        String client = target.getClientBrandName() != null ? target.getClientBrandName() : "Unknown";

        sender.sendMessage(Component.text("----- IP Information: " + target.getName() + " -----"));
        sender.sendMessage(Component.text("IP Address: " + ip));
        sender.sendMessage(Component.text("Port: " + port));
        sender.sendMessage(Component.text("Hostname: " + hostname));
        sender.sendMessage(Component.text("Protocol: " + protocol));
        sender.sendMessage(Component.text("Ping: " + target.getPing() + "ms"));
        sender.sendMessage(Component.text("Client: " + client));
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                                @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(name -> name.toLowerCase(Locale.ROOT).startsWith(prefix))
                    .collect(Collectors.toList());
        }
        return Collections.emptyList();
    }
}
