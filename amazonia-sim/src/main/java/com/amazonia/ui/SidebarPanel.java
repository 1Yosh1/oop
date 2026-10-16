package com.amazonia.ui;

import com.amazonia.model.Order;
import com.amazonia.model.Robot;
import com.amazonia.model.RobotState;

import javax.swing.*;
import java.awt.*;

public class SidebarPanel extends JPanel {
    private JLabel ordersSecVal;
    private JLabel activeRobotsVal;
    private JLabel battAvgVal;
    private JLabel throughputVal;

    private JLabel selIdVal;
    private JLabel selStateVal;
    private JLabel selOrderVal;
    private JLabel selDestVal;
    private JLabel selBatteryVal;
    private JLabel selDrainVal;
    private JProgressBar selBatteryBar;

    // Controls
    private JButton startButton;
    private JButton pauseButton;
    private JButton resumeButton;
    private JSlider speedSlider;
    private JLabel speedLabel;
    private JToggleButton heatmapToggle;
    private JButton regenerateButton;
    private JSpinner robotSpinner;
    private JComboBox<String> orderPresetBox;

    public SidebarPanel() {
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBackground(DarkTheme.BG_PANEL);
        setPreferredSize(new Dimension(300, 0));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        // 1. Controls Section
        addSectionHeader("CONFIGURATION & CONTROLS");
        add(Box.createRigidArea(new Dimension(0, 6)));
        
        JPanel controlsCard = createCardPanel();
        
        // Configuration
        JPanel configPanel = new JPanel(new GridLayout(2, 2, 5, 5));
        configPanel.setOpaque(false);
        
        JLabel fleetLabel = new JLabel("FLEET:");
        fleetLabel.setFont(DarkTheme.FONT_LABEL);
        fleetLabel.setForeground(DarkTheme.TEXT_HEADER);
        robotSpinner = new JSpinner(new SpinnerNumberModel(20, 1, 100, 5));
        
        JLabel orderLabel = new JLabel("ORDERS:");
        orderLabel.setFont(DarkTheme.FONT_LABEL);
        orderLabel.setForeground(DarkTheme.TEXT_HEADER);
        orderPresetBox = new JComboBox<>(new String[]{"200 Mixed", "100 High-Priority", "150 Heavy", "500 Stress"});
        orderPresetBox.setFont(DarkTheme.FONT_LABEL);
        
        configPanel.add(fleetLabel);
        configPanel.add(robotSpinner);
        configPanel.add(orderLabel);
        configPanel.add(orderPresetBox);
        controlsCard.add(configPanel);
        controlsCard.add(Box.createRigidArea(new Dimension(0, 10)));
        
        // Speed
        JPanel speedPanel = new JPanel(new BorderLayout());
        speedPanel.setOpaque(false);
        speedLabel = new JLabel("SPEED: 10x");
        speedLabel.setFont(DarkTheme.FONT_LABEL);
        speedLabel.setForeground(DarkTheme.TEXT_HEADER);
        speedSlider = new JSlider(1, 50, 10);
        speedSlider.setOpaque(false);
        speedSlider.setForeground(DarkTheme.TEXT_MUTED);
        speedSlider.addChangeListener(e -> speedLabel.setText("SPEED: " + speedSlider.getValue() + "x"));
        speedPanel.add(speedLabel, BorderLayout.WEST);
        speedPanel.add(speedSlider, BorderLayout.CENTER);
        controlsCard.add(speedPanel);
        controlsCard.add(Box.createRigidArea(new Dimension(0, 10)));
        
        // Playback Buttons
        JPanel playbackPanel = new JPanel(new GridLayout(2, 2, 5, 5));
        playbackPanel.setOpaque(false);
        
        startButton = new JButton("START");
        styleButton(startButton, DarkTheme.ACCENT_GREEN);
        pauseButton = new JButton("PAUSE");
        styleButton(pauseButton, new Color(230, 126, 34));
        resumeButton = new JButton("RESUME");
        styleButton(resumeButton, DarkTheme.ACCENT_BLUE);
        regenerateButton = new JButton("REGENERATE");
        styleButton(regenerateButton, new Color(108, 122, 137));
        
        playbackPanel.add(startButton);
        playbackPanel.add(pauseButton);
        playbackPanel.add(resumeButton);
        playbackPanel.add(regenerateButton);
        controlsCard.add(playbackPanel);
        
        controlsCard.add(Box.createRigidArea(new Dimension(0, 5)));
        
        heatmapToggle = new JToggleButton("TOGGLE HEATMAP");
        heatmapToggle.setBackground(new Color(142, 68, 173));
        heatmapToggle.setForeground(Color.WHITE);
        heatmapToggle.setFocusPainted(false);
        heatmapToggle.setFont(DarkTheme.FONT_LABEL);
        heatmapToggle.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
        heatmapToggle.setOpaque(true);
        heatmapToggle.setBorderPainted(false);
        heatmapToggle.setAlignmentX(Component.CENTER_ALIGNMENT);
        heatmapToggle.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        controlsCard.add(heatmapToggle);
        
        add(controlsCard);
        add(Box.createRigidArea(new Dimension(0, 12)));

        // 2. Selected Robot Inspector
        addSectionHeader("ROBOT INSPECTOR");
        add(Box.createRigidArea(new Dimension(0, 6)));

        JPanel inspectorCard = createCardPanel();
        selIdVal = addRow(inspectorCard, "Robot ID:", "None", DarkTheme.TEXT_HEADER);
        selStateVal = addRow(inspectorCard, "State:", "-", DarkTheme.TEXT_HEADER);
        selOrderVal = addRow(inspectorCard, "Order:", "-", DarkTheme.TEXT_HEADER);
        selDestVal = addRow(inspectorCard, "Target (X,Y):", "-", DarkTheme.TEXT_HEADER);
        selBatteryVal = addRow(inspectorCard, "Battery %:", "-", DarkTheme.TEXT_HEADER);

        selBatteryBar = new JProgressBar(0, 100);
        selBatteryBar.setValue(100);
        selBatteryBar.setStringPainted(true);
        selBatteryBar.setFont(DarkTheme.FONT_TINY);
        selBatteryBar.setForeground(DarkTheme.ACCENT_GREEN);
        selBatteryBar.setBackground(new Color(30, 30, 35));
        selBatteryBar.setAlignmentX(Component.LEFT_ALIGNMENT);
        selBatteryBar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 14));
        inspectorCard.add(Box.createRigidArea(new Dimension(0, 4)));
        inspectorCard.add(selBatteryBar);
        inspectorCard.add(Box.createRigidArea(new Dimension(0, 4)));

        selDrainVal = addRow(inspectorCard, "Drain Rate:", "-", DarkTheme.TEXT_MUTED);
        add(inspectorCard);

        add(Box.createRigidArea(new Dimension(0, 12)));

        // 3. Legend Section
        addSectionHeader("LEGEND");
        add(Box.createRigidArea(new Dimension(0, 6)));

        JPanel legendCard = createCardPanel();
        addLegendItem(legendCard, DarkTheme.ROBOT_IDLE, "Robot (Idle / Moving)");
        addLegendItem(legendCard, DarkTheme.ROBOT_CARRY, "Robot (Carrying)");
        addLegendItem(legendCard, DarkTheme.ROBOT_CHARGING, "Robot (Charging)");
        addLegendItem(legendCard, DarkTheme.ROBOT_STUCK, "Robot (Stuck/Evading)");
        addLegendItem(legendCard, DarkTheme.SHELF_OBSTACLE, "Shelf Obstacle");
        addLegendItem(legendCard, DarkTheme.HIGHWAY_LANE, "Highway Lane");
        addLegendItem(legendCard, DarkTheme.CHARGING_STATION, "Charging Station (⚡)");
        addLegendItem(legendCard, DarkTheme.INBOUND_DOCK, "Inbound Dock");
        addLegendItem(legendCard, DarkTheme.OUTBOUND_DOCK, "Outbound Dock");
        add(legendCard);

        add(Box.createVerticalGlue());
    }

    private void styleButton(JButton btn, Color bg) {
        btn.setBackground(bg);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setFont(DarkTheme.FONT_LABEL);
        btn.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
        btn.setOpaque(true);
        btn.setBorderPainted(false);
    }

    private JPanel createCardPanel() {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(DarkTheme.BG_CARD);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(DarkTheme.GRID_LINE, 1),
                BorderFactory.createEmptyBorder(6, 8, 6, 8)
        ));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 300));
        return card;
    }

    private void addSectionHeader(String title) {
        JLabel l = new JLabel(title);
        l.setFont(DarkTheme.FONT_LABEL);
        l.setForeground(DarkTheme.TEXT_MUTED);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        add(l);
    }

    private JLabel addRow(JPanel parent, String label, String value, Color valColor) {
        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 18));

        JLabel l = new JLabel(label);
        l.setFont(DarkTheme.FONT_SMALL);
        l.setForeground(DarkTheme.TEXT_MUTED);

        JLabel v = new JLabel(value);
        v.setFont(DarkTheme.FONT_SMALL);
        v.setForeground(valColor);

        row.add(l, BorderLayout.WEST);
        row.add(v, BorderLayout.EAST);
        parent.add(row);
        parent.add(Box.createRigidArea(new Dimension(0, 2)));
        return v;
    }

    private void addLegendItem(JPanel parent, Color color, String text) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel swatch = new JPanel();
        swatch.setPreferredSize(new Dimension(10, 10));
        swatch.setBackground(color);
        swatch.setBorder(BorderFactory.createLineBorder(Color.DARK_GRAY, 1));

        JLabel label = new JLabel(text);
        label.setFont(DarkTheme.FONT_SMALL);
        label.setForeground(DarkTheme.TEXT_HEADER);

        row.add(swatch);
        row.add(label);
        parent.add(row);
    }

    public void updateTelemetry(long ticks, int activeRobots, int totalRobots, double avgBattery, double ordersPerSec, int throughput) {
        // Redundant metrics removed here as they are shown in StatsPanel/HeaderPanel
    }

    public void updateSelection(Robot r, Order o) {
        if (r == null) {
            selIdVal.setText("None selected");
            selStateVal.setText("-");
            selStateVal.setForeground(DarkTheme.TEXT_HEADER);
            selOrderVal.setText("-");
            selDestVal.setText("-");
            selBatteryVal.setText("-");
            selBatteryBar.setValue(0);
            selBatteryBar.setString("0%");
            selDrainVal.setText("-");
            return;
        }

        selIdVal.setText(r.getId());
        RobotState state = r.getState();
        selStateVal.setText(state.name());

        switch (state) {
            case CARRYING: selStateVal.setForeground(DarkTheme.ROBOT_CARRY); break;
            case CHARGING: selStateVal.setForeground(DarkTheme.ROBOT_CHARGING); break;
            case STUCK: selStateVal.setForeground(DarkTheme.ROBOT_STUCK); break;
            case IDLE:
            default: selStateVal.setForeground(DarkTheme.ROBOT_IDLE); break;
        }

        if (o != null) {
            String typeStr = (o.getType() == Order.Type.INBOUND) ? "INBOUND" : "OUTBOUND";
            selOrderVal.setText(o.getId() + " (" + typeStr + ")");
        } else {
            selOrderVal.setText("None");
        }

        if (r.getTarget() != null) {
            selDestVal.setText("(" + r.getTarget().x + ", " + r.getTarget().y + ")");
        } else if (!r.getPath().isEmpty()) {
            Point last = r.getPath().get(r.getPath().size() - 1);
            selDestVal.setText("(" + last.x + ", " + last.y + ")");
        } else {
            selDestVal.setText("None");
        }

        double batt = r.getBatteryLevel();
        selBatteryVal.setText(String.format("%.1f%%", batt));
        selBatteryBar.setValue((int) Math.round(batt));
        selBatteryBar.setString(String.format("%.1f%%", batt));
        if (batt > 20.0) {
            selBatteryBar.setForeground(DarkTheme.ACCENT_GREEN);
        } else {
            selBatteryBar.setForeground(DarkTheme.ACCENT_RED);
        }

        if (state == RobotState.CHARGING) {
            selDrainVal.setText("+2.50%/tick (Charging)");
            selDrainVal.setForeground(DarkTheme.ACCENT_GREEN);
        } else if (r.hasLoad()) {
            selDrainVal.setText("-0.05%/tick (Loaded)");
            selDrainVal.setForeground(DarkTheme.ACCENT_RED);
        } else {
            selDrainVal.setText("-0.02%/tick (Empty)");
            selDrainVal.setForeground(DarkTheme.TEXT_MUTED);
        }
    }

    public void setPlaybackState(boolean isRunning, boolean isPaused) {
        startButton.setEnabled(!isRunning || isPaused);
        pauseButton.setEnabled(isRunning && !isPaused);
        resumeButton.setEnabled(isRunning && isPaused);
    }

    public JButton getStartButton() { return startButton; }
    public JButton getPauseButton() { return pauseButton; }
    public JButton getResumeButton() { return resumeButton; }
    public JSlider getSpeedSlider() { return speedSlider; }
    public JToggleButton getHeatmapToggle() { return heatmapToggle; }
    public JButton getRegenerateButton() { return regenerateButton; }
    public JSpinner getRobotSpinner() { return robotSpinner; }
    public JComboBox<String> getOrderPresetBox() { return orderPresetBox; }
    public int getRobotCount() { return (Integer) robotSpinner.getValue(); }
    public String getOrderPreset() { return (String) orderPresetBox.getSelectedItem(); }
}
