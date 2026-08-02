package com.staffmod.managers;

import com.staffmod.StaffModerationPlus;

public class ChatManager {
    private final StaffModerationPlus plugin;
    private boolean chatLocked = false;
    private int slowChatSeconds = 0;

    public ChatManager(StaffModerationPlus plugin) { this.plugin = plugin; }

    public boolean isChatLocked() { return chatLocked; }
    public void setChatLocked(boolean locked) { this.chatLocked = locked; }

    public int getSlowChatSeconds() { return slowChatSeconds; }
    public void setSlowChatSeconds(int seconds) { this.slowChatSeconds = Math.max(0, seconds); }
    public void disableSlowChat() { this.slowChatSeconds = 0; }
}
