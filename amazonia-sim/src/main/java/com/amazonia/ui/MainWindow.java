package com.amazonia.ui;

import com.amazonia.io.ScenarioLoader;
import com.amazonia.simulation.WarehouseController;
import javax.swing.*;
import java.awt.*;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;

public class MainWindow extends JFrame implements PropertyChangeListener {
    private WarehouseController controller;
    private final WarehousePanel gridView;
    private final HeaderPanel headerPanel;
    private final Thread simulationThread;
    private volatile boolean isPaused = false;

    public MainWindow() {
        setTitle("Amazonia Brain v3.0 [Debug Mode]"); // Updated Title
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        headerPanel = new HeaderPanel();
        add(headerPanel, BorderLayout.NORTH);

        loadSimulation("/Users/eyoas.zewd/Amazonia/amazonia-sim/src/main/resources/scenarios/mega_warehouse.json"); // Or basic_layout.json

        gridView = new WarehousePanel(controller);
        add(new JScrollPane(gridView), BorderLayout.CENTER);

        setupControlPanel();

        simulationThread = new Thread(() -> {
            System.out.println("VISUAL ENGINE STARTED...");
            while (true) {
                try {
                    if (!isPaused && controller != null) {
                        controller.tick();
                    }
                    // INCREASED SPEED: 50ms = 20 FPS (Smoother)
                    Thread.sleep(50); 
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

    private void loadSimulation(String path) {
        try {
            System.out.println("Loading: " + path);
            this.controller = ScenarioLoader.loadScenario(path);
        } catch (Exception e) {
            System.err.println("Load Failed. Using Default.");
            this.controller = new WarehouseController(60, 40); 
            this.controller.startSimulation(50); 
        }
        if (this.controller != null) this.controller.addObserver(this);
    }

    private void setupControlPanel() {
        headerPanel.getPauseButton().addActionListener(e -> {
            isPaused = !isPaused;
            headerPanel.getPauseButton().setText(isPaused ? "RESUME" : "PAUSE");
        });
        headerPanel.getRegenerateButton().addActionListener(e -> {
            isPaused = true;
            loadSimulation("/Users/eyoas.zewd/Amazonia/amazonia-sim/src/main/resources/scenarios/mega_warehouse.json");
            gridView.setController(controller);
            gridView.repaint();
            isPaused = false;
        });
    }

    @Override
    public void propertyChange(PropertyChangeEvent evt) {
        if ("modelUpdate".equals(evt.getPropertyName())) {
            SwingUtilities.invokeLater(() -> {
                gridView.repaint();
                int active = (int) controller.getRobots().stream().filter(r -> !r.isIdle()).count();
                headerPanel.updateMetrics(active, controller.getRobots().size(), (int)evt.getOldValue(), (int)evt.getNewValue());
            });
        }
    }
}