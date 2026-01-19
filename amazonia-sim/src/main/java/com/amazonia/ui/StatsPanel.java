package com.amazonia.ui;

import javax.swing.*;
import java.awt.*;

public class StatsPanel extends JPanel {
    private JLabel tickLabel;
    private JLabel activeRobotsLabel;

    public StatsPanel() {
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        setPreferredSize(new Dimension(200, 0));

        add(new JLabel("== TELEMETRY =="));
        add(Box.createRigidArea(new Dimension(0, 10)));
        
        tickLabel = new JLabel("Ticks: 0");
        add(tickLabel);
        
        activeRobotsLabel = new JLabel("Active Robots: 0");
        add(activeRobotsLabel);
    }

    public void updateStats(long ticks, int robotCount) {
        tickLabel.setText("Ticks: " + ticks);
        activeRobotsLabel.setText("Active Robots: " + robotCount);
    }
}