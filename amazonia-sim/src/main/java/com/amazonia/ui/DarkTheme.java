package com.amazonia.ui;

import java.awt.Color;
import java.awt.Font;

public class DarkTheme {
    // --- Window & Panel Backgrounds ---
    public static final Color BG_DARK = new Color(25, 25, 35);       // Deep Blue-Black (Main Window)
    public static final Color BG_PANEL = new Color(35, 35, 45);      // Lighter Black (Sidebar/Header)
    public static final Color BG_CARD = new Color(45, 45, 58);       // Card/Inspector Container
    public static final Color GRID_LINE = new Color(50, 50, 60);     // Subtle Grid Lines

    // --- Floor Visual Language (Design Document & Frontend Guidelines) ---
    public static final Color FLOOR_EMPTY = new Color(30, 32, 38);        // Dark charcoal
    public static final Color SHELF_OBSTACLE = new Color(70, 75, 85);     // Medium gray
    public static final Color HIGHWAY_LANE = new Color(42, 45, 52);       // Slightly lighter dark
    public static final Color CHARGING_STATION = new Color(46, 204, 113); // Keep green
    public static final Color INBOUND_DOCK = new Color(80, 90, 160);      // Muted blue
    public static final Color OUTBOUND_DOCK = new Color(180, 120, 60);    // Muted amber

    // --- Robot State Color Coding (Design Document & Frontend Guidelines) ---
    public static final Color ROBOT_IDLE = new Color(52, 152, 219);      // Blue: Idle / Moving Empty
    public static final Color ROBOT_CARRY = new Color(231, 76, 60);      // Red: Carrying Package (Weighted)
    public static final Color ROBOT_CHARGING = new Color(46, 204, 113);  // Green: Charging
    public static final Color ROBOT_STUCK = new Color(241, 196, 15);     // Yellow: Stuck / Evading

    // --- Aliases for Backward Compatibility ---
    public static final Color SHELF_COLOR = SHELF_OBSTACLE;
    public static final Color CHARGER_COLOR = CHARGING_STATION;
    public static final Color INBOUND_COLOR = INBOUND_DOCK;
    public static final Color OUTBOUND_COLOR = OUTBOUND_DOCK;

    // --- Text & Accents ---
    public static final Color TEXT_HEADER = new Color(240, 240, 240); // Almost White
    public static final Color TEXT_MUTED = new Color(140, 140, 150);  // Gray
    public static final Color TEXT_ACCENT = new Color(52, 152, 219);  // Accent Blue
    public static final Color ACCENT_BLUE = new Color(52, 152, 219);  // Accent Blue
    public static final Color ACCENT_GREEN = new Color(46, 204, 113); // Accent Green
    public static final Color ACCENT_RED = new Color(231, 76, 60);    // Accent Red

    // --- Fonts ---
    public static final Font FONT_TITLE = new Font("SansSerif", Font.BOLD, 18);
    public static final Font FONT_METRIC = new Font("SansSerif", Font.BOLD, 20);
    public static final Font FONT_LABEL = new Font("SansSerif", Font.BOLD, 11);
    public static final Font FONT_VALUE = new Font("SansSerif", Font.PLAIN, 12);
    public static final Font FONT_SMALL = new Font("SansSerif", Font.PLAIN, 10);
    public static final Font FONT_TINY = new Font("SansSerif", Font.BOLD, 8);
}