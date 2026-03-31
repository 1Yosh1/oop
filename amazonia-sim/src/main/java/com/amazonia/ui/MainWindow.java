package com.amazonia.ui;

import com.amazonia.io.ScenarioLoader;
import com.amazonia.simulation.WarehouseController;
import com.amazonia.model.Robot;
import com.amazonia.model.Order;
import javax.swing.*;
import java.awt.*;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;

public class MainWindow extends JFrame implements PropertyChangeListener {
    private WarehouseController controller;
    private final WarehousePanel gridView;
    private final HeaderPanel headerPanel;
    private final SidebarPanel sidebarPanel;
    private final Thread simulationThread;
    private volatile boolean isPaused = false;
    private final MetricsPanel metricsPanel;
    private Robot selectedRobot;

    public MainWindow() {
        setTitle("Amazonia Brain v3.1 [Auto-Correct Active]"); // Updated Title
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        headerPanel = new HeaderPanel();
        add(headerPanel, BorderLayout.NORTH);

        sidebarPanel = new SidebarPanel();
        add(sidebarPanel, BorderLayout.EAST);

        loadSimulation();

        gridView = new WarehousePanel(controller);
        metricsPanel = new MetricsPanel();

        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.addTab("Visual Simulation", new JScrollPane(gridView));
        tabbedPane.addTab("Live Metrics", metricsPanel);
        add(tabbedPane, BorderLayout.CENTER);

        setupControlPanel();

        simulationThread = new Thread(() -> {
            System.out.println("VISUAL ENGINE STARTED...");
            while (true) {
                try {
                    if (!isPaused && controller != null) {
                        controller.tick();
                    }
                    // Dynamic Speed Control
                    int speed = sidebarPanel.getSpeedSlider().getValue();
                    Thread.sleep(1000 / Math.max(1, speed)); 
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        });
        simulationThread.start();

        pack();
        setLocationRelativeTo(null);
        setVisible(true);
    }

    private void loadSimulation() {
        // These constants should match the scenario being loaded (from gen.py)
        final int SCENARIO_WIDTH = 70;
        final int SCENARIO_HEIGHT = 60;
        final int DEFAULT_ROBOT_COUNT = 10; // Fallback if scenario has no robots

        // Create a new controller. The controller's startSimulation method
        // is now responsible for loading the scenario file internally.
        this.controller = new WarehouseController(SCENARIO_WIDTH, SCENARIO_HEIGHT);
        this.controller.startSimulation(DEFAULT_ROBOT_COUNT);
        this.controller.addObserver(this);
    }

    private void setupControlPanel() {
        headerPanel.getPauseButton().addActionListener(e -> {
            isPaused = !isPaused;
            headerPanel.getPauseButton().setText(isPaused ? "RESUME" : "PAUSE");
        });
        headerPanel.getRegenerateButton().addActionListener(e -> {
            isPaused = true;
            loadSimulation();
            selectedRobot = null; // Clear selection on reset
            gridView.setController(controller);
            gridView.repaint();
            isPaused = false;
        });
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
            SwingUtilities.invokeLater(() -> {
                gridView.repaint();
                int active = (int) controller.getRobots().stream().filter(r -> !r.isIdle()).count();
                headerPanel.updateMetrics(active, controller.getRobots().size(), (int)evt.getOldValue(), (int)evt.getNewValue());
                updateSidebar();
                metricsPanel.updateTable(controller.getMetricsCollector().getHistory());
            });
        }
    }

    private void loadSimulation() {
        // ... existing code ...
        // These constants should match the scenario being loaded (from gen.py)
        final int SCENARIO_WIDTH = 70;
        final int SCENARIO_HEIGHT = 60;
        final int DEFAULT_ROBOT_COUNT = 10; // Fallback if scenario has no robots

        // Create a new controller. The controller's startSimulation method
        // is now responsible for loading the scenario file internally.
        this.controller = new WarehouseController(SCENARIO_WIDTH, SCENARIO_HEIGHT);
        this.controller.startSimulation(DEFAULT_ROBOT_COUNT);
        this.controller.addObserver(this);
        
        // Wire up selection listener
        if (gridView != null) {
            gridView.setSelectionListener(r -> {
                this.selectedRobot = r;
                gridView.setSelectedRobot(r);
                updateSidebar();
            });
        }
    }
}