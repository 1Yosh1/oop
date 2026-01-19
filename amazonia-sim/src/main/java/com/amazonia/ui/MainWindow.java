package com.amazonia.ui;

import com.amazonia.simulation.WarehouseController;
import javax.swing.*;
import java.awt.*;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import com.amazonia.io.ScenarioLoader;

public class MainWindow extends JFrame implements PropertyChangeListener {
    private WarehousePanel gridView;
    private StatsPanel statsView;
    private WarehouseController controller;

    public MainWindow() {
        super("Amazonia: Fulfillment Center Simulation");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout()); // [cite: 9]

        // 1. Initialize Controller (The Brain)
        // 50x30 Grid, 5 Robots
        controller = ScenarioLoader.loadScenario("/Users/eyoas.zewd/Amazonia/amazonia-sim/src/main/resources/scenarios/basic_layout.json");
        controller.addObserver(this); // Listen for updates

        // 2. Setup UI Components
        gridView = new WarehousePanel(controller);
        statsView = new StatsPanel();

        add(gridView, BorderLayout.CENTER); // [cite: 10]
        add(statsView, BorderLayout.EAST);   // [cite: 11]

        pack();
        setLocationRelativeTo(null);
        setVisible(true);

        // 3. Start Simulation in Background Thread [cite: 70]
        startSimulation();
    }

    private void startSimulation() {
        Thread simThread = new Thread(() -> {
            System.out.println("Simulation Thread Started..."); // DEBUG
            while (true) {
                try {
                    controller.tick();
                    Thread.sleep(100); // 1 Tick = 100ms
                } catch (InterruptedException e) {
                    e.printStackTrace();
                } catch (Exception e) {
                    // CATCH CRASHES HERE
                    System.err.println("CRITICAL SIMULATION ERROR:");
                    e.printStackTrace();
                    break; // Stop loop so we don't spam console
                }
            }
        });
        simThread.start();
    }

    // 4. Handle Updates (The Observer Pattern) [cite: 49]
    @Override
    public void propertyChange(PropertyChangeEvent evt) {
        if ("modelUpdate".equals(evt.getPropertyName())) {
            // System.out.println("UI Received Update!"); // DEBUG
            // Update UI on the Event Dispatch Thread
            SwingUtilities.invokeLater(() -> {
                gridView.repaint(); // Redraw grid
                statsView.updateStats(controller.getTickCount(), controller.getRobots().size());
            });
        }
    }
}