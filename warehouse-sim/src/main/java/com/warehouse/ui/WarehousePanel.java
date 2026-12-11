package com.warehouse.ui;

import com.warehouse.model.FastRobot;
import com.warehouse.model.Grid;
import com.warehouse.model.HeavyCarrierRobot;
import com.warehouse.model.Robot;
import com.warehouse.model.RobotState;
import com.warehouse.model.TileType;
import com.warehouse.simulation.WarehouseController;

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
 * Double-buffered 2D Warehouse floor visualization with interactive live floor brush editing,
 * polymorphic robot specialization indicators, and heatmap traffic density overlay.
 */
public class WarehousePanel extends JPanel {
    public static final int TILE_SIZE = 16;
    private int tileSize = 16;

    public enum EditTool {
        INSPECT("Inspect Robot"),
        DRAW_SHELF("Brush: Shelf"),
        ERASE_FLOOR("Brush: Empty Floor"),
        PLACE_CHARGER("Brush: Charger ⚡"),
        PLACE_INBOUND("Brush: Inbound Dock"),
        PLACE_OUTBOUND("Brush: Outbound Dock"),
        SPAWN_STANDARD("Spawn: StandardRobot"),
        SPAWN_FAST("Spawn: FastRobot"),
        SPAWN_HEAVY("Spawn: HeavyCarrier");

        private final String label;
        EditTool(String label) { this.label = label; }
        @Override public String toString() { return label; }
    }

    private WarehouseController controller;
    private Robot selectedRobot;
    private Consumer<Robot> selectionListener;
    private Runnable floorModifiedListener;
    private EditTool activeTool = EditTool.INSPECT;

    // Heatmap Traffic Density State
    private boolean heatmapEnabled = false;
    private int[][] visitCounts;
    private int maxVisits = 1;

    // Cached Static Highway & Corridor Detection
    private boolean[] isAisleColumn;
    private final Set<Integer> dockCorridorRows = new HashSet<>();
    private BufferedImage gridCache;

    public WarehousePanel(WarehouseController controller) {
        this.controller = controller;
        setDoubleBuffered(true);
        setBackground(DarkTheme.FLOOR_EMPTY);
        updateDimensions();

        MouseAdapter adapter = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                handleMouseInteraction(e, false);
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                handleMouseInteraction(e, true);
            }
        };
        addMouseListener(adapter);
        addMouseMotionListener(adapter);
    }

    private void handleMouseInteraction(MouseEvent e, boolean isDrag) {
        if (controller == null || controller.getGrid() == null) return;
        int tx = e.getX() / tileSize;
        int ty = e.getY() / tileSize;
        if (!controller.getGrid().isValid(tx, ty)) return;

        if (activeTool == EditTool.INSPECT) {
            if (isDrag) return;
            Robot clicked = controller.getRobotAt(tx, ty);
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
            return;
        }

        boolean changed = false;
        switch (activeTool) {
            case DRAW_SHELF -> changed = controller.editTileLive(tx, ty, TileType.SHELF);
            case ERASE_FLOOR -> changed = controller.editTileLive(tx, ty, TileType.EMPTY);
            case PLACE_CHARGER -> changed = controller.editTileLive(tx, ty, TileType.CHARGING_STATION);
            case PLACE_INBOUND -> changed = controller.editTileLive(tx, ty, TileType.INBOUND_DOCK);
            case PLACE_OUTBOUND -> changed = controller.editTileLive(tx, ty, TileType.OUTBOUND_DOCK);
            case SPAWN_STANDARD -> {
                if (!isDrag) changed = (controller.spawnSingleRobot("STANDARD", tx, ty) != null);
            }
            case SPAWN_FAST -> {
                if (!isDrag) changed = (controller.spawnSingleRobot("FAST", tx, ty) != null);
            }
            case SPAWN_HEAVY -> {
                if (!isDrag) changed = (controller.spawnSingleRobot("HEAVY", tx, ty) != null);
            }
            default -> {}
        }

        if (changed) {
            invalidateGridCache();
            if (floorModifiedListener != null) {
                floorModifiedListener.run();
            }
            repaint();
        }
    }

    public void setActiveTool(EditTool tool) {
        this.activeTool = tool != null ? tool : EditTool.INSPECT;
        setCursor(this.activeTool == EditTool.INSPECT
                ? Cursor.getDefaultCursor()
                : Cursor.getPredefinedCursor(Cursor.CROSSHAIR_CURSOR));
    }

    public EditTool getActiveTool() {
        return activeTool;
    }

    public void setFloorModifiedListener(Runnable listener) {
        this.floorModifiedListener = listener;
    }

    public void invalidateGridCache() {
        if (controller != null && controller.getGrid() != null) {
            analyzeHighways(controller.getGrid());
        }
        gridCache = null;
    }

    public void setController(WarehouseController controller) {
        this.controller = controller;
        updateDimensions();
        clearHeatmap();
        repaint();
    }

    public void setTileSize(int newSize) {
        int clamped = Math.max(8, Math.min(36, newSize));
        if (clamped != this.tileSize) {
            this.tileSize = clamped;
            updateDimensions();
            repaint();
        }
    }

    public int getTileSize() {
        return tileSize;
    }

    public void zoomToFit(Dimension viewportSize) {
        if (controller == null || controller.getGrid() == null || viewportSize == null) return;
        int gw = Math.max(1, controller.getGrid().getWidth());
        int gh = Math.max(1, controller.getGrid().getHeight());
        int fitW = Math.max(8, (viewportSize.width - 12) / gw);
        int fitH = Math.max(8, (viewportSize.height - 12) / gh);
        setTileSize(Math.min(fitW, fitH));
    }

    public void refreshLayout() {
        updateDimensions();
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
            setPreferredSize(new Dimension(w * tileSize, h * tileSize));
            analyzeHighways(grid);
            gridCache = null;
            if (visitCounts == null || visitCounts.length != w || visitCounts[0].length != h) {
                clearHeatmap();
            }
            revalidate();
        }
    }

    private void analyzeHighways(Grid grid) {
        int width = grid.getWidth();
        int height = grid.getHeight();

        boolean[] isStorageColumn = new boolean[width];
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                if (grid.getTile(x, y) == TileType.SHELF) {
                    isStorageColumn[x] = true;
                    break;
                }
            }
        }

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
        int pixelWidth = grid.getWidth() * tileSize;
        int pixelHeight = grid.getHeight() * tileSize;

        if (gridCache == null || gridCache.getWidth() != pixelWidth || gridCache.getHeight() != pixelHeight) {
            updateDimensions();
            renderGridCache();
        }

        BufferedImage offscreen = new BufferedImage(pixelWidth, pixelHeight, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = offscreen.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        g2.drawImage(gridCache, 0, 0, null);
        drawShelfOccupancy(g2);

        if (heatmapEnabled) {
            drawHeatmapLayer(g2);
        }

        drawRobots(g2);
        drawActiveBrushBanner(g2);
        g2.dispose();
        g.drawImage(offscreen, 0, 0, null);
    }

    private void drawActiveBrushBanner(Graphics2D g2) {
        if (activeTool == EditTool.INSPECT) return;
        String msg = "Map Brush Active: " + activeTool + "  (Click or drag on floor • Switch to 'Inspect Robot' when done)";
        g2.setFont(DarkTheme.FONT_LABEL);
        FontMetrics fm = g2.getFontMetrics();
        int w = fm.stringWidth(msg) + 24;
        int h = 26;
        g2.setColor(new Color(20, 158, 136, 225));
        g2.fillRoundRect(12, 10, w, h, 10, 10);
        g2.setColor(Color.WHITE);
        g2.drawString(msg, 24, 10 + (h + fm.getAscent() - fm.getDescent()) / 2);
    }

    private void renderGridCache() {
        Grid grid = controller.getGrid();
        int width = grid.getWidth();
        int height = grid.getHeight();
        int pixelWidth = width * tileSize;
        int pixelHeight = height * tileSize;

        gridCache = new BufferedImage(pixelWidth, pixelHeight, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = gridCache.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        Stroke regularStroke = new BasicStroke(1.0f);
        Stroke dashedStroke = new BasicStroke(1.0f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10.0f, new float[]{3.0f, 3.0f}, 0.0f);

        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                TileType type = grid.getTile(x, y);
                int rx = x * tileSize;
                int ry = y * tileSize;

                boolean isHighway = isHighwayLane(x, y, type);

                switch (type) {
                    case SHELF -> {
                        g2.setColor(DarkTheme.SHELF_OBSTACLE);
                        g2.fillRect(rx, ry, tileSize, tileSize);
                        g2.setColor(new Color(50, 55, 65));
                        g2.drawRect(rx, ry, tileSize - 1, tileSize - 1);
                    }
                    case INBOUND_DOCK -> {
                        g2.setColor(DarkTheme.INBOUND_DOCK);
                        g2.fillRect(rx, ry, tileSize, tileSize);
                        g2.setColor(new Color(60, 70, 130));
                        g2.drawRect(rx, ry, tileSize - 1, tileSize - 1);
                        if (tileSize >= 13) {
                            g2.setColor(new Color(210, 220, 255));
                            g2.setFont(DarkTheme.FONT_TINY);
                            g2.drawString("IN", rx + 2, ry + tileSize - 3);
                        }
                    }
                    case OUTBOUND_DOCK -> {
                        g2.setColor(DarkTheme.OUTBOUND_DOCK);
                        g2.fillRect(rx, ry, tileSize, tileSize);
                        g2.setColor(new Color(140, 90, 40));
                        g2.drawRect(rx, ry, tileSize - 1, tileSize - 1);
                        if (tileSize >= 14) {
                            g2.setColor(new Color(255, 225, 170));
                            g2.setFont(DarkTheme.FONT_TINY);
                            g2.drawString("OUT", rx + 1, ry + tileSize - 3);
                        }
                    }
                    case CHARGING_STATION -> {
                        g2.setColor(new Color(30, 45, 35));
                        g2.fillRect(rx, ry, tileSize, tileSize);
                        g2.setColor(DarkTheme.CHARGING_STATION);
                        g2.drawRect(rx, ry, tileSize - 1, tileSize - 1);
                        drawLightningBolt(g2, rx + tileSize / 2, ry + tileSize / 2);
                    }
                    default -> {
                        if (isHighway) {
                            g2.setColor(DarkTheme.HIGHWAY_LANE);
                            g2.fillRect(rx, ry, tileSize, tileSize);
                            g2.setColor(new Color(48, 52, 62));
                            g2.drawRect(rx, ry, tileSize - 1, tileSize - 1);

                            g2.setStroke(dashedStroke);
                            g2.setColor(new Color(62, 68, 80));
                            if (isAisleColumn != null && x < isAisleColumn.length && isAisleColumn[x]) {
                                g2.drawLine(rx + tileSize / 2, ry, rx + tileSize / 2, ry + tileSize);
                            } else {
                                g2.drawLine(rx, ry + tileSize / 2, rx + tileSize, ry + tileSize / 2);
                            }
                            g2.setStroke(regularStroke);
                        } else {
                            g2.setColor(DarkTheme.FLOOR_EMPTY);
                            g2.fillRect(rx, ry, tileSize, tileSize);
                            g2.setColor(new Color(34, 38, 46));
                            g2.drawRect(rx, ry, tileSize - 1, tileSize - 1);
                        }
                    }
                }
            }
        }
        g2.dispose();
    }

    private void drawLightningBolt(Graphics2D g2, int cx, int cy) {
        g2.setColor(DarkTheme.CHARGING_STATION);
        int[] xs = {cx - 1, cx + 2, cx, cx + 3, cx - 2, cx - 1};
        int[] ys = {cy - 5, cy - 5, cy - 1, cy + 5, cy, cy};
        g2.fillPolygon(xs, ys, 6);
    }

    private void drawShelfOccupancy(Graphics2D g2) {
        Grid grid = controller.getGrid();
        int pad = Math.max(2, tileSize / 5);
        for (int x = 0; x < grid.getWidth(); x++) {
            for (int y = 0; y < grid.getHeight(); y++) {
                if (grid.getTile(x, y) == TileType.SHELF && controller.isShelfOccupied(x, y)) {
                    int rx = x * tileSize;
                    int ry = y * tileSize;
                    g2.setColor(new Color(243, 156, 18));
                    g2.fillRoundRect(rx + pad, ry + pad, tileSize - pad * 2, tileSize - pad * 2, 2, 2);
                    g2.setColor(new Color(180, 100, 10));
                    g2.drawRoundRect(rx + pad, ry + pad, tileSize - pad * 2, tileSize - pad * 2, 2, 2);
                }
            }
        }
    }

    private void drawHeatmapLayer(Graphics2D g2) {
        if (visitCounts == null) return;
        Grid grid = controller.getGrid();
        int width = Math.min(visitCounts.length, grid.getWidth());
        int height = width > 0 ? Math.min(visitCounts[0].length, grid.getHeight()) : 0;

        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                int visits = visitCounts[x][y];
                if (visits > 0) {
                    double ratio = Math.min(1.0, (double) visits / Math.max(1, maxVisits));
                    int r = 255;
                    int gr = (int) (255 * (1.0 - ratio));
                    int b = (int) (255 * (1.0 - ratio));
                    int alpha = (int) (70 + 160 * ratio);
                    g2.setColor(new Color(r, gr, b, alpha));
                    g2.fillRect(x * tileSize, y * tileSize, tileSize, tileSize);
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
            int rx = r.getX() * tileSize;
            int ry = r.getY() * tileSize;

            if (r == selectedRobot && !r.getPath().isEmpty()) {
                g2.setColor(new Color(56, 189, 248, 190));
                g2.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                Point prev = new Point(r.getX(), r.getY());
                for (Point p : r.getPath()) {
                    int x1 = prev.x * tileSize + tileSize / 2;
                    int y1 = prev.y * tileSize + tileSize / 2;
                    int x2 = p.x * tileSize + tileSize / 2;
                    int y2 = p.y * tileSize + tileSize / 2;
                    g2.drawLine(x1, y1, x2, y2);
                    g2.fillOval(x2 - 2, y2 - 2, 4, 4);
                    prev = p;
                }
                g2.setStroke(new BasicStroke(1.0f));
            }

            if (r == selectedRobot) {
                g2.setColor(Color.WHITE);
                g2.setStroke(new BasicStroke(2.0f));
                g2.drawRoundRect(rx, ry, tileSize, tileSize, 6, 6);
                g2.setColor(new Color(56, 189, 248, 95));
                g2.fillRoundRect(rx - 1, ry - 1, tileSize + 2, tileSize + 2, 8, 8);
                g2.setStroke(new BasicStroke(1.0f));
            }

            Color robotColor = switch (r.getState()) {
                case CARRYING, STOWING, SHIPPING -> DarkTheme.ROBOT_CARRY;
                case CHARGING -> DarkTheme.ROBOT_CHARGING;
                case STUCK -> DarkTheme.ROBOT_STUCK;
                case CRASHED -> new Color(192, 57, 43);
                case RECEIVING, PICKING -> DarkTheme.ROBOT_EN_ROUTE;
                default -> DarkTheme.ROBOT_IDLE;
            };

            int agentSize = Math.max(6, tileSize - 2);
            int agentX = rx + 1;
            int agentY = ry + 1;

            g2.setColor(robotColor);
            g2.fillRoundRect(agentX, agentY, agentSize, agentSize, 5, 5);

            if (r instanceof FastRobot) {
                g2.setColor(new Color(0, 255, 210, 215));
                g2.drawRoundRect(agentX, agentY, agentSize, agentSize, 5, 5);
            } else if (r instanceof HeavyCarrierRobot) {
                g2.setColor(new Color(255, 195, 0, 225));
                g2.drawRoundRect(agentX, agentY, agentSize, agentSize, 5, 5);
            } else {
                g2.setColor(new Color(0, 0, 0, 70));
                g2.drawRoundRect(agentX, agentY, agentSize, agentSize, 5, 5);
            }

            if (r.hasLoad()) {
                g2.setColor(Color.WHITE);
                g2.fillRect(agentX + agentSize / 2 - 2, agentY + agentSize / 2 - 2, 4, 4);
            }

            String idStr = r.getId();
            if (idStr != null && tileSize >= 13) {
                FontMetrics fm = g2.getFontMetrics(fontId);
                int strW = fm.stringWidth(idStr);
                int textX = rx + (tileSize - strW) / 2;
                int textY = ry + tileSize / 2 + fm.getAscent() / 2 - 1;
                g2.setColor(new Color(0, 0, 0, 160));
                g2.drawString(idStr, textX + 1, textY + 1);
                g2.setColor(Color.WHITE);
                g2.drawString(idStr, textX, textY);
            }

            int barW = Math.max(4, tileSize - 2);
            int barH = 2;
            int barX = rx + 1;
            int barY = Math.max(0, ry - 2);

            g2.setColor(new Color(30, 30, 30, 200));
            g2.fillRect(barX, barY, barW, barH);

            double batt = Math.max(0.0, Math.min(100.0, r.getBatteryLevel()));
            int fillW = (int) Math.round((batt / 100.0) * barW);
            g2.setColor(batt > 20.0 ? DarkTheme.ACCENT_GREEN : DarkTheme.ACCENT_RED);
            g2.fillRect(barX, barY, fillW, barH);
        }
    }
}
