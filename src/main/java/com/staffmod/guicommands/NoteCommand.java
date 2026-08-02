package com.staffmod.guicommands;

import com.staffmod.StaffModerationPlus;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.List;

public class NoteCommand implements CommandExecutor, TabCompleter {
    private final StaffModerationPlus plugin;

    public NoteCommand(StaffModerationPlus plugin) { this.plugin = plugin; }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (!sender.hasPermission("staffmod.note")) {
            sender.sendMessage(plugin.getConfigManager().getPrefixed("messages.no-permission"));
            return true;
        }
        if (args.length < 2) {
            sender.sendMessage(plugin.getConfigManager().prefix("&cUsage: /note <player> <text>"));
            return true;
        }

        @SuppressWarnings("deprecation")
        OfflinePlayer target = Bukkit.getOfflinePlayer(args[0]);
        String noteText = String.join(" ", java.util.Arrays.copyOfRange(args, 1, args.length));
        String staffName = sender instanceof Player ? sender.getName() : "Console";

        plugin.getNoteManager().addNote(target.getUniqueId(), args[0], staffName, noteText);
        sender.sendMessage(plugin.getConfigManager().prefix("&aNote added for &f" + args[0]));

        List<com.staffmod.managers.NoteManager.Note> notes = plugin.getNoteManager().getNotes(target.getUniqueId());
        sender.sendMessage(plugin.getConfigManager().prefix("&7Total notes for &f" + args[0] + "&7: &f" + notes.size()));
        for (com.staffmod.managers.NoteManager.Note n : notes) {
            sender.sendMessage(plugin.getConfigManager().prefix("&7- &f" + n.getStaffName() + "&8: &7" + n.getContent()));
        }
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                                @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) {
            return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(n -> n.toLowerCase().startsWith(args[0].toLowerCase()))
                    .collect(java.util.stream.Collectors.toList());
        }
        return Collections.emptyList();
    }
}
