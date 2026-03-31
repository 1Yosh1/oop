package com.amazonia.ui;

import javax.swing.*;
import java.awt.*;
import com.amazonia.model.Robot;
import com.amazonia.model.Order;

public class SidebarPanel extends JPanel {
    private JSlider speedSlider;
    private JLabel selId, selState, selBattery, selTask, selDest;
    private JPanel selectionPanel;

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

        // --- 3. Selection Details ---
        selectionPanel = new JPanel();
        selectionPanel.setLayout(new BoxLayout(selectionPanel, BoxLayout.Y_AXIS));
        selectionPanel.setOpaque(false);
        selectionPanel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(DarkTheme.TEXT_MUTED), "SELECTION", 
                javax.swing.border.TitledBorder.LEFT, javax.swing.border.TitledBorder.TOP, 
                DarkTheme.FONT_LABEL, DarkTheme.TEXT_MUTED));
        
        selId = addDetail(selectionPanel, "ID:", "-");
        selState = addDetail(selectionPanel, "State:", "-");
        selBattery = addDetail(selectionPanel, "Battery:", "-");
        selTask = addDetail(selectionPanel, "Task:", "-");
        selDest = addDetail(selectionPanel, "Dest:", "-");
        add(selectionPanel);
        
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

    private JLabel addDetail(JPanel p, String label, String val) {
        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        row.setMaximumSize(new Dimension(200, 20));
        
        JLabel l = new JLabel(label);
        l.setForeground(DarkTheme.TEXT_MUTED);
        l.setFont(DarkTheme.FONT_LABEL);
        
        JLabel v = new JLabel(val);
        v.setForeground(DarkTheme.TEXT_HEADER);
        v.setFont(new Font("SansSerif", Font.PLAIN, 11));
        
        row.add(l, BorderLayout.WEST);
        row.add(v, BorderLayout.EAST);
        p.add(row);
        return v;
    }

    public void updateSelection(Robot r, Order o) {
        if (r == null) {
            selId.setText("-");
            selState.setText("-");
            selBattery.setText("-");
            selTask.setText("-");
            selDest.setText("-");
            return;
        }
        selId.setText(r.getId());
        selState.setText(r.getState().name());
        selBattery.setText(String.format("%.1f%%", r.getBatteryLevel()));
        selTask.setText(o != null ? (o.getType() == Order.Type.INBOUND ? "Inbound" : "Outbound") : "Idle");
        selDest.setText(o != null ? o.getLocation().x + "," + o.getLocation().y : "-");
    }

    public JSlider getSpeedSlider() { return speedSlider; }
}