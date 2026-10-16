package com.amazonia.ui;

import com.amazonia.model.Grid;
import com.amazonia.model.Robot;
import com.amazonia.model.RobotState;
import com.amazonia.model.TileType;
import com.amazonia.simulation.WarehouseController;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Double-buffered 2D Warehouse floor visualization.
 * Implements floor tile styles, robot agent state overlays, and heatmap traffic density.
 */
public class WarehousePanel extends JPanel {
    public static final int TILE_SIZE = 16;

    private WarehouseController controller;
    private Robot selectedRobot;
    private Consumer<Robot> selectionListener;

    // Heatmap Traffic Density State
    private boolean heatmapEnabled = false;
    private int[][] visitCounts;
    private int maxVisits = 1;

    // Cached Static Highway & Corridor Detection
    private boolean[] isAisleColumn;
    private Set<Integer> dockCorridorRows = new HashSet<>();
    private BufferedImage gridCache;

    public WarehousePanel(WarehouseController controller) {
        this.controller = controller;
        setDoubleBuffered(true);
        setBackground(DarkTheme.FLOOR_EMPTY);
        updateDimensions();

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (controller == null) return;
                int tx = e.getX() / TILE_SIZE;
                int ty = e.getY() / TILE_SIZE;

                // 1. Direct hit check
                Robot clicked = controller.getRobotAt(tx, ty);

                // 2. Tolerance check in adjacent 1-tile neighborhood
                if (clicked == null) {
                    for (int dx = -1; dx <= 1 && clicked == null; dx++) {
                        for (int dy = -1; dy <= 1 && clicked == null; dy++) {
                            clicked = controller.getRobotAt(tx + dx, ty + dy);
                        }
                    }
                }

                setSelectedRobot(clicked);
                if (selectionListener != null) {
                    selectionListener.accept(clicked);
                }
            }
        });
    }

    public void setController(WarehouseController controller) {
        this.controller = controller;
        updateDimensions();
        clearHeatmap();
        repaint();
    }

    public void setSelectionListener(Consumer<Robot> listener) {
        this.selectionListener = listener;
    }

    public void setSelectedRobot(Robot r) {
        this.selectedRobot = r;
        repaint();
    }

    public Robot getSelectedRobot() {
        return selectedRobot;
    }

    public void setHeatmapEnabled(boolean enabled) {
        this.heatmapEnabled = enabled;
        repaint();
    }

    public boolean isHeatmapEnabled() {
        return heatmapEnabled;
    }

    public void clearHeatmap() {
        if (controller != null && controller.getGrid() != null) {
            int w = controller.getGrid().getWidth();
            int h = controller.getGrid().getHeight();
            visitCounts = new int[w][h];
            maxVisits = 1;
        }
    }

    public void recordVisits(List<Robot> robots) {
        if (robots == null || controller == null || controller.getGrid() == null) return;
        Grid grid = controller.getGrid();
        if (visitCounts == null || visitCounts.length != grid.getWidth() || visitCounts[0].length != grid.getHeight()) {
            visitCounts = new int[grid.getWidth()][grid.getHeight()];
            maxVisits = 1;
        }

        for (Robot r : robots) {
            int x = r.getX();
            int y = r.getY();
            if (grid.isValid(x, y)) {
                visitCounts[x][y]++;
                if (visitCounts[x][y] > maxVisits) {
                    maxVisits = visitCounts[x][y];
                }
            }
        }
    }

    private void updateDimensions() {
        if (controller != null && controller.getGrid() != null) {
            Grid grid = controller.getGrid();
            int w = grid.getWidth();
            int h = grid.getHeight();
            setPreferredSize(new Dimension(w * TILE_SIZE, h * TILE_SIZE));
            analyzeHighways(grid);
            gridCache = null;
            clearHeatmap();
            revalidate();
        }
    }

    private void analyzeHighways(Grid grid) {
        int width = grid.getWidth();
        int height = grid.getHeight();

        // 1. Detect storage columns (containing shelves)
        boolean[] isStorageColumn = new boolean[width];
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                if (grid.getTile(x, y) == TileType.SHELF) {
                    isStorageColumn[x] = true;
                    break;
                }
            }
        }

        // 2. Identify aisle columns (empty columns flanked by storage columns)
        isAisleColumn = new boolean[width];
        for (int x = 0; x < width; x++) {
            if (!isStorageColumn[x]) {
                boolean leftStorage = (x > 0 && isStorageColumn[x - 1]);
                boolean rightStorage = (x < width - 1 && isStorageColumn[x + 1]);
                if (leftStorage || rightStorage) {
                    isAisleColumn[x] = true;
                }
            }
        }

        // 3. Identify dock access corridor rows
        dockCorridorRows.clear();
        for (int y = 0; y < height; y++) {
            if (grid.getTile(0, y) == TileType.INBOUND_DOCK ||
                grid.getTile(width - 1, y) == TileType.OUTBOUND_DOCK) {
                dockCorridorRows.add(y);
            }
        }
    }

    private boolean isHighwayLane(int x, int y, TileType type) {
        if (type != TileType.EMPTY) return false;
        if (isAisleColumn != null && x < isAisleColumn.length && isAisleColumn[x]) return true;
        return dockCorridorRows.contains(y);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (controller == null || controller.getGrid() == null) return;

        Grid grid = controller.getGrid();
        int pixelWidth = grid.getWidth() * TILE_SIZE;
        int pixelHeight = grid.getHeight() * TILE_SIZE;

        // Active rendering double buffer offscreen
        BufferedImage offscreen = new BufferedImage(pixelWidth, pixelHeight, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = offscreen.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        // 1. Draw static grid cache
        if (gridCache == null) {
            renderGridCache();
        }
        g2.drawImage(gridCache, 0, 0, null);

        // 2. Draw shelf packages
        drawShelfOccupancy(g2);

        // 3. Draw heatmap layer if enabled
        if (heatmapEnabled) {
            drawHeatmapLayer(g2);
        }

        // 4. Draw robots and overlays
        drawRobots(g2);

        g2.dispose();

        // Blit backbuffer to screen
        g.drawImage(offscreen, 0, 0, null);
    }

    private void renderGridCache() {
        Grid grid = controller.getGrid();
        int width = grid.getWidth();
        int height = grid.getHeight();
        int pixelWidth = width * TILE_SIZE;
        int pixelHeight = height * TILE_SIZE;

        gridCache = new BufferedImage(pixelWidth, pixelHeight, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = gridCache.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        Stroke regularStroke = new BasicStroke(1.0f);
        Stroke dashedStroke = new BasicStroke(1.0f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10.0f, new float[]{3.0f, 3.0f}, 0.0f);

        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                TileType type = grid.getTile(x, y);
                int rx = x * TILE_SIZE;
                int ry = y * TILE_SIZE;

                boolean isHighway = isHighwayLane(x, y, type);

                switch (type) {
                    case SHELF:
                        // Shelf Obstacle: #555555 Dark Gray
                        g2.setColor(DarkTheme.SHELF_OBSTACLE);
                        g2.fillRect(rx, ry, TILE_SIZE, TILE_SIZE);
                        g2.setColor(new Color(50, 55, 65));
                        g2.drawRect(rx, ry, TILE_SIZE - 1, TILE_SIZE - 1);
                        break;

                    case INBOUND_DOCK:
                        // Inbound Dock: #CCCCFF Blue Zone
                        g2.setColor(DarkTheme.INBOUND_DOCK);
                        g2.fillRect(rx, ry, TILE_SIZE, TILE_SIZE);
                        g2.setColor(new Color(60, 70, 130));
                        g2.drawRect(rx, ry, TILE_SIZE - 1, TILE_SIZE - 1);
                        g2.setColor(new Color(140, 150, 220));
                        g2.setFont(DarkTheme.FONT_TINY);
                        g2.drawString("IN", rx + 2, ry + TILE_SIZE - 4);
                        break;

                    case OUTBOUND_DOCK:
                        // Outbound Dock: #FFCC99 Orange Zone
                        g2.setColor(DarkTheme.OUTBOUND_DOCK);
                        g2.fillRect(rx, ry, TILE_SIZE, TILE_SIZE);
                        g2.setColor(new Color(140, 90, 40));
                        g2.drawRect(rx, ry, TILE_SIZE - 1, TILE_SIZE - 1);
                        g2.setColor(new Color(220, 160, 80));
                        g2.setFont(DarkTheme.FONT_TINY);
                        g2.drawString("OUT", rx + 1, ry + TILE_SIZE - 4);
                        break;

                    case CHARGING_STATION:
                        // Charging Station: Light Floor + Green ⚡ Icon
                        g2.setColor(new Color(30, 45, 35));
                        g2.fillRect(rx, ry, TILE_SIZE, TILE_SIZE);
                        g2.setColor(DarkTheme.CHARGING_STATION);
                        g2.drawRect(rx, ry, TILE_SIZE - 1, TILE_SIZE - 1);
                        drawLightningBolt(g2, rx + TILE_SIZE / 2, ry + TILE_SIZE / 2);
                        break;

                    default: // TileType.EMPTY
                        if (isHighway) {
                            // Highway Lane: #FFFFFF White with dashed markers
                            g2.setColor(DarkTheme.HIGHWAY_LANE);
                            g2.fillRect(rx, ry, TILE_SIZE, TILE_SIZE);
                            g2.setColor(new Color(50, 53, 60));
                            g2.drawRect(rx, ry, TILE_SIZE - 1, TILE_SIZE - 1);

                            // Dashed center marker
                            g2.setStroke(dashedStroke);
                            g2.setColor(new Color(60, 65, 75));
                            if (isAisleColumn != null && isAisleColumn[x]) {
                                // Vertical Aisle dashed line
                                g2.drawLine(rx + TILE_SIZE / 2, ry, rx + TILE_SIZE / 2, ry + TILE_SIZE);
                            } else {
                                // Horizontal Corridor dashed line
                                g2.drawLine(rx, ry + TILE_SIZE / 2, rx + TILE_SIZE, ry + TILE_SIZE / 2);
                            }
                            g2.setStroke(regularStroke);
                        } else {
                            // Empty floor: #EEEEEE Light Gray
                            g2.setColor(DarkTheme.FLOOR_EMPTY);
                            g2.fillRect(rx, ry, TILE_SIZE, TILE_SIZE);
                            g2.setColor(new Color(38, 40, 46));
                            g2.drawRect(rx, ry, TILE_SIZE - 1, TILE_SIZE - 1);
                        }
                        break;
                }
            }
        }
        g2.dispose();
    }

    private void drawLightningBolt(Graphics2D g2, int cx, int cy) {
        g2.setColor(DarkTheme.CHARGING_STATION);
        // Polygon lightning bolt ⚡
        int[] xs = {cx - 1, cx + 2, cx, cx + 3, cx - 2, cx - 1};
        int[] ys = {cy - 5, cy - 5, cy - 1, cy + 5, cy, cy};
        g2.fillPolygon(xs, ys, 6);
    }

    private void drawShelfOccupancy(Graphics2D g2) {
        Grid grid = controller.getGrid();
        for (int x = 0; x < grid.getWidth(); x++) {
            for (int y = 0; y < grid.getHeight(); y++) {
                if (grid.getTile(x, y) == TileType.SHELF && controller.isShelfOccupied(x, y)) {
                    int rx = x * TILE_SIZE;
                    int ry = y * TILE_SIZE;
                    // Draw package box on occupied shelf
                    g2.setColor(new Color(243, 156, 18)); // Package amber
                    g2.fillRoundRect(rx + 3, ry + 3, TILE_SIZE - 6, TILE_SIZE - 6, 2, 2);
                    g2.setColor(new Color(180, 100, 10));
                    g2.drawRoundRect(rx + 3, ry + 3, TILE_SIZE - 6, TILE_SIZE - 6, 2, 2);
                }
            }
        }
    }

    private void drawHeatmapLayer(Graphics2D g2) {
        if (visitCounts == null) return;
        Grid grid = controller.getGrid();
        int width = grid.getWidth();
        int height = grid.getHeight();

        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                int visits = visitCounts[x][y];
                if (visits > 0) {
                    double ratio = Math.min(1.0, (double) visits / Math.max(1, maxVisits));

                    // Gradient: White (Low Traffic) -> Red (High Traffic)
                    // High traffic = pure red (230, 20, 20)
                    // Low traffic = white (255, 255, 255)
                    int r = 255;
                    int g = (int) (255 * (1.0 - ratio));
                    int b = (int) (255 * (1.0 - ratio));
                    int alpha = (int) (70 + 160 * ratio); // 70..230 alpha
                    Color heat = new Color(r, g, b, alpha);

                    int rx = x * TILE_SIZE;
                    int ry = y * TILE_SIZE;
                    g2.setColor(heat);
                    g2.fillRect(rx, ry, TILE_SIZE, TILE_SIZE);
                }
            }
        }
    }

    private void drawRobots(Graphics2D g2) {
        List<Robot> robots = controller.getRobots();
        if (robots == null) return;

        Font fontId = DarkTheme.FONT_TINY;
        g2.setFont(fontId);

        for (Robot r : robots) {
            int rx = r.getX() * TILE_SIZE;
            int ry = r.getY() * TILE_SIZE;

            // 1. Draw planned path if selected
            if (r == selectedRobot && !r.getPath().isEmpty()) {
                g2.setColor(new Color(52, 152, 219, 180));
                g2.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                Point prev = new Point(r.getX(), r.getY());
                for (Point p : r.getPath()) {
                    int x1 = prev.x * TILE_SIZE + TILE_SIZE / 2;
                    int y1 = prev.y * TILE_SIZE + TILE_SIZE / 2;
                    int x2 = p.x * TILE_SIZE + TILE_SIZE / 2;
                    int y2 = p.y * TILE_SIZE + TILE_SIZE / 2;
                    g2.drawLine(x1, y1, x2, y2);
                    // Waypoint marker
                    g2.fillOval(x2 - 2, y2 - 2, 4, 4);
                    prev = p;
                }
                g2.setStroke(new BasicStroke(1.0f));
            }

            // 2. Selection Ring
            if (r == selectedRobot) {
                g2.setColor(Color.WHITE);
                g2.setStroke(new BasicStroke(2.0f));
                g2.drawRoundRect(rx, ry, TILE_SIZE, TILE_SIZE, 6, 6);
                g2.setColor(new Color(52, 152, 219, 100));
                g2.fillRoundRect(rx - 1, ry - 1, TILE_SIZE + 2, TILE_SIZE + 2, 8, 8);
                g2.setStroke(new BasicStroke(1.0f));
            }

            // 3. Robot Agent Shape: Rounded Square with State Color Coding
            // - Blue: Idle / moving empty
            // - Red: Carrying package (weighted)
            // - Green: Charging
            // - Yellow: Stuck / evading
            Color robotColor;
            switch (r.getState()) {
                case CARRYING:
                case STOWING:
                case SHIPPING:
                    robotColor = DarkTheme.ROBOT_CARRY;
                    break;
                case CHARGING:
                    robotColor = DarkTheme.ROBOT_CHARGING;
                    break;
                case STUCK:
                    robotColor = DarkTheme.ROBOT_STUCK;
                    break;
                case CRASHED:
                    robotColor = new Color(192, 57, 43); // Dark Crimson
                    break;
                case RECEIVING:
                case PICKING:
                case IDLE:
                default:
                    robotColor = DarkTheme.ROBOT_IDLE;
                    break;
            }

            int agentSize = TILE_SIZE - 2;
            int agentX = rx + 1;
            int agentY = ry + 1;

            g2.setColor(robotColor);
            g2.fillRoundRect(agentX, agentY, agentSize, agentSize, 5, 5);

            // Dark inner border for contrast
            g2.setColor(new Color(0, 0, 0, 70));
            g2.drawRoundRect(agentX, agentY, agentSize, agentSize, 5, 5);

            // If Carrying package: draw center payload indicator
            if (r.getState() == RobotState.CARRYING) {
                g2.setColor(Color.WHITE);
                g2.fillRect(agentX + agentSize / 2 - 2, agentY + agentSize / 2 - 2, 4, 4);
            }

            // 4. Overlays: Robot ID Label
            String idStr = r.getId();
            if (idStr != null) {
                g2.setColor(Color.WHITE);
                FontMetrics fm = g2.getFontMetrics(fontId);
                int strW = fm.stringWidth(idStr);
                int textX = rx + (TILE_SIZE - strW) / 2;
                int textY = ry + TILE_SIZE / 2 + fm.getAscent() / 2 - 1;
                // Shadow for legibility
                g2.setColor(new Color(0, 0, 0, 160));
                g2.drawString(idStr, textX + 1, textY + 1);
                g2.setColor(Color.WHITE);
                g2.drawString(idStr, textX, textY);
            }

            // 5. Overlays: Battery Percentage Bar
            int barW = TILE_SIZE - 2;
            int barH = 2;
            int barX = rx + 1;
            int barY = ry - 2;

            if (barY < 0) barY = ry;

            // Background bar
            g2.setColor(new Color(30, 30, 30, 200));
            g2.fillRect(barX, barY, barW, barH);

            // Battery level fill
            double batt = Math.max(0.0, Math.min(100.0, r.getBatteryLevel()));
            int fillW = (int) Math.round((batt / 100.0) * barW);
            Color battColor = (batt > 20.0) ? DarkTheme.ACCENT_GREEN : DarkTheme.ACCENT_RED;
            g2.setColor(battColor);
            g2.fillRect(barX, barY, fillW, barH);
        }
    }
}