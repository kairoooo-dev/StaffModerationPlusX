package com.staffmod.utils;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

public final class Legacy {
    private static final LegacyComponentSerializer AMPERSAND = LegacyComponentSerializer.legacyAmpersand();
    private static final LegacyComponentSerializer SECTION = LegacyComponentSerializer.legacySection();

    private Legacy() {}

    /** Deserializes a legacy ampersand-colored string into a Component. */
    public static Component color(String message) {
        return AMPERSAND.deserialize(message);
    }

    /** Deserializes a legacy section-sign-colored string (e.g. from getKickMessage) into a Component. */
    public static Component section(String message) {
        return SECTION.deserialize(message);
    }
}
