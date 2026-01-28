package com.amazonia.ui;

import javax.swing.*;
import java.awt.*;

public class SidebarPanel extends JPanel {
    private JSlider speedSlider;

    public SidebarPanel() {
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBackground(DarkTheme.BG_PANEL);
        setPreferredSize(new Dimension(240, 0));
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        // --- 1. Legend ---
        addLabel("LEGEND");
        add(Box.createRigidArea(new Dimension(0, 10)));
        
        addLegendItem(DarkTheme.ROBOT_IDLE, "Robot (Idle)");
        addLegendItem(DarkTheme.ROBOT_CARRY, "Robot (Carrying)");
        addLegendItem(DarkTheme.SHELF_COLOR, "Shelf (Storage)");
        addLegendItem(DarkTheme.CHARGER_COLOR, "Charging Station");
        addLegendItem(DarkTheme.INBOUND_COLOR, "Inbound Dock");

        // --- 2. Spacer ---
        add(Box.createVerticalGlue());

        // --- 3. Selection Details (Placeholder) ---
        JPanel placeholder = new JPanel();
        placeholder.setOpaque(false);
        placeholder.setBorder(BorderFactory.createDashedBorder(DarkTheme.TEXT_MUTED, 1, 5, 5, true));
        placeholder.setMaximumSize(new Dimension(200, 100));
        
        JLabel icon = new JLabel("<html><center>Select an entity<br>for telemetry</center></html>");
        icon.setForeground(DarkTheme.TEXT_MUTED);
        placeholder.add(icon);
        add(placeholder);
        
        add(Box.createVerticalGlue());

        // --- 4. Speed Control ---
        addLabel("SIMULATION SPEED");
        add(Box.createRigidArea(new Dimension(0, 5)));
        
        speedSlider = new JSlider(1, 20, 10);
        speedSlider.setBackground(DarkTheme.BG_PANEL);
        speedSlider.setForeground(DarkTheme.TEXT_MUTED);
        add(speedSlider);
    }

    private void addLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("SansSerif", Font.BOLD, 11));
        l.setForeground(DarkTheme.TEXT_MUTED);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        add(l);
    }

    private void addLegendItem(Color c, String text) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        p.setOpaque(false);
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.setMaximumSize(new Dimension(200, 30));

        JPanel colorBox = new JPanel();
        colorBox.setPreferredSize(new Dimension(12, 12));
        colorBox.setBackground(c);
        // If color is transparent (like docks), make it opaque for legend
        if (c.getAlpha() < 255) colorBox.setBackground(new Color(c.getRed(), c.getGreen(), c.getBlue()));
        
        JLabel l = new JLabel(text);
        l.setForeground(DarkTheme.TEXT_HEADER);
        l.setFont(DarkTheme.FONT_LABEL);

        p.add(colorBox);
        p.add(l);
        add(p);
    }

    public JSlider getSpeedSlider() { return speedSlider; }
}