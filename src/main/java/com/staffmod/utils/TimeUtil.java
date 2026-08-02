package com.staffmod.utils;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public final class TimeUtil {
    private static final DateTimeFormatter FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());

    private TimeUtil() {}

    public static String format(Instant instant) {
        return instant == null ? "Never" : FORMAT.format(instant);
    }

    public static String format(long millis) {
        return millis <= 0 ? "Never" : FORMAT.format(Instant.ofEpochMilli(millis));
    }

    /** Formats a duration like "3d 4h 12m" from a past timestamp. */
    public static String ago(long millis) {
        if (millis <= 0) return "Never";
        long seconds = (System.currentTimeMillis() - millis) / 1000;
        if (seconds < 60) return seconds + "s ago";
        long minutes = seconds / 60;
        if (minutes < 60) return minutes + "m ago";
        long hours = minutes / 60;
        if (hours < 24) return hours + "h ago";
        long days = hours / 24;
        if (days < 30) return days + "d ago";
        long months = days / 30;
        if (months < 12) return months + "mo ago";
        return (months / 12) + "y ago";
    }
}
