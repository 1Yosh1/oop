package com.warehouse.ui;

import javax.swing.*;
import java.awt.*;

/**
 * Live DES & Warehouse Telemetry Dashboard displaying throughput, fleet utilization,
 * DES events processed, average task completion latency, shelf fill ratio, and dock load.
 */
public class StatsPanel extends JPanel {
    private final JLabel ticksValue;
    private final JLabel desEventsValue;
    private final JLabel ordersPerSecValue;
    private final JLabel avgCompletionValue;
    private final JLabel activeRobotsValue;
    private final JLabel batteryAvgValue;
    private final JLabel shelfFillValue;
    private final JLabel dockLoadValue;
    private final JLabel throughputValue;

    public StatsPanel() {
        setLayout(new BorderLayout(12, 12));
        setBackground(DarkTheme.BG_PANEL);
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        JLabel title = new JLabel("DISCRETE EVENT SIMULATION (DES) & WAREHOUSE TELEMETRY");
        title.setFont(DarkTheme.FONT_TITLE);
        title.setForeground(DarkTheme.TEXT_HEADER);
        add(title, BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridLayout(3, 3, 12, 12));
        grid.setOpaque(false);

        desEventsValue = addMetricCard(grid, "DES EVENTS EXECUTED", "0", DarkTheme.TEXT_ACCENT);
        ticksValue = addMetricCard(grid, "SIMULATED TIME (t)", "0.0", DarkTheme.TEXT_HEADER);
        throughputValue = addMetricCard(grid, "COMPLETED ORDERS", "0 items", DarkTheme.ACCENT_GREEN);

        ordersPerSecValue = addMetricCard(grid, "THROUGHPUT RATE", "0.00 /s", DarkTheme.TEXT_ACCENT);
        avgCompletionValue = addMetricCard(grid, "AVG TASK COMPLETION TIME", "0.0 sim-t", DarkTheme.TEXT_HEADER);
        shelfFillValue = addMetricCard(grid, "SHELF INVENTORY FILL", "0.0%", new Color(243, 156, 18));

        activeRobotsValue = addMetricCard(grid, "ACTIVE / TOTAL FLEET", "0 / 0", DarkTheme.ACCENT_GREEN);
        batteryAvgValue = addMetricCard(grid, "FLEET BATTERY AVG", "100.0%", DarkTheme.ACCENT_GREEN);
        dockLoadValue = addMetricCard(grid, "ACTIVE DOCK RESERVATIONS", "0 docks", DarkTheme.TEXT_HEADER);

        add(grid, BorderLayout.CENTER);
    }

    private JLabel addMetricCard(JPanel parent, String label, String initialValue, Color accentColor) {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(DarkTheme.BG_CARD);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(DarkTheme.GRID_LINE, 1),
                BorderFactory.createEmptyBorder(12, 14, 12, 14)
        ));

        JLabel titleLabel = new JLabel(label);
        titleLabel.setFont(DarkTheme.FONT_LABEL);
        titleLabel.setForeground(DarkTheme.TEXT_MUTED);

        JLabel valLabel = new JLabel(initialValue);
        valLabel.setFont(DarkTheme.FONT_METRIC);
        valLabel.setForeground(accentColor);

        card.add(titleLabel);
        card.add(Box.createRigidArea(new Dimension(0, 6)));
        card.add(valLabel);
        parent.add(card);
        return valLabel;
    }

    public void updateTelemetry(long ticks, int activeRobots, int totalRobots, double avgBattery, double ordersPerSec, int throughput) {
        updateExtendedTelemetry(ticks, 0L, activeRobots, totalRobots, avgBattery, ordersPerSec, throughput, 0.0, 0.0, 0);
    }

    public void updateExtendedTelemetry(long ticks, long desEvents, int activeRobots, int totalRobots,
                                        double avgBattery, double ordersPerSec, int throughput,
                                        double avgTaskSimTime, double shelfFillPct, int activeDockLoad) {
        ticksValue.setText(String.format("%,d.0", ticks));
        desEventsValue.setText(String.format("%,d", desEvents));
        ordersPerSecValue.setText(String.format("%.2f /s", ordersPerSec));
        avgCompletionValue.setText(String.format("%.1f sim-t", avgTaskSimTime));
        activeRobotsValue.setText(activeRobots + " / " + totalRobots);
        batteryAvgValue.setText(String.format("%.1f%%", avgBattery));
        throughputValue.setText(String.format("%,d items", throughput));
        shelfFillValue.setText(String.format("%.1f%%", shelfFillPct));
        dockLoadValue.setText(activeDockLoad + " in-flight");

        if (avgBattery < 30.0) {
            batteryAvgValue.setForeground(DarkTheme.ACCENT_RED);
        } else if (avgBattery < 60.0) {
            batteryAvgValue.setForeground(DarkTheme.ROBOT_STUCK);
        } else {
            batteryAvgValue.setForeground(DarkTheme.ACCENT_GREEN);
        }
    }

    public void updateStats(long ticks, int robotCount) {
        ticksValue.setText(String.format("%,d.0", ticks));
        activeRobotsValue.setText(robotCount + " robots");
    }
}
