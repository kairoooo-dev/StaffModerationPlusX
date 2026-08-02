package com.staffmod;

import com.staffmod.commands.*;
import com.staffmod.guicommands.*;
import com.staffmod.gui.GUIListener;
import com.staffmod.listeners.*;
import com.staffmod.managers.*;
import com.staffmod.utils.ConfigManager;
import com.staffmod.voice.VoiceAnnounceManager;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.logging.Level;

public class StaffModerationPlus extends JavaPlugin {
    private ConfigManager configManager;
    private PunishmentManager punishmentManager;
    private MaintenanceManager maintenanceManager;
    private StaffChatManager staffChatManager;
    private ChatManager chatManager;
    private VanishManager vanishManager;
    private ReportManager reportManager;
    private WarningManager warningManager;
    private NoteManager noteManager;
    private AntiDupeManager antiDupeManager;
    private ChatFilterManager chatFilterManager;
    private AltManager altManager;
    private SocialSpyManager socialSpyManager;
    private VoiceAnnounceManager voiceAnnounceManager;
    private WebhookManager webhookManager;
    private WebPanelManager webPanelManager;
    private LicenseManager licenseManager;
    private FreezeListener freezeListener;
    private InvseeCommand invseeCommand;

    @Override
    public void onEnable() {
        // License check — must be first
        licenseManager = new LicenseManager(this);
        if (!licenseManager.load()) {
            getLogger().severe("╔══════════════════════════════════════════════════╗");
            getLogger().severe("║          LICENSE REQUIRED                       ║");
            getLogger().severe("║  " + licenseManager.getInvalidReason());
            getLogger().severe("║                                                 ║");
            getLogger().severe("║  Use /license set <key> or edit license.yml     ║");
            getLogger().severe("║  Get a key from the plugin developer.           ║");
            getLogger().severe("╚══════════════════════════════════════════════════╝");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        initConfig();
        initManagers();
        initCommands();
        initListeners();
        initCleanupTask();
        initWebPanel();
        getLogger().info("StaffModeration+ v" + getDescription().getVersion() + " enabled. Licensed to: " + licenseManager.getHolder());
    }

    @Override
    public void onDisable() {
        if (voiceAnnounceManager != null) voiceAnnounceManager.unregister();
        if (webPanelManager != null) webPanelManager.stop();
        if (antiDupeManager != null) antiDupeManager.saveStorage();
        if (punishmentManager != null) punishmentManager.saveStorage();
        if (reportManager != null) reportManager.saveStorage();
        if (warningManager != null) warningManager.saveStorage();
        if (noteManager != null) noteManager.saveStorage();
        if (altManager != null) altManager.saveStorage();
        if (maintenanceManager != null) maintenanceManager.saveStorage();
        getLogger().info("StaffModeration+ disabled.");
    }

    private void initConfig() {
        saveDefaultConfig();
        configManager = new ConfigManager(this);
    }

    private void initManagers() {
        punishmentManager = new PunishmentManager(this);
        maintenanceManager = new MaintenanceManager(this);
        staffChatManager = new StaffChatManager(this);
        chatManager = new ChatManager(this);
        vanishManager = new VanishManager();
        reportManager = new ReportManager(this);
        warningManager = new WarningManager(this);
        noteManager = new NoteManager(this);
        antiDupeManager = new AntiDupeManager(this);
        chatFilterManager = new ChatFilterManager(this);
        altManager = new AltManager(this);
        socialSpyManager = new SocialSpyManager(this);
        voiceAnnounceManager = new VoiceAnnounceManager(this);
        webhookManager = new WebhookManager(this);
        voiceAnnounceManager.register();
    }

    private void initCommands() {
        registerCommand("freeze", new FreezeCommand(this));
        registerCommand("tempban", new TempBanCommand(this));
        registerCommand("tempbanip", new TempBanIpCommand(this));
        registerCommand("ban", new BanCommand(this));
        registerCommand("banip", new BanIpCommand(this));
        registerCommand("kick", new KickCommand(this));
        registerCommand("maintenance", new MaintenanceCommand(this));
        registerCommand("staffmod", new StaffModCommand(this));
        registerCommand("voiceannounce", new VoiceAnnounceCommand(this));
        registerCommand("setwebhook", new SetWebhookCommand(this));
        registerCommand("license", new LicenseCommand(this));

        invseeCommand = new InvseeCommand(this);
        registerCommand("staffgui", new GUICommand(this));
        registerCommand("unban", new UnbanCommand(this));
        registerCommand("unbanip", new UnbanIpCommand(this));
        registerCommand("history", new HistoryCommand(this));
        registerCommand("staffchat", new StaffChatCommand(this));
        registerCommand("report", new ReportCommand(this));
        registerCommand("reports", new ReportsCommand(this));
        registerCommand("stafflist", new StaffListCommand(this));
        registerCommand("vanish", new VanishCommand(this));
        registerCommand("clearchat", new ClearChatCommand(this));
        registerCommand("lockchat", new LockChatCommand(this));
        registerCommand("slowchat", new SlowChatCommand(this));
        registerCommand("warn", new WarnCommand(this));
        registerCommand("alts", new AltsCommand(this));
        registerCommand("note", new NoteCommand(this));
        registerCommand("ipview", new IpViewCommand(this));
        registerCommand("staffbroadcast", new StaffBroadcastCommand(this));
        registerCommand("invsee", invseeCommand);
        registerCommand("socialspy", new SocialSpyCommand(this));
        registerCommand("seen", new SeenCommand(this));
    }

    private void registerCommand(String name, CommandExecutor executor) {
        PluginCommand command = getCommand(name);
        if (command == null) {
            throw new IllegalStateException("Command /" + name + " is missing from plugin.yml");
        }
        command.setExecutor(executor);
        if (executor instanceof TabCompleter tabCompleter) {
            command.setTabCompleter(tabCompleter);
        }
    }

    private void initListeners() {
        freezeListener = new FreezeListener(this);
        getServer().getPluginManager().registerEvents(freezeListener, this);
        getServer().getPluginManager().registerEvents(new LoginListener(this), this);
        getServer().getPluginManager().registerEvents(new AntiDupeListener(this), this);
        getServer().getPluginManager().registerEvents(new ChatFilterListener(this), this);
        getServer().getPluginManager().registerEvents(new MaintenanceListener(this), this);
        getServer().getPluginManager().registerEvents(new ChatListener(this), this);
        getServer().getPluginManager().registerEvents(new GUIListener(this), this);
        getServer().getPluginManager().registerEvents(invseeCommand, this);
        getServer().getPluginManager().registerEvents(voiceAnnounceManager, this);
    }

    private void initCleanupTask() {
        // Punishment cleanup runs fully async: all data structures are thread-safe
        // and storage saves carry their own lock, keeping file IO off the main thread.
        getServer().getScheduler().runTaskTimerAsynchronously(this, () -> {
            try {
                punishmentManager.cleanupExpired();
            } catch (Exception e) {
                getLogger().log(Level.SEVERE, "Failed to run punishment cleanup task", e);
            }
        }, 6000L, 6000L);
    }

    private void initWebPanel() {
        webPanelManager = new WebPanelManager(this);
        webPanelManager.start();
    }

    public void reloadAll() {
        reloadConfig();
        configManager.reload();
        punishmentManager.reload();
        antiDupeManager.reload();
        chatFilterManager.loadFilter();
        altManager.reload();
        freezeListener.reload();
        webhookManager.reload();
        licenseManager.reload();
        voiceAnnounceManager.unregister();
        voiceAnnounceManager.register();
    }

    public ConfigManager getConfigManager() { return configManager; }
    public PunishmentManager getPunishmentManager() { return punishmentManager; }
    public MaintenanceManager getMaintenanceManager() { return maintenanceManager; }
    public StaffChatManager getStaffChatManager() { return staffChatManager; }
    public ChatManager getChatManager() { return chatManager; }
    public VanishManager getVanishManager() { return vanishManager; }
    public ReportManager getReportManager() { return reportManager; }
    public WarningManager getWarningManager() { return warningManager; }
    public NoteManager getNoteManager() { return noteManager; }
    public AntiDupeManager getAntiDupeManager() { return antiDupeManager; }
    public ChatFilterManager getChatFilterManager() { return chatFilterManager; }
    public AltManager getAltManager() { return altManager; }
    public SocialSpyManager getSocialSpyManager() { return socialSpyManager; }
    public VoiceAnnounceManager getVoiceAnnounceManager() { return voiceAnnounceManager; }
    public WebhookManager getWebhookManager() { return webhookManager; }
    public LicenseManager getLicenseManager() { return licenseManager; }
    public FreezeListener getFreezeListenerActionBar() { return freezeListener; }
}
