package com.staffmod.commands;

import com.staffmod.StaffModerationPlus;
import com.staffmod.managers.LicenseManager;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * /license command — view license status, set a new key, or reload.
 */
public class LicenseCommand implements CommandExecutor, TabCompleter {
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private final StaffModerationPlus plugin;

    public LicenseCommand(StaffModerationPlus plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (!sender.hasPermission("staffmod.license")) {
            sender.sendMessage(plugin.getConfigManager().getPrefixed("messages.no-permission"));
            return true;
        }

        LicenseManager lm = plugin.getLicenseManager();

        if (args.length == 0) {
            // /license — show status
            sendStatus(sender, lm);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "set" -> {
                if (args.length < 2) {
                    sender.sendMessage(plugin.getConfigManager().prefix("&cUsage: /license set <key>"));
                    return true;
                }
                String key = args[1];
                String normalized = key.toUpperCase().trim();
                boolean validFormat = normalized.matches("CROWZ-[A-Z0-9]{5}(-[A-Z0-9]{5}){2}")
                        || normalized.matches("[A-Z0-9]{5}(-[A-Z0-9]{5}){4}");
                if (!validFormat) {
                    sender.sendMessage(plugin.getConfigManager().prefix("&cInvalid key format. Expected: CROWZ-XXXXX-XXXXX-XXXXX"));
                    return true;
                }
                plugin.getConfig().set("license.key", key);
                plugin.saveConfig();
                sender.sendMessage(plugin.getConfigManager().prefix("&aLicense key set. Reload with &f/license reload"));

                // Also update license.yml
                lm.reloadWithKey(key);
                if (lm.isValid()) {
                    sender.sendMessage(plugin.getConfigManager().prefix("&aLicense validated successfully."));
                } else {
                    sender.sendMessage(plugin.getConfigManager().prefix("&cLicense validation failed: " + lm.getInvalidReason()));
                }
            }
            case "reload" -> {
                lm.reload();
                if (lm.isValid()) {
                    sender.sendMessage(plugin.getConfigManager().prefix("&aLicense reloaded. &a" + lm.getHolder()));
                } else {
                    sender.sendMessage(plugin.getConfigManager().prefix("&cLicense invalid: " + lm.getInvalidReason()));
                }
            }
            case "info" -> {
                if (!lm.isValid()) {
                    sender.sendMessage(plugin.getConfigManager().prefix("&cLicense is not valid."));
                    return true;
                }
                sender.sendMessage(com.staffmod.utils.Legacy.color("&8--- &cLicense Info &8---"));
                sender.sendMessage(com.staffmod.utils.Legacy.color(" &8> &7Key: &f" + maskKey(lm.getKey())));
                sender.sendMessage(com.staffmod.utils.Legacy.color(" &8> &7Holder: &f" + lm.getHolder()));
                if (lm.getServer() != null && !lm.getServer().isBlank()) {
                    sender.sendMessage(com.staffmod.utils.Legacy.color(" &8> &7Server: &f" + lm.getServer()));
                }
                if (lm.getExpiresAt() != null) {
                    sender.sendMessage(com.staffmod.utils.Legacy.color(" &8> &7Expires: &e" + lm.getExpiresAt().format(DATE_FMT)));
                    long days = lm.getDaysUntilExpiry();
                    if (days <= 7) {
                        sender.sendMessage(com.staffmod.utils.Legacy.color(" &8> &7Remaining: &c" + days + " days"));
                    } else {
                        sender.sendMessage(com.staffmod.utils.Legacy.color(" &8> &7Remaining: &a" + days + " days"));
                    }
                } else {
                    sender.sendMessage(com.staffmod.utils.Legacy.color(" &8> &7Expires: &aLifetime"));
                }
                sender.sendMessage(com.staffmod.utils.Legacy.color(" &8> &7Features: &f" + String.join(", ", lm.getFeatures())));
            }
            case "check" -> {
                if (lm.isValid()) {
                    sender.sendMessage(plugin.getConfigManager().prefix("&aLicense is valid."));
                } else {
                    sender.sendMessage(plugin.getConfigManager().prefix("&cLicense is invalid: " + lm.getInvalidReason()));
                }
            }
            default -> {
                sendUsage(sender);
            }
        }
        return true;
    }

    private void sendStatus(CommandSender sender, LicenseManager lm) {
        sender.sendMessage(com.staffmod.utils.Legacy.color("&8--- &cStaffModeration+ License &8---"));
        if (lm.isValid()) {
            sender.sendMessage(com.staffmod.utils.Legacy.color(" &8> &7Status: &aVALID"));
            sender.sendMessage(com.staffmod.utils.Legacy.color(" &8> &7Holder: &f" + lm.getHolder()));
            if (lm.getExpiresAt() != null) {
                long days = lm.getDaysUntilExpiry();
                String color = days <= 7 ? "&c" : days <= 30 ? "&e" : "&a";
                sender.sendMessage(com.staffmod.utils.Legacy.color(" &8> &7Expires: " + color + lm.getExpiresAt().format(DATE_FMT) + " &7(" + days + " days)"));
            } else {
                sender.sendMessage(com.staffmod.utils.Legacy.color(" &8> &7Expires: &aLifetime"));
            }
        } else {
            sender.sendMessage(com.staffmod.utils.Legacy.color(" &8> &7Status: &cINVALID"));
            sender.sendMessage(com.staffmod.utils.Legacy.color(" &8> &7Reason: &c" + lm.getInvalidReason()));
        }
        sender.sendMessage(com.staffmod.utils.Legacy.color(" &8> &7Use &f/license info &7for details."));
    }

    private void sendUsage(CommandSender sender) {
        sender.sendMessage(com.staffmod.utils.Legacy.color("&8--- &c/license usage &8---"));
        sender.sendMessage(com.staffmod.utils.Legacy.color(" &8- &f/license &7- Show license status"));
        sender.sendMessage(com.staffmod.utils.Legacy.color(" &8- &f/license info &7- Show full license info"));
        sender.sendMessage(com.staffmod.utils.Legacy.color(" &8- &f/license set <key> &7- Set a new license key"));
        sender.sendMessage(com.staffmod.utils.Legacy.color(" &8- &f/license reload &7- Reload the license"));
        sender.sendMessage(com.staffmod.utils.Legacy.color(" &8- &f/license check &7- Validate the current license"));
    }

    /** Mask the middle of a license key for display */
    private String maskKey(String key) {
        if (key == null) return key;
        String upper = key.toUpperCase();
        if (upper.startsWith("CROWZ-")) {
            // CROWZ-XXXXX-XXXXX-XXXXX → CROWZ-XXXXX-XXXXX-XXXXX
            return key;
        }
        if (key.length() >= 29) {
            return key.substring(0, 5) + "-XXXXX-XXXXX-XXXXX-" + key.substring(24);
        }
        return key;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                                @NotNull String alias, @NotNull String[] args) {
        if (!sender.hasPermission("staffmod.license")) return List.of();
        if (args.length == 1) {
            return filterStartsWith(List.of("set", "reload", "info", "check"), args[0]);
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("set")) {
            return List.of("<license-key>");
        }
        return List.of();
    }

    private List<String> filterStartsWith(List<String> options, String prefix) {
        List<String> result = new ArrayList<>();
        for (String s : options) {
            if (s.toLowerCase().startsWith(prefix.toLowerCase())) result.add(s);
        }
        return result;
    }
}
