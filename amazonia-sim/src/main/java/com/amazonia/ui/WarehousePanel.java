package com.amazonia.ui;

import com.amazonia.model.Grid;
import com.amazonia.model.Robot;
import com.amazonia.model.RobotState;
import com.amazonia.model.TileType;
import com.amazonia.simulation.WarehouseController;

import javax.swing.*;
import java.awt.*;

public class WarehousePanel extends JPanel {
    private WarehouseController controller;
    private static final int TILE_SIZE = 14; 

    public WarehousePanel(WarehouseController controller) {
        this.controller = controller;
        // Dark Background for the Panel
        setBackground(new Color(30, 30, 30));
        updateSize();
    }

    public void setController(WarehouseController controller) {
        this.controller = controller;
        updateSize(); 
        repaint();
    }

    private void updateSize() {
        if (controller != null) {
            Grid grid = controller.getGrid();
            setPreferredSize(new Dimension(grid.getWidth() * TILE_SIZE, grid.getHeight() * TILE_SIZE));
            revalidate();
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (controller == null) return;

        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        drawTiles(g2);
        drawRobots(g2);
    }

    private void drawTiles(Graphics2D g2) {
        Grid grid = controller.getGrid();
        for (int x = 0; x < grid.getWidth(); x++) {
            for (int y = 0; y < grid.getHeight(); y++) {
                TileType type = grid.getTile(x, y);
                int rx = x * TILE_SIZE;
                int ry = y * TILE_SIZE;

                switch (type) {
                    case INBOUND_DOCK:
                        g2.setColor(new Color(60, 60, 200)); // Dark Blue Dock
                        g2.fillRect(rx, ry, TILE_SIZE, TILE_SIZE);
                        // Neon outline
                        g2.setColor(new Color(100, 100, 255));
                        g2.drawRect(rx, ry, TILE_SIZE, TILE_SIZE);
                        break;

                    case OUTBOUND_DOCK:
                        g2.setColor(new Color(200, 100, 0)); // Dark Orange Dock
                        g2.fillRect(rx, ry, TILE_SIZE, TILE_SIZE);
                        break;

                    case CHARGING_STATION:
                        // Green Outline, Dark Floor
                        g2.setColor(new Color(40, 40, 40)); 
                        g2.fillRect(rx, ry, TILE_SIZE, TILE_SIZE);
                        g2.setColor(new Color(46, 204, 113)); // Matrix Green
                        g2.drawRect(rx + 2, ry + 2, TILE_SIZE - 5, TILE_SIZE - 5);
                        break;

                    case SHELF:
                        // The Classic Orange Look
                        g2.setColor(new Color(211, 84, 0)); // Pumpkin Orange
                        g2.fillRect(rx + 1, ry + 1, TILE_SIZE - 2, TILE_SIZE - 2);
                        
                        // White Box if occupied
                        if (controller.isShelfOccupied(x, y)) {
                            g2.setColor(Color.WHITE);
                            g2.fillRect(rx + 4, ry + 4, TILE_SIZE - 8, TILE_SIZE - 8);
                        }
                        break;

                    default: // EMPTY FLOOR
                        // Faint grid lines
                        g2.setColor(new Color(45, 45, 45));
                        g2.drawRect(rx, ry, TILE_SIZE, TILE_SIZE);
                        break;
                }
            }
        }
    }

    private void drawRobots(Graphics2D g2) {
        for (Robot r : controller.getRobots()) {
            int rx = r.getX() * TILE_SIZE;
            int ry = r.getY() * TILE_SIZE;

            // Robot Colors (Bright Neon)
            if (r.getState() == RobotState.CARRYING) g2.setColor(new Color(231, 76, 60)); // Red
            else if (r.getState() == RobotState.STUCK) g2.setColor(Color.YELLOW); 
            else g2.setColor(new Color(52, 152, 219)); // Bright Blue

            g2.fillOval(rx + 2, ry + 2, TILE_SIZE - 4, TILE_SIZE - 4);
            
            // Battery Bar
            int barWidth = TILE_SIZE - 4;
            int health = (int)((r.getBatteryLevel() / 100.0) * barWidth);
            g2.setColor(Color.BLACK);
            g2.fillRect(rx + 2, ry - 3, barWidth, 2);
            g2.setColor(r.getBatteryLevel() > 30 ? new Color(46, 204, 113) : Color.RED);
            g2.fillRect(rx + 2, ry - 3, health, 2);
        }
    }
}