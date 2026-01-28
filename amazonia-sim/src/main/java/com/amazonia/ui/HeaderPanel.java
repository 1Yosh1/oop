package com.amazonia.ui;

import javax.swing.*;
import java.awt.*;

public class HeaderPanel extends JPanel {
    private JLabel activeRobotsVal;
    private JLabel throughputVal;
    private JLabel efficiencyVal;
    
    // Control Buttons
    private JButton pauseButton;
    private JButton regenerateButton;

    public HeaderPanel() {
        setLayout(new BorderLayout());
        setBackground(new Color(30, 30, 30));
        setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));

        // 1. LEFT: Title
        JLabel title = new JLabel("WAREHOUSE OS");
        title.setForeground(Color.WHITE);
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        
        JLabel status = new JLabel("• SYSTEM ONLINE");
        status.setForeground(new Color(46, 204, 113));
        status.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        
        JPanel leftPanel = new JPanel(new GridLayout(2, 1));
        leftPanel.setOpaque(false);
        leftPanel.add(title);
        leftPanel.add(status);

        // 2. CENTER: Metrics
        JPanel metricsPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 40, 0));
        metricsPanel.setOpaque(false);
        
        activeRobotsVal = createMetric(metricsPanel, "ACTIVE ROBOTS", "0/0");
        throughputVal = createMetric(metricsPanel, "THROUGHPUT", "0 items");
        efficiencyVal = createMetric(metricsPanel, "PENDING", "0");

        // 3. RIGHT: Controls
        JPanel controlPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        controlPanel.setOpaque(false);

        // Pause Button
        pauseButton = new JButton("PAUSE");
        styleButton(pauseButton, new Color(52, 152, 219));
        
        // Regenerate Button (The missing piece!)
        regenerateButton = new JButton("↻ REGENERATE");
        styleButton(regenerateButton, new Color(149, 165, 166));

        controlPanel.add(pauseButton);
        controlPanel.add(regenerateButton);

        // Assemble Header
        add(leftPanel, BorderLayout.WEST);
        add(metricsPanel, BorderLayout.CENTER);
        add(controlPanel, BorderLayout.EAST);
    }

    private JLabel createMetric(JPanel parent, String label, String initialValue) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        
        JLabel lbl = new JLabel(label);
        lbl.setForeground(Color.GRAY);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 9));
        lbl.setHorizontalAlignment(SwingConstants.CENTER);
        
        JLabel val = new JLabel(initialValue);
        val.setForeground(Color.WHITE);
        val.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        val.setHorizontalAlignment(SwingConstants.CENTER);
        
        p.add(lbl, BorderLayout.NORTH);
        p.add(val, BorderLayout.CENTER);
        parent.add(p);
        
        return val;
    }
    
    private void styleButton(JButton btn, Color bg) {
        btn.setBackground(bg);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 11));
        btn.setBorder(BorderFactory.createEmptyBorder(5, 15, 5, 15));
        btn.setOpaque(true);
        // Mac UI Fix
        btn.setBorderPainted(false); 
    }

    // --- API for MainWindow ---
    
    public void updateMetrics(int active, int total, int completed, int pending) {
        activeRobotsVal.setText(active + "/" + total);
        throughputVal.setText(completed + " done");
        
        // Make pending red if backlog is huge
        efficiencyVal.setText(pending + " pending");
        if (pending > 100) efficiencyVal.setForeground(new Color(52, 152, 219)); // Blue
        else efficiencyVal.setForeground(Color.WHITE);
    }

    public JButton getPauseButton() { return pauseButton; }
    
    // THIS IS THE METHOD THAT WAS MISSING
    public JButton getRegenerateButton() { return regenerateButton; }
}