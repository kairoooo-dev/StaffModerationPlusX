package com.staffmod.managers;

import com.staffmod.StaffModerationPlus;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.stream.Collectors;

public class WebPanelManager {
    private static final String DEFAULT_TOKEN = "change-me";

    private final StaffModerationPlus plugin;
    private HttpServer server;
    private volatile String cachedHtml;

    public WebPanelManager(StaffModerationPlus plugin) {
        this.plugin = plugin;
    }

    public void start() {
        if (!plugin.getConfig().getBoolean("web-panel.enabled", false)) {
            return;
        }

        String token = plugin.getConfig().getString("web-panel.token", DEFAULT_TOKEN);
        if (token == null || token.isBlank() || DEFAULT_TOKEN.equals(token)) {
            plugin.getLogger().warning("Web panel is enabled but web-panel.token is not changed. Panel was not started.");
            return;
        }

        String host = plugin.getConfig().getString("web-panel.host", "127.0.0.1");
        int port = plugin.getConfig().getInt("web-panel.port", 8765);

        try {
            server = HttpServer.create(new InetSocketAddress(host, port), 0);
            server.createContext("/", this::handleIndex);
            server.createContext("/api/server", this::handleServer);
            server.createContext("/api/players", this::handlePlayers);
            server.createContext("/action", this::handleAction);
            server.setExecutor(Executors.newSingleThreadExecutor(r -> {
                Thread thread = new Thread(r, "StaffModerationPlus-WebPanel");
                thread.setDaemon(true);
                return thread;
            }));
            server.start();
            plugin.getLogger().info("Web panel listening on http://" + host + ":" + port);
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to start web panel", e);
        }
    }

    public void stop() {
        if (server != null) {
            server.stop(0);
            server = null;
        }
    }

    private void handleIndex(HttpExchange exchange) throws IOException {
        if (!"GET".equals(exchange.getRequestMethod())) {
            send(exchange, 405, "Method not allowed", "text/plain; charset=utf-8");
            return;
        }
        send(exchange, 200, html(), "text/html; charset=utf-8");
    }

    private void handleServer(HttpExchange exchange) throws IOException {
        if (!isAuthorized(exchange)) {
            send(exchange, 401, "{\"error\":\"unauthorized\"}", "application/json; charset=utf-8");
            return;
        }
        try {
            String json = callSync(() -> "{"
                    + "\"name\":\"" + jsonEscape(Bukkit.getServer().getName()) + "\","
                    + "\"version\":\"" + jsonEscape(Bukkit.getServer().getVersion()) + "\","
                    + "\"address\":\"" + jsonEscape(serverAddress()) + "\","
                    + "\"onlinePlayers\":" + Bukkit.getOnlinePlayers().size() + ","
                    + "\"maxPlayers\":" + Bukkit.getMaxPlayers()
                    + "}");
            send(exchange, 200, json, "application/json; charset=utf-8");
        } catch (Exception e) {
            plugin.getLogger().log(Level.WARNING, "Failed to read web panel server status", e);
            send(exchange, 500, "{\"error\":\"server error\"}", "application/json; charset=utf-8");
        }
    }

    private void handlePlayers(HttpExchange exchange) throws IOException {
        if (!isAuthorized(exchange)) {
            send(exchange, 401, "{\"error\":\"unauthorized\"}", "application/json; charset=utf-8");
            return;
        }
        try {
            String json = callSync(() -> Bukkit.getOnlinePlayers().stream()
                    .map(player -> "{"
                            + "\"name\":\"" + jsonEscape(player.getName()) + "\","
                            + "\"uuid\":\"" + player.getUniqueId() + "\","
                            + "\"ping\":" + player.getPing() + ","
                            + "\"world\":\"" + jsonEscape(player.getWorld().getName()) + "\","
                            + "\"frozen\":" + plugin.getPunishmentManager().isFrozen(player.getUniqueId())
                            + "}")
                    .collect(Collectors.joining(",", "[", "]")));
            send(exchange, 200, json, "application/json; charset=utf-8");
        } catch (Exception e) {
            plugin.getLogger().log(Level.WARNING, "Failed to list web panel players", e);
            send(exchange, 500, "{\"error\":\"server error\"}", "application/json; charset=utf-8");
        }
    }

    private void handleAction(HttpExchange exchange) throws IOException {
        if (!"POST".equals(exchange.getRequestMethod())) {
            send(exchange, 405, "Method not allowed", "text/plain; charset=utf-8");
            return;
        }
        if (!isAuthorized(exchange)) {
            send(exchange, 401, "Unauthorized", "text/plain; charset=utf-8");
            return;
        }

        Map<String, String> form = queryParams(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
        String action = form.getOrDefault("action", "");
        String name = form.getOrDefault("player", "");
        String message = form.getOrDefault("message", "");

        try {
            String result = callSync(() -> runAction(action, name, message));
            send(exchange, 200, result, "text/plain; charset=utf-8");
        } catch (Exception e) {
            plugin.getLogger().log(Level.WARNING, "Failed to run web panel action", e);
            send(exchange, 500, "Server error", "text/plain; charset=utf-8");
        }
    }

    private String runAction(String action, String name, String message) {
        Player player = Bukkit.getPlayerExact(name);
        if (player == null) {
            return "Player not found.";
        }

        switch (action) {
            case "kick" -> {
                String reason = message.isBlank() ? "Kicked from web panel" : message;
                player.kick(Component.text(reason));
                return "Kicked " + player.getName() + ".";
            }
            case "freeze" -> {
                plugin.getPunishmentManager().freeze(player.getUniqueId(), null);
                player.sendMessage(Component.text("You have been frozen by staff."));
                return "Frozen " + player.getName() + ".";
            }
            case "unfreeze" -> {
                plugin.getPunishmentManager().unfreeze(player.getUniqueId());
                player.sendMessage(Component.text("You have been unfrozen by staff."));
                return "Unfrozen " + player.getName() + ".";
            }
            case "message" -> {
                if (message.isBlank()) {
                    return "Message cannot be empty.";
                }
                player.sendMessage(Component.text("[Staff] " + message));
                return "Sent message to " + player.getName() + ".";
            }
            default -> {
                return "Unknown action.";
            }
        }
    }

    private boolean isAuthorized(HttpExchange exchange) {
        String configured = plugin.getConfig().getString("web-panel.token", DEFAULT_TOKEN);
        String provided = exchange.getRequestHeaders().getFirst("X-StaffMod-Token");
        if (provided == null) {
            provided = queryParams(exchange.getRequestURI().getRawQuery()).get("token");
        }
        return configured != null && !configured.isBlank() && configured.equals(provided);
    }

    private <T> T callSync(Callable<T> callable) throws Exception {
        if (Bukkit.isPrimaryThread()) {
            return callable.call();
        }
        Future<T> future = Bukkit.getScheduler().callSyncMethod(plugin, callable);
        return future.get(5, TimeUnit.SECONDS);
    }

    private Map<String, String> queryParams(String query) {
        Map<String, String> params = new LinkedHashMap<>();
        if (query == null || query.isBlank()) {
            return params;
        }
        for (String pair : query.split("&")) {
            int split = pair.indexOf('=');
            String key = split >= 0 ? pair.substring(0, split) : pair;
            String value = split >= 0 ? pair.substring(split + 1) : "";
            params.put(urlDecode(key), urlDecode(value));
        }
        return params;
    }

    private String urlDecode(String value) {
        return URLDecoder.decode(value, StandardCharsets.UTF_8);
    }

    private void send(HttpExchange exchange, int status, String body, String contentType) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream output = exchange.getResponseBody()) {
            output.write(bytes);
        }
    }

    private String jsonEscape(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private String serverAddress() {
        String ip = Bukkit.getIp();
        if (ip == null || ip.isBlank()) {
            ip = "0.0.0.0";
        }
        return ip + ":" + Bukkit.getPort();
    }

    private String html() throws IOException {
        if (cachedHtml != null) {
            return cachedHtml;
        }
        try (InputStream input = plugin.getResource("panel.html")) {
            if (input == null) {
                throw new IOException("panel.html resource is missing");
            }
            cachedHtml = new String(input.readAllBytes(), StandardCharsets.UTF_8);
            return cachedHtml;
        }
    }
}
