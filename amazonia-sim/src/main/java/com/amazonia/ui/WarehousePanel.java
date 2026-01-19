package com.amazonia.ui;

import com.amazonia.model.*;
import com.amazonia.model.Robot;
import com.amazonia.simulation.WarehouseController;
import javax.swing.JPanel;
import java.awt.*;

public class WarehousePanel extends JPanel {
    private final WarehouseController controller;
    private final int TILE_SIZE = 20; // Pixels per grid cell

    public WarehousePanel(WarehouseController controller) {
        this.controller = controller;
        this.setDoubleBuffered(true); // Active Rendering [cite: 17]
        this.setBackground(Color.WHITE);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        
        // 1. Debug Print (Check your VS Code Terminal when this runs)
        // System.out.println("Painting Frame..."); 

        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // 2. TEMPORARY: Set Background to Black to see contrast
        this.setBackground(Color.BLACK);

        drawGrid(g2);
        drawRobots(g2);
    }

    private void drawGrid(Graphics2D g2) {
        Grid grid = controller.getGrid();
        for (int x = 0; x < grid.getWidth(); x++) {
            for (int y = 0; y < grid.getHeight(); y++) {
                TileType type = grid.getTile(x, y);
                
                // Color Logic [cite: 18-24]
                switch (type) {
                    case SHELF: g2.setColor(new Color(85, 85, 85)); break; // Dark Gray
                    case INBOUND_DOCK: g2.setColor(new Color(204, 204, 255)); break; // Blue Zone
                    case OUTBOUND_DOCK: g2.setColor(new Color(255, 204, 153)); break; // Orange Zone
                    default: g2.setColor(new Color(238, 238, 238)); // Light Gray
                }
                
                g2.fillRect(x * TILE_SIZE, y * TILE_SIZE, TILE_SIZE, TILE_SIZE);
                g2.setColor(Color.WHITE); // Grid lines
                g2.drawRect(x * TILE_SIZE, y * TILE_SIZE, TILE_SIZE, TILE_SIZE);
            }
        }
    }

    private void drawRobots(Graphics2D g2) {
        for (Robot r : controller.getRobots()) {
            // Color Coding based on State [cite: 29-32]
            switch (r.getState()) {
                case CARRYING: g2.setColor(Color.RED); break;
                case CHARGING: g2.setColor(Color.GREEN); break;
                case CRASHED: g2.setColor(Color.YELLOW); break;
                default: g2.setColor(Color.BLUE); // Idle
            }

            int rx = r.getX() * TILE_SIZE;
            int ry = r.getY() * TILE_SIZE;
            g2.fillOval(rx + 2, ry + 2, TILE_SIZE - 4, TILE_SIZE - 4);
            
            // Draw Robot ID Overlay [cite: 34]
            g2.setColor(Color.BLACK);
            g2.setFont(new Font("Arial", Font.PLAIN, 10));
            g2.drawString(r.getId(), rx, ry - 2);
        }
    }
    
    // Helper for MainWindow to size the window correctly
    @Override
    public Dimension getPreferredSize() {
        return new Dimension(controller.getGrid().getWidth() * TILE_SIZE, 
                             controller.getGrid().getHeight() * TILE_SIZE);
    }
}