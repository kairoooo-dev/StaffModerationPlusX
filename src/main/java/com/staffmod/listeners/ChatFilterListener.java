package com.staffmod.listeners;

import com.staffmod.StaffModerationPlus;
import net.kyori.adventure.text.Component;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;

public class ChatFilterListener implements Listener {
    private final StaffModerationPlus plugin;

    public ChatFilterListener(StaffModerationPlus plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(AsyncPlayerChatEvent event) {
        String message = event.getMessage();
        String filtered = plugin.getChatFilterManager().filterMessage(message);
        
        if (!message.equals(filtered)) {
            event.setMessage(filtered);
        }
    }
}
