package com.staffmod.managers;

import com.staffmod.StaffModerationPlus;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.logging.Level;
import java.util.regex.Pattern;

/**
 * Sends staff action logs to Discord via rich embeds.
 * Configure the URL with /setwebhook <url> (stored in config.yml).
 */
public class WebhookManager {
    private static final Pattern COLOR_CODES = Pattern.compile("[&\u00a7][0-9a-fk-orx]|&#[0-9a-fA-F]{6}");
    private static final String WEBHOOK_USERNAME = "StaffMod";
    private static final String FOOTER_TEXT = "StaffModerationPlus";
    private static final String MC_HEADS = "https://mc-heads.net/avatar/%s/128";
    private static final String MC_HEADS_HD = "https://mc-heads.net/avatar/%s/128";

    private final StaffModerationPlus plugin;
    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();
    private volatile String webhookUrl = "";
    private volatile String avatarUrl = "";

    public WebhookManager(StaffModerationPlus plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        webhookUrl = plugin.getConfig().getString("webhook.url", "");
        avatarUrl = plugin.getConfig().getString("webhook.avatar", "");
        if (avatarUrl == null || avatarUrl.isBlank()) {
            avatarUrl = "https://mc-heads.net/avatar/Steve/128";
        }
    }

    public boolean isConfigured() {
        return webhookUrl != null && !webhookUrl.isBlank();
    }

    public String getWebhookUrl() {
        return webhookUrl;
    }

    /** @return true if the URL was accepted and saved. */
    public boolean setWebhook(String url) {
        if (url == null || url.isBlank()) return false;
        URI uri;
        try {
            uri = URI.create(url.trim());
        } catch (IllegalArgumentException e) {
            return false;
        }
        if (uri.getScheme() == null || !uri.getScheme().equalsIgnoreCase("https")
                || uri.getHost() == null || !uri.getHost().toLowerCase().contains("discord")) {
            return false;
        }
        webhookUrl = url.trim();
        plugin.getConfig().set("webhook.url", webhookUrl);
        plugin.saveConfig();
        return true;
    }

    public void clear() {
        webhookUrl = "";
        plugin.getConfig().set("webhook.url", "");
        plugin.saveConfig();
    }

    // ─── Action definitions ───────────────────────────────────────────

    public enum Action {
        BAN, TEMPBAN, BAN_IP, TEMPBAN_IP, UNBAN, UNBAN_IP,
        KICK, WARN, REPORT, NOTE,
        FREEZE, UNFREEZE, VANISH,
        MAINTENANCE_ON, MAINTENANCE_OFF,
        CHAT_CLEAR, CHAT_LOCK, CHAT_UNLOCK, SLOW_CHAT
    }

    private static int colorOf(Action action) {
        return switch (action) {
            case BAN, BAN_IP, KICK               -> 0xED4245;  // Red
            case TEMPBAN, TEMPBAN_IP             -> 0xFEE75C;  // Yellow
            case UNBAN, UNBAN_IP                 -> 0x57F287;  // Green
            case WARN, REPORT                    -> 0xFEE75C;  // Yellow
            case NOTE                            -> 0x99AAB5;  // Grey
            case FREEZE                          -> 0x5865F2;  // Blurple
            case UNFREEZE                        -> 0x57F287;  // Green
            case VANISH                          -> 0xEB459E;  // Fuchsia
            case MAINTENANCE_ON, MAINTENANCE_OFF -> 0x57F287;  // Green
            case CHAT_CLEAR, CHAT_LOCK, CHAT_UNLOCK, SLOW_CHAT -> 0x5865F2; // Blurple
        };
    }

    private static String titleOf(Action action) {
        return switch (action) {
            case BAN            -> "\u26d4  BAN";
            case TEMPBAN        -> "\u23f0  TEMP BAN";
            case BAN_IP         -> "\u26d4  IP BAN";
            case TEMPBAN_IP     -> "\u23f0  IP TEMP BAN";
            case UNBAN          -> "\u2705  UNBAN";
            case UNBAN_IP       -> "\u2705  IP UNBAN";
            case KICK           -> "\ud83d\udc62  KICK";
            case WARN           -> "\u26a0  WARN";
            case REPORT         -> "\ud83d\udea8  REPORT";
            case NOTE           -> "\u270f  NOTE";
            case FREEZE         -> "\u2744  FREEZE";
            case UNFREEZE       -> "\ud83d\udd25  UNFREEZE";
            case VANISH         -> "\ud83d\udc7b  VANISH";
            case MAINTENANCE_ON  -> "\ud83d\udd27  MAINTENANCE ON";
            case MAINTENANCE_OFF -> "\ud83d\udd27  MAINTENANCE OFF";
            case CHAT_CLEAR     -> "\ud83d\uddd1  CHAT CLEARED";
            case CHAT_LOCK      -> "\ud83d\udd12  CHAT LOCKED";
            case CHAT_UNLOCK    -> "\ud83d\udd13  CHAT UNLOCKED";
            case SLOW_CHAT      -> "\ud83d\udc0c  SLOW CHAT";
        };
    }

    private static String descriptionOf(Action action) {
        return switch (action) {
            case BAN             -> "Player has been **permanently** removed from the server.";
            case TEMPBAN         -> "Player has been **temporarily** removed from the server.";
            case BAN_IP          -> "Player has been **permanently IP banned** from the server.";
            case TEMPBAN_IP      -> "Player has been **temporarily IP banned** from the server.";
            case UNBAN           -> "Player's ban has been **lifted**.";
            case UNBAN_IP        -> "Player's IP ban has been **lifted**.";
            case KICK            -> "Player has been **removed** from the server.";
            case WARN            -> "Player has received an official **warning**.";
            case REPORT          -> "A new report has been **submitted**.";
            case NOTE            -> "A staff note has been **added** to the player's record.";
            case FREEZE          -> "Player has been **frozen** in place.";
            case UNFREEZE        -> "Player has been **unfrozen**.";
            case VANISH          -> "Staff member has toggled **vanish**.";
            case MAINTENANCE_ON  -> "Server maintenance mode has been **enabled**.";
            case MAINTENANCE_OFF -> "Server maintenance mode has been **disabled**.";
            case CHAT_CLEAR      -> "Server chat has been **cleared**.";
            case CHAT_LOCK       -> "Server chat has been **locked**.";
            case CHAT_UNLOCK     -> "Server chat has been **unlocked**.";
            case SLOW_CHAT       -> "Server chat **slow mode** has been activated.";
        };
    }

    // ─── Public API ───────────────────────────────────────────────────

    /**
     * Send an embed (no target player). Fields are triplets [name, value, inline].
     */
    public void log(Action action, String... fieldTriplets) {
        if (!isConfigured()) return;
        if (fieldTriplets.length % 3 != 0)
            throw new IllegalArgumentException("fieldTriplets length must be multiple of 3");
        sendEmbed(buildEmbedJson(action, null, null, fieldTriplets));
    }

    /**
     * Log with target player + staff name. Fields are triplets [name, value, inline].
     */
    public void logWithTarget(Action action, String targetName, String... fieldTriplets) {
        if (!isConfigured()) return;
        if (fieldTriplets.length % 3 != 0)
            throw new IllegalArgumentException("fieldTriplets length must be multiple of 3");
        sendEmbed(buildEmbedJson(action, targetName, null, fieldTriplets));
    }

    /**
     * Log with target player + staff name (shown in author). Fields are triplets [name, value, inline].
     */
    public void logWithStaff(Action action, String targetName, String staffName, String... fieldTriplets) {
        if (!isConfigured()) return;
        if (fieldTriplets.length % 3 != 0)
            throw new IllegalArgumentException("fieldTriplets length must be multiple of 3");
        sendEmbed(buildEmbedJson(action, targetName, staffName, fieldTriplets));
    }

    /** Sends a test embed to verify the webhook is working. */
    public void test() {
        if (!isConfigured()) return;
        String json = "{\"username\":\"" + esc(WEBHOOK_USERNAME) + "\","
                + "\"avatar_url\":\"" + esc(avatarUrl) + "\","
                + "\"embeds\":[{"
                + "\"title\":\"\u2705  WEBHOOK TEST\","
                + "\"description\":\"The webhook is **working correctly**.\\nThis message was sent from **StaffModerationPlus**.\","
                + "\"color\":5763719,"
                + "\"author\":{\"name\":\"StaffMod\",\"icon_url\":\"" + esc(String.format(MC_HEADS, "StaffMod")) + "\"},"
                + "\"timestamp\":\"" + Instant.now() + "\","
                + "\"footer\":{\"text\":\"" + esc(FOOTER_TEXT) + "\"}"
                + "}]}";
        sendEmbed(json);
    }

    // ─── Internal ─────────────────────────────────────────────────────

    private String buildEmbedJson(Action action, String targetName, String staffName, String[] fieldTriplets) {
        StringBuilder fieldsJson = new StringBuilder();
        for (int i = 0; i < fieldTriplets.length; i += 3) {
            if (i > 0) fieldsJson.append(',');
            String val = esc(stripColors(fieldTriplets[i + 1]));
            fieldsJson.append("{\"name\":\"").append(esc("\u200b " + stripColors(fieldTriplets[i])))
                    .append("\",\"value\":\"").append(val)
                    .append("\",\"inline\":").append(Boolean.parseBoolean(fieldTriplets[i + 2]))
                    .append('}');
        }

        StringBuilder json = new StringBuilder();
        json.append("{\"username\":\"").append(esc(WEBHOOK_USERNAME)).append("\",");
        json.append("\"avatar_url\":\"").append(esc(avatarUrl)).append("\",");
        json.append("\"embeds\":[{");
        json.append("\"title\":\"").append(esc(titleOf(action))).append("\",");
        json.append("\"description\":\"").append(esc(descriptionOf(action))).append("\",");
        json.append("\"color\":").append(colorOf(action)).append(",");

        // Author field — shows staff name with their MC head
        if (staffName != null && !staffName.isBlank()) {
            json.append("\"author\":{\"name\":\"")
                    .append(esc(staffName))
                    .append("\",\"icon_url\":\"")
                    .append(esc(String.format(MC_HEADS, staffName)))
                    .append("\"},");
        }

        // Player head thumbnail + NameMC profile link
        if (targetName != null && !targetName.isBlank()) {
            json.append("\"thumbnail\":{\"url\":\"").append(esc(String.format(MC_HEADS, targetName))).append("\"},");
            String profileField = "{\"name\":\"\u200b Player\",\"value\":\"[" + esc(targetName)
                    + "](https://namemc.com/profile/" + esc(targetName) + ")\",\"inline\":true}";
            if (fieldsJson.length() > 0) fieldsJson.insert(0, profileField + ",");
            else fieldsJson.append(profileField);
        }

        json.append("\"fields\":[").append(fieldsJson).append("],");
        json.append("\"timestamp\":\"").append(Instant.now()).append("\",");
        json.append("\"footer\":{\"text\":\"").append(esc(FOOTER_TEXT))
                .append("\",\"icon_url\":\"").append(esc(avatarUrl)).append("\"}");
        json.append("}]}");
        return json.toString();
    }

    private void sendEmbed(String json) {
        client.sendAsync(buildRequest(json), HttpResponse.BodyHandlers.ofString())
                .thenAccept(response -> {
                    int code = response.statusCode();
                    if (code < 200 || code >= 300) {
                        plugin.getLogger().log(Level.WARNING,
                                "Webhook HTTP " + code + ": " + response.body());
                    }
                })
                .exceptionally(ex -> {
                    plugin.getLogger().log(Level.WARNING, "Webhook send failed", ex);
                    return null;
                });
    }

    private HttpRequest buildRequest(String json) {
        return HttpRequest.newBuilder()
                .uri(URI.create(webhookUrl))
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/json")
                .header("User-Agent", "StaffModerationPlus/" + plugin.getDescription().getVersion())
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();
    }

    private static String esc(String s) {
        StringBuilder sb = new StringBuilder(s.length() + 16);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"'  -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) sb.append(String.format("\\u%04x", (int) c));
                    else sb.append(c);
                }
            }
        }
        return sb.toString();
    }

    private static String stripColors(String message) {
        return COLOR_CODES.matcher(message).replaceAll("");
    }
}
