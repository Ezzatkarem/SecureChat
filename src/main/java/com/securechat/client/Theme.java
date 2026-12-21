package com.securechat.client;

import java.awt.Color;
import java.awt.Font;

/** Colours, fonts and radii used by the SecureChat dark theme. */
public final class Theme {

    private Theme() {}

    // surfaces
    public static final Color BG = new Color(0x0D1015);
    public static final Color SURFACE = new Color(0x141920);
    public static final Color SURFACE_2 = new Color(0x1A212A);
    public static final Color SURFACE_3 = new Color(0x212934);
    public static final Color BUBBLE_OTHER = new Color(0x1D242E);
    public static final Color BORDER = new Color(0x242C37);

    // accent
    public static final Color ACCENT = new Color(0x6D5BF7);
    public static final Color ACCENT_HOVER = new Color(0x8272FF);
    public static final Color ACCENT_SOFT = new Color(0x2A2551);

    // text
    public static final Color TEXT = new Color(0xE9EDF3);
    public static final Color MUTED = new Color(0x8B96A5);
    public static final Color FAINT = new Color(0x5B6572);

    // status
    public static final Color ONLINE = new Color(0x22C55E);
    public static final Color REC = new Color(0xEF4444);

    // type
    public static final Font H1 = new Font(Font.SANS_SERIF, Font.BOLD, 24);
    public static final Font H2 = new Font(Font.SANS_SERIF, Font.BOLD, 15);
    public static final Font BODY = new Font(Font.SANS_SERIF, Font.PLAIN, 14);
    public static final Font BODY_BOLD = new Font(Font.SANS_SERIF, Font.BOLD, 13);
    public static final Font SMALL = new Font(Font.SANS_SERIF, Font.PLAIN, 12);
    public static final Font TINY = new Font(Font.SANS_SERIF, Font.BOLD, 10);

    private static final Color[] NAMES = {
            new Color(0x60A5FA), new Color(0x34D399), new Color(0xFBBF24),
            new Color(0xF472B6), new Color(0xA78BFA), new Color(0x22D3EE),
            new Color(0xFB923C), new Color(0x4ADE80)
    };

    /** A stable, pleasant colour per user name. */
    public static Color nameColor(String name) {
        if (name == null || name.isEmpty()) return NAMES[0];
        return NAMES[Math.abs(name.hashCode()) % NAMES.length];
    }

    /** One or two letters for an avatar. */
    public static String initials(String name) {
        if (name == null || name.trim().isEmpty()) return "?";
        String[] parts = name.trim().split("\\s+");
        if (parts.length >= 2 && !parts[1].isEmpty())
            return ("" + parts[0].charAt(0) + parts[1].charAt(0)).toUpperCase();
        return name.trim().substring(0, 1).toUpperCase();
    }
}
