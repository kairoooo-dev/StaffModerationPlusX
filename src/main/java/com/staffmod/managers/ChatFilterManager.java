package com.staffmod.managers;

import com.staffmod.StaffModerationPlus;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

public class ChatFilterManager {
    private final StaffModerationPlus plugin;
    private final List<Pattern> bannedPatterns = new ArrayList<>();
    private Map<String, String> replacements = new HashMap<>();

    private static final Map<Character, Character> LEET_MAP = new HashMap<>();
    static {
        LEET_MAP.put('4', 'a'); LEET_MAP.put('@', 'a');
        LEET_MAP.put('3', 'e');
        LEET_MAP.put('1', 'i'); LEET_MAP.put('!', 'i');
        LEET_MAP.put('0', 'o');
        LEET_MAP.put('5', 's'); LEET_MAP.put('$', 's');
        LEET_MAP.put('7', 't');
        LEET_MAP.put('8', 'b');
    }

    public ChatFilterManager(StaffModerationPlus plugin) {
        this.plugin = plugin;
        loadFilter();
    }

    public void loadFilter() {
        FileConfiguration config = plugin.getConfig();
        List<String> bannedWords = config.getStringList("chat-filter.banned-words");

        bannedPatterns.clear();
        for (String word : bannedWords) {
            String trimmed = word.trim();
            if (trimmed.isEmpty()) continue;
            bannedPatterns.add(Pattern.compile("(?i)\\b" + leetRegex(trimmed) + "\\b"));
        }

        replacements = new HashMap<>();
        if (config.getConfigurationSection("chat-filter.replacements") != null) {
            for (String key : config.getConfigurationSection("chat-filter.replacements").getKeys(false)) {
                replacements.put(key, config.getString("chat-filter.replacements." + key));
            }
        }
    }

    /** Builds a regex fragment that matches a word including common leetspeak substitutions. */
    private static String leetRegex(String word) {
        StringBuilder sb = new StringBuilder();
        for (char c : word.toLowerCase().toCharArray()) {
            if (c == ' ') {
                sb.append("[\\s]+");
            } else if (Character.isLetterOrDigit(c)) {
                sb.append('[').append(Character.toLowerCase(c)).append(Character.toUpperCase(c));
                Character leet = LEET_MAP.get(c);
                if (leet != null) {
                    sb.append(leet);
                }
                sb.append(']');
            } else {
                sb.append(Pattern.quote(String.valueOf(c)));
            }
        }
        return sb.toString();
    }

    public String filterMessage(String message) {
        String filtered = message;

        for (Map.Entry<String, String> entry : replacements.entrySet()) {
            filtered = filtered.replace(entry.getKey(), entry.getValue());
        }

        for (Pattern pattern : bannedPatterns) {
            filtered = pattern.matcher(filtered).replaceAll("****");
        }
        return filtered;
    }

    public boolean isMessageBanned(String message) {
        for (Pattern pattern : bannedPatterns) {
            if (pattern.matcher(message).find()) return true;
        }
        return false;
    }
}
