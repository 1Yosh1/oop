package com.warehouse.ui;

import javax.swing.*;
import java.awt.*;

/**
 * Top Mission Control bar showing clear simulation state and separated Queued vs In-Flight order counts
 * alongside interactive playback & zoom controls.
 */
public class HeaderPanel extends JPanel {
    private final JLabel statusBadge;
    private final JLabel activeRobotsVal;
    private final JLabel completedVal;
    private final JLabel queuedVal;
    private final JLabel inFlightVal;
    private final JLabel ordersSecVal;

    // Quick top-bar playback & view controls
    private final JButton playPauseBtn;
    private final JButton stepBtn;
    private final JButton resetBtn;
    private final JButton zoomOutBtn;
    private final JButton zoomFitBtn;
    private final JButton zoomInBtn;

    public HeaderPanel() {
        setLayout(new BorderLayout(16, 0));
        setBackground(DarkTheme.BG_PANEL);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, DarkTheme.GRID_LINE),
                BorderFactory.createEmptyBorder(8, 16, 8, 16)
        ));

        // 1. Left: Brand & Live Playback Controls
        JPanel leftGroup = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        leftGroup.setOpaque(false);

        JPanel titleBox = new JPanel();
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));
        titleBox.setOpaque(false);

        JLabel title = new JLabel("Autonomous Warehouse DES");
        title.setForeground(DarkTheme.TEXT_HEADER);
        title.setFont(DarkTheme.FONT_TITLE);

        statusBadge = new JLabel("Running • Batch drains to 0");
        statusBadge.setForeground(DarkTheme.ACCENT_GREEN);
        statusBadge.setFont(DarkTheme.FONT_SMALL);

        titleBox.add(title);
        titleBox.add(statusBadge);
        leftGroup.add(titleBox);
        leftGroup.add(Box.createHorizontalStrut(8));

        playPauseBtn = createToolbarButton("Pause", DarkTheme.ACCENT_AMBER);
        stepBtn = createToolbarButton("Step +1", DarkTheme.BG_BUTTON);
        stepBtn.setToolTipText("Advance simulation by 1 discrete time unit (pauses auto-run)");
        resetBtn = createToolbarButton("Reset", DarkTheme.BG_BUTTON);
        resetBtn.setToolTipText("Restart current warehouse scenario from tick 0");

        zoomOutBtn = createToolbarButton("−", DarkTheme.BG_BUTTON);
        zoomOutBtn.setToolTipText("Zoom out floor map");
        zoomFitBtn = createToolbarButton("Fit", DarkTheme.BG_BUTTON);
        zoomFitBtn.setToolTipText("Fit warehouse map to window");
        zoomInBtn = createToolbarButton("+", DarkTheme.BG_BUTTON);
        zoomInBtn.setToolTipText("Zoom in floor map");

        leftGroup.add(playPauseBtn);
        leftGroup.add(stepBtn);
        leftGroup.add(resetBtn);
        leftGroup.add(Box.createHorizontalStrut(4));
        leftGroup.add(zoomOutBtn);
        leftGroup.add(zoomFitBtn);
        leftGroup.add(zoomInBtn);

        // 2. Right: Crystal-clear KPI strip (separates Queued vs In-Flight so 0 backlog is unmistakable!)
        JPanel metricsPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 20, 0));
        metricsPanel.setOpaque(false);

        activeRobotsVal = createMetric(metricsPanel, "Active Fleet", "0 / 0");
        queuedVal = createMetric(metricsPanel, "Queued", "0");
        inFlightVal = createMetric(metricsPanel, "In-Flight", "0");
        completedVal = createMetric(metricsPanel, "Completed", "0");
        ordersSecVal = createMetric(metricsPanel, "Throughput", "0.00 /s");

        add(leftGroup, BorderLayout.WEST);
        add(metricsPanel, BorderLayout.EAST);
    }

    private JButton createToolbarButton(String text, Color bg) {
        JButton btn = new JButton(text);
        btn.setBackground(bg);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setFont(DarkTheme.FONT_LABEL);
        btn.setBorder(BorderFactory.createEmptyBorder(6, 11, 6, 11));
        btn.setOpaque(true);
        btn.setBorderPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }

    private JLabel createMetric(JPanel parent, String label, String initialValue) {
        JPanel p = new JPanel(new BorderLayout(0, 2));
        p.setOpaque(false);

        JLabel lbl = new JLabel(label);
        lbl.setForeground(DarkTheme.TEXT_MUTED);
        lbl.setFont(DarkTheme.FONT_SMALL);
        lbl.setHorizontalAlignment(SwingConstants.RIGHT);

        JLabel val = new JLabel(initialValue);
        val.setForeground(DarkTheme.TEXT_HEADER);
        val.setFont(DarkTheme.FONT_TITLE);
        val.setHorizontalAlignment(SwingConstants.RIGHT);

        p.add(lbl, BorderLayout.NORTH);
        p.add(val, BorderLayout.CENTER);
        parent.add(p);
        return val;
    }

    public void updateMetrics(int active, int total, int completed, int pending) {
        updateDetailedMetrics(active, total, completed, pending, 0);
    }

    public void updateDetailedMetrics(int active, int total, int completed, int queued, int inFlight) {
        activeRobotsVal.setText(active + " / " + total);
        completedVal.setText(String.valueOf(completed));
        queuedVal.setText(String.valueOf(queued));
        inFlightVal.setText(String.valueOf(inFlight));

        if (queued == 0 && inFlight == 0 && completed > 0) {
            queuedVal.setForeground(DarkTheme.ACCENT_GREEN);
            inFlightVal.setForeground(DarkTheme.ACCENT_GREEN);
        } else if (queued > 150) {
            queuedVal.setForeground(DarkTheme.ACCENT_RED);
            inFlightVal.setForeground(DarkTheme.TEXT_ACCENT);
        } else {
            queuedVal.setForeground(DarkTheme.TEXT_HEADER);
            inFlightVal.setForeground(DarkTheme.TEXT_ACCENT);
        }
    }

    public void updateStatusState(boolean paused, boolean continuousStream, int completed, int remaining) {
        if (paused) {
            statusBadge.setText("Paused • Click Run or Step +1");
            statusBadge.setForeground(DarkTheme.ROBOT_STUCK);
            playPauseBtn.setText("Run ▶");
            playPauseBtn.setBackground(DarkTheme.ACCENT_GREEN);
        } else {
            playPauseBtn.setText("Pause ❚❚");
            playPauseBtn.setBackground(DarkTheme.ACCENT_AMBER);
            if (!continuousStream && remaining == 0 && completed > 0) {
                statusBadge.setText("All " + completed + " orders completed! (+Add orders or enable Live Stream)");
                statusBadge.setForeground(DarkTheme.ACCENT_GREEN);
            } else if (continuousStream) {
                statusBadge.setText("Running • Continuous Order Stream ON");
                statusBadge.setForeground(DarkTheme.TEXT_ACCENT);
            } else {
                statusBadge.setText("Running • Batch Mode (" + remaining + " left)");
                statusBadge.setForeground(DarkTheme.ACCENT_GREEN);
            }
        }
    }

    public void updateRate(double ordersPerSec) {
        ordersSecVal.setText(String.format("%.2f /s", ordersPerSec));
    }

    public JButton getPlayPauseBtn() { return playPauseBtn; }
    public JButton getStepBtn() { return stepBtn; }
    public JButton getResetBtn() { return resetBtn; }
    public JButton getZoomOutBtn() { return zoomOutBtn; }
    public JButton getZoomFitBtn() { return zoomFitBtn; }
    public JButton getZoomInBtn() { return zoomInBtn; }
}
