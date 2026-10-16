package com.amazonia.ui;

import com.amazonia.model.Order;
import com.amazonia.model.Robot;
import com.amazonia.simulation.WarehouseController;

import javax.swing.*;
import java.awt.*;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.List;

/**
 * Main application window and Mission Control dashboard.
 * Connects simulation observer events with UI rendering dispatch.
 */
public class MainWindow extends JFrame implements PropertyChangeListener {
    private static final int SCENARIO_WIDTH = 70;
    private static final int SCENARIO_HEIGHT = 60;
    private static final int DEFAULT_ROBOT_COUNT = 10;

    private WarehouseController controller;
    private final WarehousePanel gridView;
    private final HeaderPanel headerPanel;
    private final SidebarPanel sidebarPanel;
    private final StatsPanel statsPanel;
    private final MetricsPanel metricsPanel;
    private final FleetTablePanel fleetTablePanel;

    private Thread simulationThread;
    private volatile boolean isRunning = false;
    private volatile boolean isPaused = false;
    private long simStartTimeMs = 0;
    private final java.util.concurrent.atomic.AtomicBoolean updatePending = new java.util.concurrent.atomic.AtomicBoolean(false);

    private Robot selectedRobot;

    public MainWindow() {
        setTitle("Amazonia - Autonomous Fulfillment Center Simulation OS");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        headerPanel = new HeaderPanel();
        add(headerPanel, BorderLayout.NORTH);

        sidebarPanel = new SidebarPanel();
        add(sidebarPanel, BorderLayout.EAST);

        loadSimulation();

        gridView = new WarehousePanel(controller);
        statsPanel = new StatsPanel();
        metricsPanel = new MetricsPanel();
        fleetTablePanel = new FleetTablePanel();

        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.setBackground(DarkTheme.BG_DARK);
        tabbedPane.setForeground(DarkTheme.TEXT_HEADER);

        JScrollPane scrollPane = new JScrollPane(gridView);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.getViewport().setBackground(DarkTheme.FLOOR_EMPTY);

        tabbedPane.addTab("Warehouse Floor", scrollPane);
        tabbedPane.addTab("Live Telemetry", statsPanel);
        tabbedPane.addTab("System Event Log", metricsPanel);
        tabbedPane.addTab("Fleet Status", fleetTablePanel);
        add(tabbedPane, BorderLayout.CENTER);

        setupEventListeners();
        startSimulationThread();

        pack();
        setLocationRelativeTo(null);
        setVisible(true);
    }

    private void loadSimulation() {
        int robotCount = (sidebarPanel != null) ? sidebarPanel.getRobotCount() : DEFAULT_ROBOT_COUNT;
        String orderPreset = (sidebarPanel != null) ? sidebarPanel.getOrderPreset() : "200 Mixed";

        if (controller != null) {
            controller.resetSimulation(robotCount);
        } else {
            controller = new WarehouseController(SCENARIO_WIDTH, SCENARIO_HEIGHT);
            controller.startSimulation(robotCount);
        }

        // Apply dynamic order profile
        if ("100 High-Priority".equals(orderPreset)) {
            controller.setOrderProfile("HIGH", 100);
        } else if ("150 Heavy".equals(orderPreset)) {
            controller.setOrderProfile("HEAVY", 150);
        } else if ("500 Stress".equals(orderPreset)) {
            controller.setOrderProfile("MIXED", 500);
        } else {
            controller.setOrderProfile("MIXED", 200);
        }

        controller.addObserver(this);
        simStartTimeMs = System.currentTimeMillis();
    }

    private void setupEventListeners() {
        // Robot Selection Listener on Grid
        gridView.setSelectionListener(robot -> {
            this.selectedRobot = robot;
            updateSidebar();
        });

        // 1. Playback: Start Button
        sidebarPanel.getStartButton().addActionListener(e -> {
            isRunning = true;
            isPaused = false;
            sidebarPanel.setPlaybackState(isRunning, isPaused);
        });

        // 2. Playback: Pause Button
        sidebarPanel.getPauseButton().addActionListener(e -> {
            isPaused = true;
            sidebarPanel.setPlaybackState(isRunning, isPaused);
        });

        // 3. Playback: Resume Button
        sidebarPanel.getResumeButton().addActionListener(e -> {
            isRunning = true;
            isPaused = false;
            sidebarPanel.setPlaybackState(isRunning, isPaused);
        });

        // 4. Playback: Heatmap Mode Toggle
        sidebarPanel.getHeatmapToggle().addActionListener(e -> {
            boolean enabled = sidebarPanel.getHeatmapToggle().isSelected();
            gridView.setHeatmapEnabled(enabled);
        });

        // 5. Dynamic Fleet Spinner
        sidebarPanel.getRobotSpinner().addChangeListener(e -> {
            boolean wasPaused = isPaused;
            isPaused = true;
            selectedRobot = null;
            gridView.setSelectedRobot(null);
            gridView.clearHeatmap();
            loadSimulation();
            gridView.setController(controller);
            updateSidebar();
            isPaused = wasPaused;
            gridView.repaint();
        });

        // 6. Dynamic Order Preset Selector
        sidebarPanel.getOrderPresetBox().addActionListener(e -> {
            boolean wasPaused = isPaused;
            isPaused = true;
            selectedRobot = null;
            gridView.setSelectedRobot(null);
            gridView.clearHeatmap();
            loadSimulation();
            gridView.setController(controller);
            updateSidebar();
            isPaused = wasPaused;
            gridView.repaint();
        });

        // 7. Playback: Speed Slider Sync (1x to 50x)
        // Only one slider now in sidebarPanel, no need to sync
        sidebarPanel.getSpeedSlider().addChangeListener(e -> {
            // UI updates automatically via the slider listener inside SidebarPanel
        });

        // 8. Playback: Scenario Reload / Regenerate
        sidebarPanel.getRegenerateButton().addActionListener(e -> {
            boolean wasPaused = isPaused;
            isPaused = true;
            selectedRobot = null;
            gridView.setSelectedRobot(null);
            gridView.clearHeatmap();
            loadSimulation();
            gridView.setController(controller);
            updateSidebar();
            isPaused = wasPaused;
            gridView.repaint();
        });

        // Default playback state: Running active
        isRunning = true;
        isPaused = false;
        sidebarPanel.setPlaybackState(isRunning, isPaused);
    }

    private void startSimulationThread() {
        simulationThread = new Thread(() -> {
            System.out.println("✅ SIMULATION WORKER THREAD ONLINE.");
            while (!Thread.currentThread().isInterrupted()) {
                try {
                    if (isRunning && !isPaused && controller != null) {
                        controller.tick();
                    }
                    int speed = sidebarPanel.getSpeedSlider().getValue();
                    int delay = Math.max(1, 1000 / Math.max(1, speed));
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
        if (selectedRobot != null && controller != null) {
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
                        if (controller == null) return;

                        List<Robot> robots = controller.getRobots();
                        long ticks = controller.getTickCount();
                        int completed = controller.getOrdersCompleted();
                        int pending = controller.getInboundQueue().size() + controller.getOutboundQueue().size();

                        // 1. Record visit density for Heatmap
                        gridView.recordVisits(robots);
                        gridView.repaint();

                        // 2. Compute performance telemetry
                        int activeRobots = (int) robots.stream().filter(r -> !r.isIdle()).count();
                        double avgBattery = robots.stream()
                                .mapToDouble(Robot::getBatteryLevel)
                                .average()
                                .orElse(100.0);

                        long now = System.currentTimeMillis();
                        double elapsedSec = Math.max(0.1, (now - simStartTimeMs) / 1000.0);
                        double ordersPerSec = completed / elapsedSec;

                        // 3. Dispatch updates to UI panels
                        headerPanel.updateMetrics(activeRobots, robots.size(), completed, pending);
                        headerPanel.updateRate(ordersPerSec);

                        sidebarPanel.updateTelemetry(ticks, activeRobots, robots.size(), avgBattery, ordersPerSec, completed);
                        statsPanel.updateTelemetry(ticks, activeRobots, robots.size(), avgBattery, ordersPerSec, completed);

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