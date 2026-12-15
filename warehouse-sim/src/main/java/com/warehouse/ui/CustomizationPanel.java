package com.warehouse.ui;

import com.warehouse.io.ScenarioWriter;
import com.warehouse.simulation.SimulationConfig;
import com.warehouse.simulation.WarehouseController;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.io.IOException;

/**
 * Full-page Advanced Settings & Experiment Studio with plain-language labels,
 * live slider feedback, and 1-click JSON/CSV file management.
 */
public class CustomizationPanel extends JPanel {

    private final Runnable onRebuildSimulation;
    private final Runnable onLivePolicyChanged;
    private WarehouseController controller;

    // Card 1: Warehouse Floor Setup
    private JComboBox<SimulationConfig.ScenarioSource> scenarioSourceBox;
    private JSpinner widthSpinner;
    private JSpinner heightSpinner;
    private JSlider shelfDensitySlider;
    private JLabel shelfDensityLabel;
    private JSpinner inboundDocksSpinner;
    private JSpinner outboundDocksSpinner;
    private JSpinner chargersSpinner;
    private JSpinner dockCapacitySpinner;
    private JLabel activeFileLabel;

    // Card 2: Robot Fleet Mix
    private JSpinner fleetSizeSpinner;
    private JSlider fastPctSlider;
    private JLabel fastPctLabel;
    private JSlider heavyPctSlider;
    private JLabel heavyPctLabel;
    private JLabel standardPctLabel;
    private JSpinner initialOrdersSpinner;
    private JComboBox<String> orderProfileBox;

    // Card 3: Routing & Dispatch Strategies (Live)
    private JComboBox<SimulationConfig.PathfindingMode> pathfindingBox;
    private JComboBox<SimulationConfig.AssignmentMode> assignmentBox;
    private JComboBox<SimulationConfig.OrderPriorityMode> priorityBox;
    private JComboBox<SimulationConfig.CollisionMode> collisionBox;

    // Card 4: Battery & Continuous Arrival Rate (Live)
    private JSlider lowBattSlider;
    private JLabel lowBattLabel;
    private JSlider oppBattSlider;
    private JLabel oppBattLabel;
    private JComboBox<String> drainMultBox;
    private JComboBox<String> arrivalRateBox;

    private boolean syncing = false;

    public CustomizationPanel(WarehouseController controller, Runnable onRebuildSimulation, Runnable onLivePolicyChanged) {
        this.controller = controller;
        this.onRebuildSimulation = onRebuildSimulation;
        this.onLivePolicyChanged = onLivePolicyChanged;

        setLayout(new BorderLayout(14, 14));
        setBackground(DarkTheme.BG_DARK);
        setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        JPanel headerBar = new JPanel(new BorderLayout(0, 4));
        headerBar.setOpaque(false);
        JLabel title = new JLabel("Advanced Warehouse & Experiment Settings");
        title.setFont(DarkTheme.FONT_TITLE);
        title.setForeground(DarkTheme.TEXT_HEADER);
        JLabel subtitle = new JLabel("Tip: Common controls also live on the right sidebar next to the Warehouse Floor. Bottom cards apply live without resetting.");
        subtitle.setFont(DarkTheme.FONT_VALUE);
        subtitle.setForeground(DarkTheme.TEXT_MUTED);
        headerBar.add(title, BorderLayout.NORTH);
        headerBar.add(subtitle, BorderLayout.SOUTH);
        add(headerBar, BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridLayout(2, 2, 16, 16));
        grid.setOpaque(false);

        grid.add(buildLayoutCard());
        grid.add(buildFleetCard());
        grid.add(buildStrategyCard());
        grid.add(buildEnergyAndDesCard());

        JScrollPane scroll = new JScrollPane(grid);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(DarkTheme.BG_DARK);
        add(scroll, BorderLayout.CENTER);

        syncFromConfig();
    }

    public void setController(WarehouseController controller) {
        this.controller = controller;
        syncFromConfig();
    }

    public void syncFromConfig() {
        if (controller == null) return;
        syncing = true;
        try {
            SimulationConfig cfg = controller.getConfig();
            scenarioSourceBox.setSelectedItem(cfg.getScenarioSource());
            widthSpinner.setValue(cfg.getGridWidth());
            heightSpinner.setValue(cfg.getGridHeight());
            shelfDensitySlider.setValue(cfg.getShelfDensityPercent());
            shelfDensityLabel.setText("Shelf Pod Density: " + cfg.getShelfDensityPercent() + "%");
            inboundDocksSpinner.setValue(cfg.getInboundDockCount());
            outboundDocksSpinner.setValue(cfg.getOutboundDockCount());
            chargersSpinner.setValue(cfg.getChargerCount());
            dockCapacitySpinner.setValue(cfg.getDockCapacity());

            fleetSizeSpinner.setValue(cfg.getFleetSize());
            fastPctSlider.setValue(cfg.getFastRobotPercent());
            fastPctLabel.setText("Fast Robots (2× speed): " + cfg.getFastRobotPercent() + "%");
            heavyPctSlider.setValue(cfg.getHeavyRobotPercent());
            heavyPctLabel.setText("Heavy Carriers (>20kg): " + cfg.getHeavyRobotPercent() + "%");
            updateStandardPercentLabel();

            pathfindingBox.setSelectedItem(cfg.getPathfindingMode());
            assignmentBox.setSelectedItem(cfg.getAssignmentMode());
            priorityBox.setSelectedItem(cfg.getOrderPriorityMode());
            collisionBox.setSelectedItem(cfg.getCollisionMode());

            int lowB = (int) Math.round(cfg.getLowBatteryThreshold());
            int oppB = (int) Math.round(cfg.getOpportunisticChargeThreshold());
            lowBattSlider.setValue(lowB);
            lowBattLabel.setText("Must Charge Below: " + lowB + "%");
            oppBattSlider.setValue(oppB);
            oppBattLabel.setText("Idle Top-Up Below: " + oppB + "%");

            initialOrdersSpinner.setValue(cfg.getInitialOrderCount());
            orderProfileBox.setSelectedItem(cfg.getOrderProfile());

            int rate = cfg.getContinuousOrdersPer100Ticks();
            if (rate <= 0) arrivalRateBox.setSelectedIndex(0);
            else if (rate <= 3) arrivalRateBox.setSelectedIndex(1);
            else if (rate <= 8) arrivalRateBox.setSelectedIndex(2);
            else if (rate <= 18) arrivalRateBox.setSelectedIndex(3);
            else arrivalRateBox.setSelectedIndex(4);

            File f = cfg.getCustomScenarioFile();
            activeFileLabel.setText(f != null ? "Loaded File: " + f.getName() : "Using: " + cfg.getScenarioSource());
            toggleProceduralFields();
        } finally {
            syncing = false;
        }
    }

    private JPanel buildLayoutCard() {
        JPanel card = createStudioCard("Warehouse Dimensions & Facilities", "Rebuilds floor map when you click Apply Floor Layout");

        JPanel form = new JPanel(new GridLayout(8, 2, 10, 6));
        form.setOpaque(false);

        scenarioSourceBox = new JComboBox<>(SimulationConfig.ScenarioSource.values());
        widthSpinner = new JSpinner(new SpinnerNumberModel(70, 20, 120, 5));
        heightSpinner = new JSpinner(new SpinnerNumberModel(60, 20, 100, 5));
        shelfDensityLabel = new JLabel("Shelf Pod Density: 45%");
        shelfDensityLabel.setFont(DarkTheme.FONT_VALUE);
        shelfDensityLabel.setForeground(DarkTheme.TEXT_HEADER);
        shelfDensitySlider = new JSlider(15, 75, 45);
        shelfDensitySlider.setOpaque(false);
        shelfDensitySlider.addChangeListener(e -> shelfDensityLabel.setText("Shelf Pod Density: " + shelfDensitySlider.getValue() + "%"));

        inboundDocksSpinner = new JSpinner(new SpinnerNumberModel(10, 1, 20, 1));
        outboundDocksSpinner = new JSpinner(new SpinnerNumberModel(10, 1, 20, 1));
        chargersSpinner = new JSpinner(new SpinnerNumberModel(25, 2, 40, 1));
        dockCapacitySpinner = new JSpinner(new SpinnerNumberModel(2, 1, 10, 1));

        scenarioSourceBox.addActionListener(e -> toggleProceduralFields());

        addFormRow(form, "Floor Template:", scenarioSourceBox);
        addFormRow(form, "Width (tiles):", widthSpinner);
        addFormRow(form, "Height (tiles):", heightSpinner);
        form.add(shelfDensityLabel);
        form.add(shelfDensitySlider);
        addFormRow(form, "West Inbound Docks:", inboundDocksSpinner);
        addFormRow(form, "East Outbound Docks:", outboundDocksSpinner);
        addFormRow(form, "North Chargers (⚡):", chargersSpinner);
        addFormRow(form, "Max Robots per Dock:", dockCapacitySpinner);

        card.add(form, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout(6, 6));
        footer.setOpaque(false);
        activeFileLabel = new JLabel("Using: Mega Warehouse (70x60)");
        activeFileLabel.setFont(DarkTheme.FONT_SMALL);
        activeFileLabel.setForeground(DarkTheme.TEXT_MUTED);
        footer.add(activeFileLabel, BorderLayout.NORTH);

        JPanel btnRow = new JPanel(new GridLayout(1, 4, 6, 0));
        btnRow.setOpaque(false);

        JButton applyBtn = createButton("Apply Floor Layout", DarkTheme.ACCENT_GREEN);
        applyBtn.addActionListener(e -> applyFullRebuild());

        JButton loadBtn = createButton("Load JSON...", DarkTheme.ACCENT_BLUE);
        loadBtn.addActionListener(e -> openLoadScenarioDialog());

        JButton saveBtn = createButton("Save JSON...", DarkTheme.BG_BUTTON);
        saveBtn.addActionListener(e -> openSaveScenarioDialog());

        JButton csvBtn = createButton("Export CSV...", new Color(126, 68, 168));
        csvBtn.addActionListener(e -> openExportCsvDialog());

        btnRow.add(applyBtn);
        btnRow.add(loadBtn);
        btnRow.add(saveBtn);
        btnRow.add(csvBtn);
        footer.add(btnRow, BorderLayout.SOUTH);

        card.add(footer, BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildFleetCard() {
        JPanel card = createStudioCard("Fleet Specialization Mix & Starting Batch", "Set starting fleet mix & initial orders, then click Rebuild Fleet");

        JPanel form = new JPanel(new GridLayout(6, 2, 10, 6));
        form.setOpaque(false);

        fleetSizeSpinner = new JSpinner(new SpinnerNumberModel(25, 1, 120, 5));

        fastPctLabel = new JLabel("Fast Robots (2× speed): 25%");
        fastPctLabel.setFont(DarkTheme.FONT_VALUE);
        fastPctLabel.setForeground(DarkTheme.TEXT_HEADER);
        fastPctSlider = new JSlider(0, 100, 25);
        fastPctSlider.setOpaque(false);

        heavyPctLabel = new JLabel("Heavy Carriers (>20kg): 20%");
        heavyPctLabel.setFont(DarkTheme.FONT_VALUE);
        heavyPctLabel.setForeground(DarkTheme.TEXT_HEADER);
        heavyPctSlider = new JSlider(0, 100, 20);
        heavyPctSlider.setOpaque(false);

        standardPctLabel = new JLabel("55% Standard Robots");
        standardPctLabel.setFont(DarkTheme.FONT_LABEL);
        standardPctLabel.setForeground(DarkTheme.ACCENT_GREEN);

        initialOrdersSpinner = new JSpinner(new SpinnerNumberModel(200, 10, 1500, 50));
        orderProfileBox = new JComboBox<>(new String[]{"MIXED", "HIGH", "HEAVY"});

        fastPctSlider.addChangeListener(e -> clampMixSliders(true));
        heavyPctSlider.addChangeListener(e -> clampMixSliders(false));

        addFormRow(form, "Starting Robot Count:", fleetSizeSpinner);
        form.add(fastPctLabel);
        form.add(fastPctSlider);
        form.add(heavyPctLabel);
        form.add(heavyPctSlider);
        addFormRow(form, "Remaining Balance:", standardPctLabel);
        addFormRow(form, "Starting Order Batch:", initialOrdersSpinner);
        addFormRow(form, "Package Weight Mix:", orderProfileBox);

        card.add(form, BorderLayout.CENTER);

        JButton applyFleetBtn = createButton("Rebuild Fleet & Order Batch", DarkTheme.ACCENT_GREEN);
        applyFleetBtn.addActionListener(e -> applyFullRebuild());
        card.add(applyFleetBtn, BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildStrategyCard() {
        JPanel card = createStudioCard("Routing & Task Assignment Algorithms", "Changes take effect immediately on the running floor");

        JPanel form = new JPanel(new GridLayout(4, 2, 10, 10));
        form.setOpaque(false);

        pathfindingBox = new JComboBox<>(SimulationConfig.PathfindingMode.values());
        assignmentBox = new JComboBox<>(SimulationConfig.AssignmentMode.values());
        priorityBox = new JComboBox<>(SimulationConfig.OrderPriorityMode.values());
        collisionBox = new JComboBox<>(SimulationConfig.CollisionMode.values());

        pathfindingBox.addActionListener(e -> pushRuntimePolicies());
        assignmentBox.addActionListener(e -> pushRuntimePolicies());
        priorityBox.addActionListener(e -> pushRuntimePolicies());
        collisionBox.addActionListener(e -> pushRuntimePolicies());

        addFormRow(form, "Pathfinding Algorithm:", pathfindingBox);
        addFormRow(form, "Robot Auction Strategy:", assignmentBox);
        addFormRow(form, "Queue Priority Order:", priorityBox);
        addFormRow(form, "Collision & Yield Policy:", collisionBox);

        card.add(form, BorderLayout.CENTER);

        JTextArea guide = new JTextArea(
                "• Highway One-Way A* prevents head-on aisle collisions and enforces rotary dock exits.\n" +
                "• Battery & Specialist Auction assigns heavy (>20kg) boxes to HeavyCarrierRobots and urgent items to FastRobots."
        );
        guide.setEditable(false);
        guide.setLineWrap(true);
        guide.setWrapStyleWord(true);
        guide.setOpaque(false);
        guide.setFont(DarkTheme.FONT_SMALL);
        guide.setForeground(DarkTheme.TEXT_MUTED);
        card.add(guide, BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildEnergyAndDesCard() {
        JPanel card = createStudioCard("Battery Rules & Continuous Order Arrivals", "Changes take effect immediately without resetting");

        JPanel form = new JPanel(new GridLayout(4, 2, 10, 8));
        form.setOpaque(false);

        lowBattLabel = new JLabel("Must Charge Below: 35%");
        lowBattLabel.setFont(DarkTheme.FONT_VALUE);
        lowBattLabel.setForeground(DarkTheme.TEXT_HEADER);
        lowBattSlider = new JSlider(15, 65, 35);
        lowBattSlider.setOpaque(false);

        oppBattLabel = new JLabel("Idle Top-Up Below: 70%");
        oppBattLabel.setFont(DarkTheme.FONT_VALUE);
        oppBattLabel.setForeground(DarkTheme.TEXT_HEADER);
        oppBattSlider = new JSlider(30, 95, 70);
        oppBattSlider.setOpaque(false);

        drainMultBox = new JComboBox<>(new String[]{"0.5× (Eco Battery)", "1.0× (Standard)", "1.5× (Heavy Wear)", "2.5× (Stress Test)"});
        drainMultBox.setSelectedIndex(1);

        arrivalRateBox = new JComboBox<>(new String[]{
                "Off — Finite Batch (Drains to 0)",
                "Light Stream (3 orders / 100 ticks)",
                "Steady Stream (8 orders / 100 ticks)",
                "Busy Stream (12 orders / 100 ticks)",
                "Peak Rush (25 orders / 100 ticks)"
        });

        lowBattSlider.addChangeListener(e -> {
            lowBattLabel.setText("Must Charge Below: " + lowBattSlider.getValue() + "%");
            pushRuntimePolicies();
        });
        oppBattSlider.addChangeListener(e -> {
            oppBattLabel.setText("Idle Top-Up Below: " + oppBattSlider.getValue() + "%");
            pushRuntimePolicies();
        });
        drainMultBox.addActionListener(e -> pushRuntimePolicies());
        arrivalRateBox.addActionListener(e -> pushRuntimePolicies());

        form.add(lowBattLabel);
        form.add(lowBattSlider);
        form.add(oppBattLabel);
        form.add(oppBattSlider);
        addFormRow(form, "Battery Drain Speed:", drainMultBox);
        addFormRow(form, "Continuous Order Stream:", arrivalRateBox);

        card.add(form, BorderLayout.CENTER);

        JPanel burstRow = new JPanel(new GridLayout(1, 3, 8, 0));
        burstRow.setOpaque(false);

        JButton addMixed = createButton("+25 Mixed Orders", DarkTheme.ACCENT_BLUE);
        addMixed.addActionListener(e -> {
            controller.injectLiveOrders(25, "MIXED");
            onLivePolicyChanged.run();
        });

        JButton addUrgent = createButton("+25 Urgent Orders", DarkTheme.ACCENT_AMBER);
        addUrgent.addActionListener(e -> {
            controller.injectLiveOrders(25, "HIGH");
            onLivePolicyChanged.run();
        });

        JButton addHeavy = createButton("+25 Heavy Orders", DarkTheme.ACCENT_RED);
        addHeavy.addActionListener(e -> {
            controller.injectLiveOrders(25, "HEAVY");
            onLivePolicyChanged.run();
        });

        burstRow.add(addMixed);
        burstRow.add(addUrgent);
        burstRow.add(addHeavy);
        card.add(burstRow, BorderLayout.SOUTH);
        return card;
    }

    private void toggleProceduralFields() {
        SimulationConfig.ScenarioSource src = (SimulationConfig.ScenarioSource) scenarioSourceBox.getSelectedItem();
        boolean proc = (src == SimulationConfig.ScenarioSource.PROCEDURAL);
        widthSpinner.setEnabled(proc);
        heightSpinner.setEnabled(proc);
        shelfDensitySlider.setEnabled(proc);
        inboundDocksSpinner.setEnabled(proc);
        outboundDocksSpinner.setEnabled(proc);
        chargersSpinner.setEnabled(proc);
    }

    private void clampMixSliders(boolean editedFast) {
        if (syncing) return;
        syncing = true;
        try {
            int fast = fastPctSlider.getValue();
            int heavy = heavyPctSlider.getValue();
            if (fast + heavy > 100) {
                if (editedFast) {
                    heavy = 100 - fast;
                    heavyPctSlider.setValue(heavy);
                } else {
                    fast = 100 - heavy;
                    fastPctSlider.setValue(fast);
                }
            }
            fastPctLabel.setText("Fast Robots (2× speed): " + fast + "%");
            heavyPctLabel.setText("Heavy Carriers (>20kg): " + heavy + "%");
            updateStandardPercentLabel();
        } finally {
            syncing = false;
        }
    }

    private void updateStandardPercentLabel() {
        int std = Math.max(0, 100 - fastPctSlider.getValue() - heavyPctSlider.getValue());
        standardPctLabel.setText(std + "% Standard Robots");
    }

    private void pushRuntimePolicies() {
        if (syncing || controller == null) return;
        SimulationConfig cfg = controller.getConfig();
        cfg.setPathfindingMode((SimulationConfig.PathfindingMode) pathfindingBox.getSelectedItem());
        cfg.setAssignmentMode((SimulationConfig.AssignmentMode) assignmentBox.getSelectedItem());
        cfg.setOrderPriorityMode((SimulationConfig.OrderPriorityMode) priorityBox.getSelectedItem());
        cfg.setCollisionMode((SimulationConfig.CollisionMode) collisionBox.getSelectedItem());

        cfg.setLowBatteryThreshold(lowBattSlider.getValue());
        cfg.setOpportunisticChargeThreshold(oppBattSlider.getValue());

        double mult = switch (drainMultBox.getSelectedIndex()) {
            case 0 -> 0.5;
            case 2 -> 1.5;
            case 3 -> 2.5;
            default -> 1.0;
        };
        cfg.setBatteryDrainMultiplier(mult);

        int rate = switch (arrivalRateBox.getSelectedIndex()) {
            case 1 -> 3;
            case 2 -> 8;
            case 3 -> 12;
            case 4 -> 25;
            default -> 0;
        };
        cfg.setContinuousOrdersPer100Ticks(rate);

        controller.applyRuntimePolicies();
        onLivePolicyChanged.run();
    }

    private void applyFullRebuild() {
        if (controller == null) return;
        SimulationConfig cfg = controller.getConfig();
        cfg.setScenarioSource((SimulationConfig.ScenarioSource) scenarioSourceBox.getSelectedItem());
        cfg.setGridWidth((Integer) widthSpinner.getValue());
        cfg.setGridHeight((Integer) heightSpinner.getValue());
        cfg.setShelfDensityPercent(shelfDensitySlider.getValue());
        cfg.setInboundDockCount((Integer) inboundDocksSpinner.getValue());
        cfg.setOutboundDockCount((Integer) outboundDocksSpinner.getValue());
        cfg.setChargerCount((Integer) chargersSpinner.getValue());
        cfg.setDockCapacity((Integer) dockCapacitySpinner.getValue());

        cfg.setFleetSize((Integer) fleetSizeSpinner.getValue());
        cfg.setFastRobotPercent(fastPctSlider.getValue());
        cfg.setHeavyRobotPercent(heavyPctSlider.getValue());

        cfg.setInitialOrderCount((Integer) initialOrdersSpinner.getValue());
        cfg.setOrderProfile((String) orderProfileBox.getSelectedItem());

        pushRuntimePolicies();
        onRebuildSimulation.run();
    }

    public void openLoadScenarioDialog() {
        JFileChooser chooser = new JFileChooser(new File("."));
        chooser.setDialogTitle("Load Warehouse Scenario JSON");
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            File file = chooser.getSelectedFile();
            SimulationConfig cfg = controller.getConfig();
            cfg.setCustomScenarioFile(file);
            cfg.setScenarioSource(SimulationConfig.ScenarioSource.CUSTOM_FILE);
            syncFromConfig();
            onRebuildSimulation.run();
        }
    }

    public void openSaveScenarioDialog() {
        JFileChooser chooser = new JFileChooser(new File("."));
        chooser.setDialogTitle("Save Current Warehouse Layout & Fleet to JSON");
        chooser.setSelectedFile(new File("custom_warehouse_scenario.json"));
        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            File file = chooser.getSelectedFile();
            try {
                ScenarioWriter.saveScenario(controller.getGrid(), controller.getRobots(), file.getAbsolutePath());
                JOptionPane.showMessageDialog(this,
                        "Saved warehouse scenario to:\n" + file.getAbsolutePath(),
                        "Scenario Saved", JOptionPane.INFORMATION_MESSAGE);
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this,
                        "Failed to save scenario:\n" + ex.getMessage(),
                        "Save Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    public void openExportCsvDialog() {
        JFileChooser chooser = new JFileChooser(new File("."));
        chooser.setDialogTitle("Export Simulation Event Log to CSV");
        chooser.setSelectedFile(new File("warehouse_metrics.csv"));
        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            File file = chooser.getSelectedFile();
            try {
                controller.getMetricsCollector().dumpToCSV(file.getAbsolutePath());
                JOptionPane.showMessageDialog(this,
                        "Exported " + controller.getMetricsCollector().getHistory().size()
                                + " events to:\n" + file.getAbsolutePath(),
                        "CSV Exported", JOptionPane.INFORMATION_MESSAGE);
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this,
                        "Failed to export CSV:\n" + ex.getMessage(),
                        "Export Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private JPanel createStudioCard(String titleText, String helperText) {
        JPanel card = new JPanel(new BorderLayout(10, 10));
        card.setBackground(DarkTheme.BG_CARD);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(DarkTheme.GRID_LINE, 1),
                BorderFactory.createEmptyBorder(14, 16, 14, 16)
        ));
        JPanel top = new JPanel(new BorderLayout(0, 2));
        top.setOpaque(false);
        JLabel hdr = new JLabel(titleText);
        hdr.setFont(DarkTheme.FONT_SECTION);
        hdr.setForeground(DarkTheme.TEXT_HEADER);
        JLabel sub = new JLabel(helperText);
        sub.setFont(DarkTheme.FONT_SMALL);
        sub.setForeground(DarkTheme.TEXT_MUTED);
        top.add(hdr, BorderLayout.NORTH);
        top.add(sub, BorderLayout.SOUTH);
        card.add(top, BorderLayout.NORTH);
        return card;
    }

    private void addFormRow(JPanel parent, String labelText, JComponent field) {
        JLabel lbl = new JLabel(labelText);
        lbl.setFont(DarkTheme.FONT_VALUE);
        lbl.setForeground(DarkTheme.TEXT_HEADER);
        field.setFont(DarkTheme.FONT_VALUE);
        parent.add(lbl);
        parent.add(field);
    }

    private JButton createButton(String label, Color bg) {
        JButton btn = new JButton(label);
        btn.setBackground(bg);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setFont(DarkTheme.FONT_LABEL);
        btn.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        btn.setOpaque(true);
        btn.setBorderPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }
}
