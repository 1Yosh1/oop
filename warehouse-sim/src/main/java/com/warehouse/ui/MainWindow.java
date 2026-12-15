package com.warehouse.ui;

import com.warehouse.model.Order;
import com.warehouse.model.Robot;
import com.warehouse.simulation.SimulationConfig;
import com.warehouse.simulation.WarehouseController;

import javax.swing.*;
import java.awt.*;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Main application window and Mission Control dashboard.
 * Keeps 1-click presets, live fleet scaling, hot-swappable algorithms, and floor painting
 * directly alongside the zoomable 2D Warehouse Floor.
 */
public class MainWindow extends JFrame implements PropertyChangeListener {
    private static final int SCENARIO_WIDTH = 70;
    private static final int SCENARIO_HEIGHT = 60;
    private static final int DEFAULT_ROBOT_COUNT = 25;

    private final WarehouseController controller;
    private final WarehousePanel gridView;
    private final JScrollPane floorScrollPane;
    private final HeaderPanel headerPanel;
    private final SidebarPanel sidebarPanel;
    private final StatsPanel statsPanel;
    private final MetricsPanel metricsPanel;
    private final FleetTablePanel fleetTablePanel;
    private final CustomizationPanel customizationPanel;
    private final JTabbedPane tabbedPane;

    private Thread simulationThread;
    private volatile boolean isRunning = false;
    private volatile boolean isPaused = false;
    private volatile long activeRunMillis = 0;
    private volatile long lastTickWallMs = 0;
    private volatile int simulationSpeed = 10;
    private boolean suppressSidebarSync = false;
    private final AtomicBoolean updatePending = new AtomicBoolean(false);

    private Robot selectedRobot;

    public MainWindow() {
        setTitle("Autonomous Warehouse Discrete Event Simulator");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        headerPanel = new HeaderPanel();
        add(headerPanel, BorderLayout.NORTH);

        sidebarPanel = new SidebarPanel();
        add(sidebarPanel, BorderLayout.EAST);

        // Start in clean Finite Batch Mode (drains to 0!) with staggered battery; user can toggle Live Stream in 1 click!
        controller = new WarehouseController(SCENARIO_WIDTH, SCENARIO_HEIGHT);
        controller.getConfig().setFleetSize(DEFAULT_ROBOT_COUNT);
        controller.getConfig().setContinuousOrdersPer100Ticks(0);
        controller.getConfig().setStaggerInitialBattery(true);
        controller.startSimulation(DEFAULT_ROBOT_COUNT);
        controller.addObserver(this);
        activeRunMillis = 0;
        lastTickWallMs = System.currentTimeMillis();

        gridView = new WarehousePanel(controller);
        statsPanel = new StatsPanel();
        metricsPanel = new MetricsPanel();
        fleetTablePanel = new FleetTablePanel();
        customizationPanel = new CustomizationPanel(
                controller,
                this::rebuildFromConfig,
                this::syncQuickControlsFromConfig
        );

        tabbedPane = new JTabbedPane();
        tabbedPane.setFont(DarkTheme.FONT_LABEL);
        tabbedPane.setBackground(DarkTheme.BG_DARK);
        tabbedPane.setForeground(DarkTheme.TEXT_HEADER);

        floorScrollPane = new JScrollPane(gridView);
        floorScrollPane.setBorder(BorderFactory.createEmptyBorder());
        floorScrollPane.getViewport().setBackground(DarkTheme.FLOOR_EMPTY);

        tabbedPane.addTab("Warehouse Floor", floorScrollPane);
        tabbedPane.addTab("Live Telemetry", statsPanel);
        tabbedPane.addTab("Fleet Table", fleetTablePanel);
        tabbedPane.addTab("Event Log", metricsPanel);
        tabbedPane.addTab("Advanced Settings", customizationPanel);
        add(tabbedPane, BorderLayout.CENTER);

        setupEventListeners();
        syncQuickControlsFromConfig();
        startSimulationThread();

        pack();
        Rectangle screenBounds = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        int targetW = Math.min(screenBounds.width - 24, 1380);
        int targetH = Math.min(screenBounds.height - 24, 860);
        setSize(Math.max(960, targetW), Math.max(660, targetH));
        setLocationRelativeTo(null);
        setVisible(true);

        floorScrollPane.getViewport().addComponentListener(new java.awt.event.ComponentAdapter() {
            private boolean autoFittedOnce = false;
            @Override
            public void componentResized(java.awt.event.ComponentEvent e) {
                if (!autoFittedOnce && floorScrollPane.getViewport().getExtentSize().width > 100) {
                    autoFittedOnce = true;
                    gridView.zoomToFit(floorScrollPane.getViewport().getExtentSize());
                }
            }
        });
        SwingUtilities.invokeLater(() -> gridView.zoomToFit(floorScrollPane.getViewport().getExtentSize()));
    }

    private void rebuildFromConfig() {
        boolean wasPaused = isPaused;
        isPaused = true;
        selectedRobot = null;
        gridView.setSelectedRobot(null);

        controller.applyConfigurationAndReset();
        controller.addObserver(this);

        activeRunMillis = 0;
        lastTickWallMs = System.currentTimeMillis();

        gridView.setController(controller);
        gridView.zoomToFit(floorScrollPane.getViewport().getExtentSize());
        gridView.refreshLayout();
        syncQuickControlsFromConfig();
        customizationPanel.syncFromConfig();
        updateSidebar();
        tabbedPane.setSelectedIndex(0); // Return focus straight to Warehouse Floor so user sees new setup immediately!
        isPaused = wasPaused;
        refreshHeaderState();
        gridView.repaint();
    }

    private void syncQuickControlsFromConfig() {
        suppressSidebarSync = true;
        try {
            SimulationConfig cfg = controller.getConfig();
            sidebarPanel.updateLiveFleetCount(controller.getRobots().size());
            sidebarPanel.getQuickPathfinderBox().setSelectedItem(cfg.getPathfindingMode());
            sidebarPanel.getQuickAssignerBox().setSelectedItem(cfg.getAssignmentMode());
            sidebarPanel.getQuickPriorityBox().setSelectedItem(cfg.getOrderPriorityMode());
            sidebarPanel.updateStreamToggleUI(cfg.getContinuousOrdersPer100Ticks() > 0);
            refreshHeaderState();
        } finally {
            suppressSidebarSync = false;
        }
    }

    private void applyPreset(SimulationConfig.ScenarioSource source, int w, int h, int density,
                             int docks, int chargers, int fleet, int fastPct, int heavyPct,
                             int orders, String profile, int streamRate) {
        SimulationConfig cfg = controller.getConfig();
        cfg.setScenarioSource(source);
        cfg.setGridWidth(w);
        cfg.setGridHeight(h);
        cfg.setShelfDensityPercent(density);
        cfg.setInboundDockCount(docks);
        cfg.setOutboundDockCount(docks);
        cfg.setChargerCount(chargers);
        cfg.setFleetSize(fleet);
        cfg.setFastRobotPercent(fastPct);
        cfg.setHeavyRobotPercent(heavyPct);
        cfg.setInitialOrderCount(orders);
        cfg.setOrderProfile(profile);
        cfg.setContinuousOrdersPer100Ticks(streamRate);
        rebuildFromConfig();
    }

    private void setupEventListeners() {
        // 1. Floor Mouse Selection & Live Paint Sync
        simulationSpeed = Math.max(1, sidebarPanel.getSpeedSlider().getValue());
        sidebarPanel.getSpeedSlider().addChangeListener(e ->
                simulationSpeed = Math.max(1, sidebarPanel.getSpeedSlider().getValue()));

        gridView.setSelectionListener(robot -> {
            this.selectedRobot = robot;
            updateSidebar();
        });

        gridView.setFloorModifiedListener(() -> {
            syncQuickControlsFromConfig();
            customizationPanel.syncFromConfig();
        });

        sidebarPanel.setBrushSelectionCallback(tool -> {
            gridView.setActiveTool(tool);
            tabbedPane.setSelectedIndex(0);
        });

        // 2. Top Toolbar Playback & Zoom Controls
        headerPanel.getPlayPauseBtn().addActionListener(e -> {
            isRunning = true;
            isPaused = !isPaused;
            lastTickWallMs = System.currentTimeMillis();
            sidebarPanel.setPlaybackState(isRunning, isPaused);
            refreshHeaderState();
        });

        headerPanel.getStepBtn().addActionListener(e -> {
            isRunning = true;
            isPaused = true;
            sidebarPanel.setPlaybackState(isRunning, isPaused);
            controller.tick();
            refreshHeaderState();
        });

        headerPanel.getResetBtn().addActionListener(e -> rebuildFromConfig());

        headerPanel.getZoomInBtn().addActionListener(e -> gridView.setTileSize(gridView.getTileSize() + 2));
        headerPanel.getZoomOutBtn().addActionListener(e -> gridView.setTileSize(gridView.getTileSize() - 2));
        headerPanel.getZoomFitBtn().addActionListener(e -> gridView.zoomToFit(floorScrollPane.getViewport().getExtentSize()));

        // 3. One-Click Scenario Presets
        sidebarPanel.getPresetBalancedBtn().addActionListener(e ->
                applyPreset(SimulationConfig.ScenarioSource.MEGA_WAREHOUSE, 70, 60, 45, 10, 25, 25, 25, 20, 200, "MIXED", 0));

        sidebarPanel.getPresetCompactBtn().addActionListener(e ->
                applyPreset(SimulationConfig.ScenarioSource.PROCEDURAL, 40, 30, 40, 4, 10, 14, 30, 20, 60, "MIXED", 0));

        sidebarPanel.getPresetRushBtn().addActionListener(e ->
                applyPreset(SimulationConfig.ScenarioSource.MEGA_WAREHOUSE, 70, 60, 45, 10, 25, 35, 35, 25, 150, "MIXED", 12));

        sidebarPanel.getPresetHeavyBtn().addActionListener(e ->
                applyPreset(SimulationConfig.ScenarioSource.MEGA_WAREHOUSE, 70, 60, 45, 10, 25, 28, 15, 55, 140, "HEAVY", 0));

        // 4. Order Flow & Overlays
        sidebarPanel.getContinuousStreamToggle().addActionListener(e -> {
            boolean enable = sidebarPanel.getContinuousStreamToggle().isSelected();
            controller.getConfig().setContinuousOrdersPer100Ticks(enable ? 12 : 0);
            sidebarPanel.updateStreamToggleUI(enable);
            customizationPanel.syncFromConfig();
            refreshHeaderState();
        });

        sidebarPanel.getInjectOrdersButton().addActionListener(e -> {
            controller.injectLiveOrders(20, controller.getConfig().getOrderProfile());
            refreshHeaderState();
        });

        sidebarPanel.getHeatmapToggle().addActionListener(e ->
                gridView.setHeatmapEnabled(sidebarPanel.getHeatmapToggle().isSelected()));

        sidebarPanel.getRegenerateButton().addActionListener(e -> rebuildFromConfig());

        // 5. Live Fleet Add / Remove (Zero Reset!)
        sidebarPanel.getAddFastBtn().addActionListener(e -> {
            controller.addLiveRobot("FAST");
            syncQuickControlsFromConfig();
            customizationPanel.syncFromConfig();
        });
        sidebarPanel.getAddHeavyBtn().addActionListener(e -> {
            controller.addLiveRobot("HEAVY");
            syncQuickControlsFromConfig();
            customizationPanel.syncFromConfig();
        });
        sidebarPanel.getAddStdBtn().addActionListener(e -> {
            controller.addLiveRobot("STANDARD");
            syncQuickControlsFromConfig();
            customizationPanel.syncFromConfig();
        });
        sidebarPanel.getRemoveRobotBtn().addActionListener(e -> {
            controller.removeOneIdleRobot();
            syncQuickControlsFromConfig();
            customizationPanel.syncFromConfig();
        });

        // 6. Live Hot-Swap Strategy Dropdowns
        sidebarPanel.getQuickPathfinderBox().addActionListener(e -> {
            if (suppressSidebarSync) return;
            SimulationConfig.PathfindingMode mode =
                    (SimulationConfig.PathfindingMode) sidebarPanel.getQuickPathfinderBox().getSelectedItem();
            if (mode != null) {
                controller.getConfig().setPathfindingMode(mode);
                controller.applyRuntimePolicies();
                customizationPanel.syncFromConfig();
            }
        });

        sidebarPanel.getQuickAssignerBox().addActionListener(e -> {
            if (suppressSidebarSync) return;
            SimulationConfig.AssignmentMode mode =
                    (SimulationConfig.AssignmentMode) sidebarPanel.getQuickAssignerBox().getSelectedItem();
            if (mode != null) {
                controller.getConfig().setAssignmentMode(mode);
                controller.applyRuntimePolicies();
                customizationPanel.syncFromConfig();
            }
        });

        sidebarPanel.getQuickPriorityBox().addActionListener(e -> {
            if (suppressSidebarSync) return;
            SimulationConfig.OrderPriorityMode mode =
                    (SimulationConfig.OrderPriorityMode) sidebarPanel.getQuickPriorityBox().getSelectedItem();
            if (mode != null) {
                controller.getConfig().setOrderPriorityMode(mode);
                controller.applyRuntimePolicies();
                customizationPanel.syncFromConfig();
            }
        });

        // 7. Quick Map Builder Generator & File I/O
        sidebarPanel.getGenerateCustomMapBtn().addActionListener(e -> {
            int idx = sidebarPanel.getCustomMapSizeBox().getSelectedIndex();
            int w = switch (idx) { case 0 -> 40; case 1 -> 55; case 3 -> 90; default -> 70; };
            int h = switch (idx) { case 0 -> 30; case 1 -> 45; case 3 -> 70; default -> 60; };
            int docks = Math.max(3, h / 6);
            int chargers = Math.max(6, w / 3);
            int density = sidebarPanel.getCustomDensitySlider().getValue();
            int fleet = Math.max(10, (w * h) / 160);
            int orders = Math.max(50, fleet * 6);
            applyPreset(SimulationConfig.ScenarioSource.PROCEDURAL, w, h, density, docks, chargers, fleet, 25, 20, orders, "MIXED",
                    controller.getConfig().getContinuousOrdersPer100Ticks());
        });

        sidebarPanel.getQuickLoadJsonBtn().addActionListener(e -> customizationPanel.openLoadScenarioDialog());
        sidebarPanel.getQuickSaveJsonBtn().addActionListener(e -> customizationPanel.openSaveScenarioDialog());
        sidebarPanel.getQuickExportCsvBtn().addActionListener(e -> customizationPanel.openExportCsvDialog());

        lastTickWallMs = System.currentTimeMillis();
        isRunning = true;
        isPaused = false;
        sidebarPanel.setPlaybackState(isRunning, isPaused);
        refreshHeaderState();
    }

    private void refreshHeaderState() {
        int queued = controller.getInboundQueue().size() + controller.getOutboundQueue().size();
        int inFlight = controller.getRobotAssignments().size();
        boolean stream = controller.getConfig().getContinuousOrdersPer100Ticks() > 0;
        headerPanel.updateStatusState(isPaused, stream, controller.getOrdersCompleted(), queued + inFlight);
    }

    private void startSimulationThread() {
        simulationThread = new Thread(() -> {
            System.out.println("✅ SIMULATION WORKER THREAD ONLINE.");
            while (!Thread.currentThread().isInterrupted()) {
                try {
                    long now = System.currentTimeMillis();
                    if (isRunning && !isPaused) {
                        activeRunMillis += Math.max(0, now - lastTickWallMs);
                        controller.tick();
                    }
                    lastTickWallMs = System.currentTimeMillis();
                    int speed = simulationSpeed;
                    int delay = Math.max(2, 1000 / Math.max(1, speed));
                    Thread.sleep(delay);
                } catch (InterruptedException ie) {
                    break;
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }, "SimulationEngine-Thread");
        simulationThread.setDaemon(true);
        simulationThread.start();
    }

    private void updateSidebar() {
        if (selectedRobot != null) {
            Order o = controller.getOrderForRobot(selectedRobot.getId());
            sidebarPanel.updateSelection(selectedRobot, o);
        } else {
            sidebarPanel.updateSelection(null, null);
        }
    }

    @Override
    public void propertyChange(PropertyChangeEvent evt) {
        if ("modelUpdate".equals(evt.getPropertyName())) {
            if (updatePending.compareAndSet(false, true)) {
                SwingUtilities.invokeLater(() -> {
                    try {
                        List<Robot> robots = controller.getRobots();
                        long ticks = controller.getTickCount();
                        int completed = controller.getOrdersCompleted();
                        int queued = controller.getInboundQueue().size() + controller.getOutboundQueue().size();
                        int inFlight = controller.getRobotAssignments().size();

                        gridView.recordVisits(robots);
                        gridView.repaint();

                        int activeRobots = (int) robots.stream()
                                .filter(r -> !r.isIdle() || controller.getRobotAssignments().containsKey(r.getId()))
                                .count();
                        double avgBattery = robots.stream()
                                .mapToDouble(Robot::getBatteryLevel)
                                .average()
                                .orElse(100.0);

                        double elapsedSec = Math.max(0.2, activeRunMillis / 1000.0);
                        double ordersPerSec = completed / elapsedSec;

                        headerPanel.updateDetailedMetrics(activeRobots, robots.size(), completed, queued, inFlight);
                        headerPanel.updateRate(ordersPerSec);
                        refreshHeaderState();

                        sidebarPanel.updateTelemetry(ticks, activeRobots, robots.size(), avgBattery, ordersPerSec, completed);
                        statsPanel.updateExtendedTelemetry(
                                ticks,
                                controller.getDesEventsProcessed(),
                                activeRobots,
                                robots.size(),
                                avgBattery,
                                ordersPerSec,
                                completed,
                                controller.getAverageTaskCompletionTicks(),
                                controller.getShelfOccupancyPercent(),
                                controller.getDockDispatcher().getTotalActiveDockLoad()
                        );

                        updateSidebar();
                        fleetTablePanel.updateFleet(robots, controller.getRobotAssignments());

                        if (controller.getMetricsCollector() != null) {
                            metricsPanel.updateTable(controller.getMetricsCollector().getHistory());
                        }
                    } finally {
                        updatePending.set(false);
                    }
                });
            }
        }
    }
}
