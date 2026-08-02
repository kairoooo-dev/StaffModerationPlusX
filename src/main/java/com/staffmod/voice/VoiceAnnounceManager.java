package com.staffmod.voice;

import com.staffmod.StaffModerationPlus;
import de.maxhenkel.voicechat.api.BukkitVoicechatService;
import de.maxhenkel.voicechat.api.VoicechatApi;
import de.maxhenkel.voicechat.api.VoicechatConnection;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatServerApi;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import de.maxhenkel.voicechat.api.events.MicrophonePacketEvent;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

/**
 * Simple Voice Chat integration.
 *
 * Players who enable /voiceannounce have every microphone packet relayed to
 * all online players (connected to Simple Voice Chat) as a static sound
 * packet, so everyone on the server hears them regardless of distance.
 */
public class VoiceAnnounceManager implements VoicechatPlugin, Listener {
    public static final String PLUGIN_ID = "staffmod_voiceannounce";

    private final StaffModerationPlus plugin;
    private final Set<UUID> announcers = ConcurrentHashMap.newKeySet();
    private volatile boolean connected = false;

    public VoiceAnnounceManager(StaffModerationPlus plugin) {
        this.plugin = plugin;
    }

    /** Registers this plugin with the Simple Voice Chat Bukkit service. */
    public void register() {
        if (connected) return;
        if (!plugin.getConfig().getBoolean("voice-announce.enabled", true)) {
            plugin.getLogger().info("Voice announce is disabled in config.yml.");
            return;
        }
        BukkitVoicechatService service = plugin.getServer().getServicesManager()
                .load(BukkitVoicechatService.class);
        if (service == null) {
            plugin.getLogger().info("Simple Voice Chat not found. /voiceannounce is unavailable.");
            return;
        }
        service.registerPlugin(this);
        connected = true;
        plugin.getLogger().info("Simple Voice Chat integration registered. /voiceannounce is available.");
    }

    /** Unregisters this plugin from the Simple Voice Chat Bukkit service. */
    public void unregister() {
        if (!connected) return;
        try {
            plugin.getServer().getServicesManager().unregister(this);
        } catch (IllegalArgumentException ignored) {
            // Not registered with the services manager.
        }
        connected = false;
        announcers.clear();
    }

    @Override
    public String getPluginId() {
        return PLUGIN_ID;
    }

    @Override
    public void initialize(VoicechatApi api) {
    }

    @Override
    public void registerEvents(EventRegistration registration) {
        registration.registerEvent(MicrophonePacketEvent.class, this::onMicrophone);
    }

    private void onMicrophone(MicrophonePacketEvent event) {
        if (event.getSenderConnection() == null) return;
        Object playerObj = event.getSenderConnection().getPlayer().getPlayer();
        if (!(playerObj instanceof Player player)) return;
        if (!announcers.contains(player.getUniqueId())) return;

        // The mic packet is relayed manually below, so stop the normal proximity routing.
        event.cancel();

        VoicechatServerApi api = event.getVoicechat();
        for (Player online : Bukkit.getOnlinePlayers()) {
            if (online.getUniqueId().equals(player.getUniqueId())) continue;
            VoicechatConnection connection = api.getConnectionOf(online.getUniqueId());
            if (connection == null) continue;
            try {
                api.sendStaticSoundPacketTo(connection, event.getPacket().toStaticSoundPacket());
            } catch (Exception e) {
                plugin.getLogger().log(Level.WARNING,
                        "Failed to send voice announce packet to " + online.getName(), e);
            }
        }
    }

    public boolean isActive(UUID uuid) {
        return announcers.contains(uuid);
    }

    /** @return true if the announce state changed. */
    public boolean setActive(UUID uuid, boolean active) {
        if (active) {
            return announcers.add(uuid);
        }
        return announcers.remove(uuid);
    }

    public Set<UUID> getActiveAnnouncers() {
        return Set.copyOf(announcers);
    }

    public boolean isConnected() {
        return connected;
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        announcers.remove(event.getPlayer().getUniqueId());
    }
}
