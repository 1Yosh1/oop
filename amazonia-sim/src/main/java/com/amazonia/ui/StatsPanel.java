package com.amazonia.ui;

import javax.swing.*;
import java.awt.*;

/**
 * Telemetry Dashboard panel displaying key operational metrics:
 * Orders/sec, Active Robots, Battery Average, and System Throughput.
 */
public class StatsPanel extends JPanel {
    private JLabel ticksValue;
    private JLabel ordersPerSecValue;
    private JLabel activeRobotsValue;
    private JLabel batteryAvgValue;
    private JLabel throughputValue;

    public StatsPanel() {
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBackground(DarkTheme.BG_PANEL);
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        setPreferredSize(new Dimension(220, 0));

        // Header Title
        JLabel title = new JLabel("SYSTEM TELEMETRY");
        title.setFont(DarkTheme.FONT_TITLE);
        title.setForeground(DarkTheme.TEXT_HEADER);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        add(title);

        add(Box.createRigidArea(new Dimension(0, 15)));

        // Telemetry Cards
        ordersPerSecValue = addMetricCard("ORDERS / SEC", "0.00 /s", DarkTheme.TEXT_ACCENT);
        activeRobotsValue = addMetricCard("ACTIVE ROBOTS", "0 / 0", DarkTheme.ACCENT_GREEN);
        batteryAvgValue = addMetricCard("BATTERY AVERAGE", "100.0%", DarkTheme.TEXT_HEADER);
        throughputValue = addMetricCard("SYSTEM THROUGHPUT", "0 items", DarkTheme.TEXT_HEADER);
        ticksValue = addMetricCard("SIMULATION TICKS", "0", DarkTheme.TEXT_MUTED);

        add(Box.createVerticalGlue());
    }

    private JLabel addMetricCard(String label, String initialValue, Color accentColor) {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(DarkTheme.BG_CARD);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(DarkTheme.GRID_LINE, 1),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)
        ));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 58));

        JLabel titleLabel = new JLabel(label);
        titleLabel.setFont(DarkTheme.FONT_LABEL);
        titleLabel.setForeground(DarkTheme.TEXT_MUTED);

        JLabel valLabel = new JLabel(initialValue);
        valLabel.setFont(DarkTheme.FONT_METRIC);
        valLabel.setForeground(accentColor);

        card.add(titleLabel);
        card.add(Box.createRigidArea(new Dimension(0, 3)));
        card.add(valLabel);

        add(card);
        add(Box.createRigidArea(new Dimension(0, 10)));
        return valLabel;
    }

    public void updateTelemetry(long ticks, int activeRobots, int totalRobots, double avgBattery, double ordersPerSec, int throughput) {
        ticksValue.setText(String.format("%,d", ticks));
        ordersPerSecValue.setText(String.format("%.2f /s", ordersPerSec));
        activeRobotsValue.setText(activeRobots + " / " + totalRobots);
        batteryAvgValue.setText(String.format("%.1f%%", avgBattery));
        throughputValue.setText(String.format("%,d items", throughput));

        // Color coding for battery average
        if (avgBattery < 30.0) {
            batteryAvgValue.setForeground(DarkTheme.ACCENT_RED);
        } else if (avgBattery < 60.0) {
            batteryAvgValue.setForeground(DarkTheme.ROBOT_STUCK);
        } else {
            batteryAvgValue.setForeground(DarkTheme.ACCENT_GREEN);
        }
    }

    public void updateStats(long ticks, int robotCount) {
        ticksValue.setText(String.format("%,d", ticks));
        activeRobotsValue.setText(robotCount + " robots");
    }
}