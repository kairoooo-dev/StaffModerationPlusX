package com.staffmod.utils;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import com.staffmod.StaffModerationPlus;

import java.io.File;
import java.util.List;
import java.util.stream.Collectors;

public class ConfigManager {
    private final StaffModerationPlus plugin;
    private FileConfiguration config;
    private final MiniMessage miniMessage = MiniMessage.miniMessage();

    public ConfigManager(StaffModerationPlus plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        plugin.saveDefaultConfig();
        plugin.reloadConfig();
        this.config = plugin.getConfig();
    }

    public String getPrefix() {
        return config.getString("messages.prefix", "&8[&cStaffMod&8]&r ");
    }

    public Component getPrefixed(String path, String... placeholders) {
        String msg = config.getString(path, "");
        if (msg.isEmpty()) return Component.empty();
        for (int i = 0; i < placeholders.length; i += 2) {
            msg = msg.replace("%" + placeholders[i] + "%", placeholders[i + 1]);
        }
        String legacy = getPrefix() + msg;
        return LegacyComponentSerializer.legacyAmpersand().deserialize(legacy);
    }

    public Component getMessage(String path, String... placeholders) {
        String msg = config.getString(path, "");
        return LegacyComponentSerializer.legacyAmpersand().deserialize(apply(msg, placeholders));
    }

    public Component prefix(String message, String... placeholders) {
        return LegacyComponentSerializer.legacyAmpersand()
                .deserialize(getPrefix() + apply(message, placeholders));
    }

    public void broadcast(String path, String... placeholders) {
        String msg = config.getString(path, "");
        if (!msg.isEmpty()) {
            org.bukkit.Bukkit.broadcast(LegacyComponentSerializer.legacyAmpersand().deserialize(apply(msg, placeholders)));
        }
    }

    private static String apply(String msg, String... placeholders) {
        if (msg == null) return "";
        for (int i = 0; i < placeholders.length; i += 2) {
            msg = msg.replace("%" + placeholders[i] + "%", placeholders[i + 1]);
        }
        return msg;
    }

    public List<Component> getMessageList(String path, String... placeholders) {
        List<String> lines = config.getStringList(path);
        return lines.stream()
                .map(line -> {
                    for (int i = 0; i < placeholders.length; i += 2) {
                        line = line.replace("%" + placeholders[i] + "%", placeholders[i + 1]);
                    }
                    return LegacyComponentSerializer.legacyAmpersand().deserialize(line);
                })
                .collect(Collectors.toList());
    }

    public String getKickMessage(String path, String... placeholders) {
        String msg = config.getString(path, "");
        for (int i = 0; i < placeholders.length; i += 2) {
            msg = msg.replace("%" + placeholders[i] + "%", placeholders[i + 1]);
        }
        return msg.replace("\\n", "\n").replace("&", "\u00a7");
    }

    public FileConfiguration getConfig() { return config; }
}
