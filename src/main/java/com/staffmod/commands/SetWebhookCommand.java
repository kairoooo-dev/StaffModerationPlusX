package com.staffmod.commands;

import com.staffmod.StaffModerationPlus;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class SetWebhookCommand implements CommandExecutor, TabCompleter {
    private final StaffModerationPlus plugin;

    public SetWebhookCommand(StaffModerationPlus plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (!sender.hasPermission("staffmod.webhook")) {
            sender.sendMessage(plugin.getConfigManager().getPrefixed("messages.no-permission"));
            return true;
        }

        if (args.length == 0) {
            if (plugin.getWebhookManager().isConfigured()) {
                String url = plugin.getWebhookManager().getWebhookUrl();
                String masked = url.replaceFirst("(https://[^/]+/)(\\w{6}).*", "$1$2...");
                sender.sendMessage(plugin.getConfigManager().getPrefixed("webhook.messages.status", "url", masked));
            } else {
                sender.sendMessage(plugin.getConfigManager().getPrefixed("webhook.messages.not-set"));
            }
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "off", "remove", "clear" -> {
                plugin.getWebhookManager().clear();
                sender.sendMessage(plugin.getConfigManager().getPrefixed("webhook.messages.cleared"));
            }
            case "test" -> {
                if (!plugin.getWebhookManager().isConfigured()) {
                    sender.sendMessage(plugin.getConfigManager().getPrefixed("webhook.messages.not-set"));
                    return true;
                }
                plugin.getWebhookManager().test();
                sender.sendMessage(plugin.getConfigManager().getPrefixed("webhook.messages.test-sent"));
            }
            default -> {
                if (plugin.getWebhookManager().setWebhook(args[0])) {
                    sender.sendMessage(plugin.getConfigManager().getPrefixed("webhook.messages.set"));
                } else {
                    sender.sendMessage(plugin.getConfigManager().getPrefixed("webhook.messages.invalid"));
                }
            }
        }
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                                @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) {
            String prefix = args[0].toLowerCase();
            return Arrays.stream(new String[]{"test", "off", "remove", "clear"})
                    .filter(value -> value.startsWith(prefix))
                    .collect(java.util.stream.Collectors.toList());
        }
        return Collections.emptyList();
    }
}
