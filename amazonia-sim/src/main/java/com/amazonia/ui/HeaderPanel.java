package com.amazonia.ui;

import javax.swing.*;
import java.awt.*;

public class HeaderPanel extends JPanel {
    private JLabel activeRobotsVal;
    private JLabel throughputVal;
    private JLabel ordersSecVal;
    private JLabel efficiencyVal;

    public HeaderPanel() {
        setLayout(new BorderLayout());
        setBackground(DarkTheme.BG_PANEL);
        setBorder(BorderFactory.createEmptyBorder(10, 15, 10, 15));

        // 1. LEFT: System Title & Status
        JLabel title = new JLabel("AMAZONIA SIMULATION");
        title.setForeground(DarkTheme.TEXT_HEADER);
        title.setFont(DarkTheme.FONT_TITLE);

        JLabel status = new JLabel("• SYSTEM OPERATIONAL");
        status.setForeground(DarkTheme.ACCENT_GREEN);
        status.setFont(DarkTheme.FONT_SMALL);

        JPanel leftPanel = new JPanel();
        leftPanel.setLayout(new BoxLayout(leftPanel, BoxLayout.Y_AXIS));
        leftPanel.setOpaque(false);
        leftPanel.add(title);
        leftPanel.add(Box.createRigidArea(new Dimension(0, 3)));
        leftPanel.add(status);

        // 2. CENTER/RIGHT: Key Metric Cards
        JPanel metricsPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 25, 0));
        metricsPanel.setOpaque(false);

        activeRobotsVal = createMetric(metricsPanel, "ACTIVE FLEET", "0/0");
        throughputVal = createMetric(metricsPanel, "THROUGHPUT", "0 items");
        ordersSecVal = createMetric(metricsPanel, "RATE", "0.00 /s");
        efficiencyVal = createMetric(metricsPanel, "PENDING", "0");

        add(leftPanel, BorderLayout.WEST);
        add(metricsPanel, BorderLayout.EAST);
    }

    private JLabel createMetric(JPanel parent, String label, String initialValue) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);

        JLabel lbl = new JLabel(label);
        lbl.setForeground(DarkTheme.TEXT_MUTED);
        lbl.setFont(DarkTheme.FONT_LABEL);
        lbl.setHorizontalAlignment(SwingConstants.CENTER);

        JLabel val = new JLabel(initialValue);
        val.setForeground(DarkTheme.TEXT_HEADER);
        val.setFont(DarkTheme.FONT_TITLE);
        val.setHorizontalAlignment(SwingConstants.CENTER);

        p.add(lbl, BorderLayout.NORTH);
        p.add(val, BorderLayout.CENTER);
        parent.add(p);
        return val;
    }

    public void updateMetrics(int active, int total, int completed, int pending) {
        activeRobotsVal.setText(active + "/" + total);
        throughputVal.setText(completed + " items");
        efficiencyVal.setText(pending + " pending");
        if (pending > 100) {
            efficiencyVal.setForeground(DarkTheme.ACCENT_RED);
        } else {
            efficiencyVal.setForeground(DarkTheme.TEXT_HEADER);
        }
    }

    public void updateRate(double ordersPerSec) {
        ordersSecVal.setText(String.format("%.2f /s", ordersPerSec));
    }
}
