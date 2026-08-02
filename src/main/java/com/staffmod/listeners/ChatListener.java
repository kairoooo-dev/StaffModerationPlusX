package com.staffmod.listeners;

import com.staffmod.StaffModerationPlus;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class ChatListener implements Listener {
    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacyAmpersand();
    private static final long STALE_MS = 15 * 60 * 1000L;

    private final StaffModerationPlus plugin;
    private final Map<UUID, Long> lastMessageTimes = new ConcurrentHashMap<>();

    public ChatListener(StaffModerationPlus plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();

        if (plugin.getStaffChatManager().isToggled(player.getUniqueId())) {
            event.setCancelled(true);
            plugin.getStaffChatManager().sendStaffChat(player, event.getMessage());
            return;
        }

        if (plugin.getChatManager().isChatLocked() && !player.hasPermission("staffmod.bypass")) {
            event.setCancelled(true);
            player.sendMessage(color("&cThe chat is currently locked."));
            return;
        }

        int slow = plugin.getChatManager().getSlowChatSeconds();
        if (slow > 0 && !player.hasPermission("staffmod.bypass")) {
            long now = System.currentTimeMillis();
            long last = lastMessageTimes.getOrDefault(player.getUniqueId(), 0L);
            if (now - last < slow * 1000L) {
                event.setCancelled(true);
                int remaining = (int) ((slow * 1000L - (now - last)) / 1000) + 1;
                player.sendMessage(color("&cPlease wait " + remaining + "s before sending another message."));
                return;
            }
            lastMessageTimes.put(player.getUniqueId(), now);
        }

        if (lastMessageTimes.size() > 200) {
            lastMessageTimes.entrySet().removeIf(entry ->
                    now() - entry.getValue() > STALE_MS);
        }

        if (!event.isCancelled() && plugin.getSocialSpyManager().hasSpies()) {
            plugin.getSocialSpyManager().sendSpy(color(
                    "&8[&cSpy&8] &7" + player.getName() + "&8: &f" + event.getMessage()));
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        if (!plugin.getSocialSpyManager().hasSpies()) return;
        Player player = event.getPlayer();
        plugin.getSocialSpyManager().sendSpy(color(
                "&8[&cSpy&8] &7" + player.getName() + "&8: &f/" + event.getMessage()));
    }

    private static long now() {
        return System.currentTimeMillis();
    }

    private static Component color(String message) {
        return LEGACY.deserialize(message);
    }
}
