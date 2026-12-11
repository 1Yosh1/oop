package com.warehouse.ui;

import java.awt.Color;
import java.awt.Font;

/**
 * Refined slate industrial telemetry theme with legible typography scale and clear semantic contrast.
 */
public class DarkTheme {
    // --- Window & Surface Hierarchy ---
    public static final Color BG_DARK = new Color(19, 22, 28);       // Deep Slate Canvas
    public static final Color BG_PANEL = new Color(27, 31, 39);      // Dock / Header Surface
    public static final Color BG_CARD = new Color(36, 41, 52);       // Elevated Control Card
    public static final Color BG_BUTTON = new Color(49, 56, 70);     // Neutral Interactive Button
    public static final Color GRID_LINE = new Color(56, 63, 78);     // Subtle Hairline Border

    // --- Floor Visual Language ---
    public static final Color FLOOR_EMPTY = new Color(25, 28, 35);
    public static final Color SHELF_OBSTACLE = new Color(68, 75, 89);
    public static final Color HIGHWAY_LANE = new Color(36, 40, 49);
    public static final Color CHARGING_STATION = new Color(46, 204, 113);
    public static final Color INBOUND_DOCK = new Color(74, 105, 189);
    public static final Color OUTBOUND_DOCK = new Color(211, 130, 58);

    // --- Robot State Color Coding ---
    public static final Color ROBOT_IDLE = new Color(56, 152, 236);
    public static final Color ROBOT_EN_ROUTE = new Color(34, 197, 218);
    public static final Color ROBOT_CARRY = new Color(235, 87, 70);
    public static final Color ROBOT_CHARGING = new Color(46, 204, 113);
    public static final Color ROBOT_STUCK = new Color(243, 198, 35);

    // --- Aliases for Backward Compatibility ---
    public static final Color SHELF_COLOR = SHELF_OBSTACLE;
    public static final Color CHARGER_COLOR = CHARGING_STATION;
    public static final Color INBOUND_COLOR = INBOUND_DOCK;
    public static final Color OUTBOUND_COLOR = OUTBOUND_DOCK;

    // --- Text & Semantic Accents ---
    public static final Color TEXT_HEADER = new Color(241, 245, 249);
    public static final Color TEXT_MUTED = new Color(148, 163, 184);
    public static final Color TEXT_ACCENT = new Color(56, 189, 248);
    public static final Color ACCENT_BLUE = new Color(37, 137, 218);
    public static final Color ACCENT_TEAL = new Color(20, 158, 136);
    public static final Color ACCENT_GREEN = new Color(39, 174, 96);
    public static final Color ACCENT_AMBER = new Color(217, 119, 36);
    public static final Color ACCENT_RED = new Color(214, 69, 65);

    // --- Typography Scale ---
    public static final Font FONT_TITLE = new Font("SansSerif", Font.BOLD, 16);
    public static final Font FONT_SECTION = new Font("SansSerif", Font.BOLD, 13);
    public static final Font FONT_METRIC = new Font("SansSerif", Font.BOLD, 19);
    public static final Font FONT_LABEL = new Font("SansSerif", Font.BOLD, 12);
    public static final Font FONT_VALUE = new Font("SansSerif", Font.PLAIN, 12);
    public static final Font FONT_SMALL = new Font("SansSerif", Font.PLAIN, 11);
    public static final Font FONT_TINY = new Font("SansSerif", Font.BOLD, 9);
}
