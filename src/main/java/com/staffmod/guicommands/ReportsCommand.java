package com.staffmod.guicommands;

import com.staffmod.StaffModerationPlus;
import com.staffmod.gui.StaffGUI;
import com.staffmod.managers.ReportManager;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.List;

public class ReportsCommand implements CommandExecutor, TabCompleter {
    private final StaffModerationPlus plugin;

    public ReportsCommand(StaffModerationPlus plugin) { this.plugin = plugin; }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (!sender.hasPermission("staffmod.reports")) {
            sender.sendMessage(plugin.getConfigManager().getPrefixed("messages.no-permission"));
            return true;
        }

        if (sender instanceof Player player) {
            StaffGUI.openReportsGUI(plugin, player);
        } else {
            List<ReportManager.Report> reports = plugin.getReportManager().getOpenReports();
            sender.sendMessage(com.staffmod.utils.Legacy.color("&7--- Open Reports (" + reports.size() + ") ---"));
            for (ReportManager.Report r : reports) {
                sender.sendMessage(com.staffmod.utils.Legacy.color(
                        "&7" + r.getId().toString().substring(0, 8) +
                                " | &f" + r.getReporterName() + " &7-> &f" + r.getTargetName() +
                                " &7| &f" + r.getReason()));
            }
        }
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                                @NotNull String alias, @NotNull String[] args) {
        return Collections.emptyList();
    }
}
