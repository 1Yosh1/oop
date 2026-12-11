package com.warehouse.ui;

import com.warehouse.model.Order;
import com.warehouse.model.Robot;
import com.warehouse.model.RobotState;
import com.warehouse.simulation.SimulationConfig;

import javax.swing.*;
import java.awt.*;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Ergonomic Right Control Dock keeping all common simulation presets, live fleet scaling,
 * hot-swappable strategies, map paint brushes, and robot inspection right beside the 2D floor.
 */
public class SidebarPanel extends JPanel {
    // Robot Inspector labels
    private JLabel selIdVal;
    private JLabel selTypeVal;
    private JLabel selStateVal;
    private JLabel selOrderVal;
    private JLabel selDestVal;
    private JLabel selBatteryVal;
    private JLabel selDrainVal;
    private JProgressBar selBatteryBar;

    // Preserved & enhanced controls
    private final JButton startButton = new JButton("Run");
    private final JButton pauseButton = new JButton("Pause");
    private final JButton resumeButton = new JButton("Resume");
    private JSlider speedSlider;
    private JLabel speedLabel;
    private JToggleButton heatmapToggle;
    private JToggleButton continuousStreamToggle;
    private JButton regenerateButton;
    private JButton injectOrdersButton;

    // Live fleet controls (no accidental simulation wipe!)
    private JLabel liveFleetCountLabel;
    private JButton addFastBtn;
    private JButton addHeavyBtn;
    private JButton addStdBtn;
    private JButton removeRobotBtn;
    private final JSpinner robotSpinner = new JSpinner(new SpinnerNumberModel(25, 1, 120, 5));
    private final JComboBox<String> orderPresetBox = new JComboBox<>(new String[]{"200 Mixed", "100 High-Priority", "150 Heavy", "500 Stress"});

    // Scenario 1-click presets
    private JButton presetBalancedBtn;
    private JButton presetCompactBtn;
    private JButton presetRushBtn;
    private JButton presetHeavyBtn;

    // Live hot-swap strategy dropdowns
    private JComboBox<SimulationConfig.PathfindingMode> quickPathfinderBox;
    private JComboBox<SimulationConfig.AssignmentMode> quickAssignerBox;
    private JComboBox<SimulationConfig.OrderPriorityMode> quickPriorityBox;

    // Map Builder sub-tab controls
    private final JComboBox<WarehousePanel.EditTool> brushToolBox = new JComboBox<>(WarehousePanel.EditTool.values());
    private final Map<WarehousePanel.EditTool, JToggleButton> brushButtons = new EnumMap<>(WarehousePanel.EditTool.class);
    private Consumer<WarehousePanel.EditTool> brushSelectionCallback;
    private JComboBox<String> customMapSizeBox;
    private JSlider customDensitySlider;
    private JButton generateCustomMapBtn;
    private JButton quickSaveJsonBtn;
    private JButton quickLoadJsonBtn;
    private JButton quickExportCsvBtn;

    public SidebarPanel() {
        setLayout(new BorderLayout(0, 8));
        setBackground(DarkTheme.BG_PANEL);
        setPreferredSize(new Dimension(340, 0));
        setMinimumSize(new Dimension(320, 0));
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 1, 0, 0, DarkTheme.GRID_LINE),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)
        ));

        // Top Sub-Tabs: "Live Controls" & "Map Builder" (never hides the 2D Warehouse Floor!)
        JTabbedPane dockTabs = new JTabbedPane();
        dockTabs.setFont(DarkTheme.FONT_LABEL);
        dockTabs.setBackground(DarkTheme.BG_PANEL);
        dockTabs.setForeground(DarkTheme.TEXT_HEADER);

        dockTabs.addTab("Live Controls", buildLiveControlsTab());
        dockTabs.addTab("Map Builder", buildMapBuilderTab());

        add(dockTabs, BorderLayout.CENTER);
        add(buildInspectorAndLegendFooter(), BorderLayout.SOUTH);
    }

    private JComponent buildLiveControlsTab() {
        JPanel page = new ViewportTrackingPanel();
        page.setLayout(new BoxLayout(page, BoxLayout.Y_AXIS));
        page.setBackground(DarkTheme.BG_PANEL);
        page.setBorder(BorderFactory.createEmptyBorder(6, 2, 6, 4));

        // 1. One-Click Scenario Presets
        JPanel presetCard = createCard("Quick Scenario Presets");
        JPanel presetGrid = new JPanel(new GridLayout(2, 2, 6, 6));
        presetGrid.setOpaque(false);
        presetGrid.setAlignmentX(Component.LEFT_ALIGNMENT);

        presetBalancedBtn = createButton("Balanced (25)", DarkTheme.ACCENT_BLUE);
        presetBalancedBtn.setToolTipText("70x60 warehouse, 25 mixed robots, 200 orders (drains cleanly to 0)");
        presetCompactBtn = createButton("Compact Demo", DarkTheme.ACCENT_TEAL);
        presetCompactBtn.setToolTipText("Easy-to-follow 40x30 custom floor, 14 robots, 60 orders");
        presetRushBtn = createButton("Live Rush Stream", DarkTheme.ACCENT_AMBER);
        presetRushBtn.setToolTipText("35 robots with Continuous Order Stream ON");
        presetHeavyBtn = createButton("Heavy Freight", DarkTheme.BG_BUTTON);
        presetHeavyBtn.setToolTipText("Heavy 25-50kg loads with 50% HeavyCarrier specialists");

        presetGrid.add(presetBalancedBtn);
        presetGrid.add(presetCompactBtn);
        presetGrid.add(presetRushBtn);
        presetGrid.add(presetHeavyBtn);
        presetCard.add(presetGrid);
        page.add(presetCard);
        page.add(Box.createVerticalStrut(8));

        // 2. Speed, Order Stream Mode & Overlays
        JPanel flowCard = createCard("Speed & Order Flow");

        JPanel speedRow = new JPanel(new BorderLayout(8, 0));
        speedRow.setOpaque(false);
        speedRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        speedLabel = new JLabel("Speed: 12×");
        speedLabel.setFont(DarkTheme.FONT_LABEL);
        speedLabel.setForeground(DarkTheme.TEXT_HEADER);
        speedSlider = new JSlider(1, 50, 12);
        speedSlider.setOpaque(false);
        speedSlider.addChangeListener(e -> speedLabel.setText("Speed: " + speedSlider.getValue() + "×"));
        speedRow.add(speedLabel, BorderLayout.WEST);
        speedRow.add(speedSlider, BorderLayout.CENTER);
        flowCard.add(speedRow);
        flowCard.add(Box.createVerticalStrut(6));

        JPanel orderBtnRow = new JPanel(new GridLayout(1, 2, 6, 0));
        orderBtnRow.setOpaque(false);
        orderBtnRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        continuousStreamToggle = createToggle("Continuous Stream: OFF", DarkTheme.BG_BUTTON);
        continuousStreamToggle.setToolTipText("OFF = finite batch drains to 0 • ON = new orders arrive continuously");

        injectOrdersButton = createButton("+20 Orders Now", DarkTheme.ACCENT_GREEN);
        injectOrdersButton.setToolTipText("Add 20 fresh orders into the running warehouse immediately");

        orderBtnRow.add(continuousStreamToggle);
        orderBtnRow.add(injectOrdersButton);
        flowCard.add(orderBtnRow);
        flowCard.add(Box.createVerticalStrut(6));

        JPanel viewRow = new JPanel(new GridLayout(1, 2, 6, 0));
        viewRow.setOpaque(false);
        viewRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        heatmapToggle = createToggle("Traffic Heatmap", new Color(126, 68, 168));
        regenerateButton = createButton("Restart Scenario", DarkTheme.BG_BUTTON);
        viewRow.add(heatmapToggle);
        viewRow.add(regenerateButton);
        flowCard.add(viewRow);

        page.add(flowCard);
        page.add(Box.createVerticalStrut(8));

        // 3. Live Fleet Scaling (Zero Reset!)
        JPanel fleetCard = createCard("Live Fleet (Add / Remove Without Reset)");
        liveFleetCountLabel = new JLabel("Active Fleet: 25 robots");
        liveFleetCountLabel.setFont(DarkTheme.FONT_VALUE);
        liveFleetCountLabel.setForeground(DarkTheme.TEXT_ACCENT);
        liveFleetCountLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        fleetCard.add(liveFleetCountLabel);
        fleetCard.add(Box.createVerticalStrut(6));

        JPanel fleetBtns = new JPanel(new GridLayout(2, 2, 6, 6));
        fleetBtns.setOpaque(false);
        fleetBtns.setAlignmentX(Component.LEFT_ALIGNMENT);

        addFastBtn = createButton("+1 Fast Robot", DarkTheme.ACCENT_TEAL);
        addHeavyBtn = createButton("+1 Heavy Robot", DarkTheme.ACCENT_AMBER);
        addStdBtn = createButton("+1 Standard", DarkTheme.ACCENT_BLUE);
        removeRobotBtn = createButton("−1 Idle Robot", DarkTheme.ACCENT_RED);

        fleetBtns.add(addFastBtn);
        fleetBtns.add(addHeavyBtn);
        fleetBtns.add(addStdBtn);
        fleetBtns.add(removeRobotBtn);
        fleetCard.add(fleetBtns);
        page.add(fleetCard);
        page.add(Box.createVerticalStrut(8));

        // 4. Live Strategy Hot-Swapping
        JPanel stratCard = createCard("Live Algorithms (Applies Immediately)");
        JPanel stratForm = new JPanel(new GridLayout(3, 2, 6, 6));
        stratForm.setOpaque(false);
        stratForm.setAlignmentX(Component.LEFT_ALIGNMENT);

        quickPathfinderBox = new JComboBox<>(SimulationConfig.PathfindingMode.values());
        quickAssignerBox = new JComboBox<>(SimulationConfig.AssignmentMode.values());
        quickPriorityBox = new JComboBox<>(SimulationConfig.OrderPriorityMode.values());

        addLabeledField(stratForm, "Routing:", quickPathfinderBox);
        addLabeledField(stratForm, "Assigner:", quickAssignerBox);
        addLabeledField(stratForm, "Order Rule:", quickPriorityBox);
        stratCard.add(stratForm);
        page.add(stratCard);

        page.add(Box.createVerticalGlue());
        return wrapScroll(page);
    }

    private JComponent buildMapBuilderTab() {
        JPanel page = new ViewportTrackingPanel();
        page.setLayout(new BoxLayout(page, BoxLayout.Y_AXIS));
        page.setBackground(DarkTheme.BG_PANEL);
        page.setBorder(BorderFactory.createEmptyBorder(6, 2, 6, 4));

        // 1. Visual Click-to-Paint Palette
        JPanel brushCard = createCard("1. Click a Tool, Then Click/Drag on Floor");
        JPanel palette = new JPanel(new GridLayout(4, 2, 6, 6));
        palette.setOpaque(false);
        palette.setAlignmentX(Component.LEFT_ALIGNMENT);

        ButtonGroup group = new ButtonGroup();
        addBrushButton(palette, group, WarehousePanel.EditTool.INSPECT, "Inspect Robot", true);
        addBrushButton(palette, group, WarehousePanel.EditTool.ERASE_FLOOR, "Erase to Floor", false);
        addBrushButton(palette, group, WarehousePanel.EditTool.DRAW_SHELF, "Paint Shelf", false);
        addBrushButton(palette, group, WarehousePanel.EditTool.PLACE_CHARGER, "Place Charger ⚡", false);
        addBrushButton(palette, group, WarehousePanel.EditTool.PLACE_INBOUND, "Inbound Dock", false);
        addBrushButton(palette, group, WarehousePanel.EditTool.PLACE_OUTBOUND, "Outbound Dock", false);
        addBrushButton(palette, group, WarehousePanel.EditTool.SPAWN_FAST, "Drop Fast Robot", false);
        addBrushButton(palette, group, WarehousePanel.EditTool.SPAWN_HEAVY, "Drop Heavy Robot", false);

        brushCard.add(palette);
        page.add(brushCard);
        page.add(Box.createVerticalStrut(8));

        // 2. One-Click Custom Floor Generator
        JPanel genCard = createCard("2. Generate Custom Warehouse Size");
        JPanel genForm = new JPanel(new GridLayout(2, 2, 6, 6));
        genForm.setOpaque(false);
        genForm.setAlignmentX(Component.LEFT_ALIGNMENT);

        customMapSizeBox = new JComboBox<>(new String[]{
                "Compact 40×30",
                "Medium 55×45",
                "Standard 70×60",
                "Large 90×70"
        });
        customMapSizeBox.setSelectedIndex(2);

        JLabel densityLbl = new JLabel("Shelves: 45%");
        densityLbl.setFont(DarkTheme.FONT_SMALL);
        densityLbl.setForeground(DarkTheme.TEXT_HEADER);
        customDensitySlider = new JSlider(20, 70, 45);
        customDensitySlider.setOpaque(false);
        customDensitySlider.setPreferredSize(new Dimension(100, 22));
        customDensitySlider.addChangeListener(e -> densityLbl.setText("Shelves: " + customDensitySlider.getValue() + "%"));

        addLabeledField(genForm, "Floor Size:", customMapSizeBox);
        genForm.add(densityLbl);
        genForm.add(customDensitySlider);
        genCard.add(genForm);
        genCard.add(Box.createVerticalStrut(6));

        generateCustomMapBtn = createButton("Generate New Custom Floor", DarkTheme.ACCENT_GREEN);
        generateCustomMapBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        generateCustomMapBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        genCard.add(generateCustomMapBtn);
        page.add(genCard);
        page.add(Box.createVerticalStrut(8));

        // 3. Save / Load / Export Files
        JPanel ioCard = createCard("3. Save, Load & Export Data");
        JPanel ioBtns = new JPanel(new GridLayout(1, 3, 4, 0));
        ioBtns.setOpaque(false);
        ioBtns.setAlignmentX(Component.LEFT_ALIGNMENT);

        quickLoadJsonBtn = createButton("Load", DarkTheme.ACCENT_BLUE);
        quickLoadJsonBtn.setToolTipText("Load scenario JSON from disk");
        quickSaveJsonBtn = createButton("Save", DarkTheme.BG_BUTTON);
        quickSaveJsonBtn.setToolTipText("Save current floor & fleet to JSON");
        quickExportCsvBtn = createButton("CSV", new Color(126, 68, 168));
        quickExportCsvBtn.setToolTipText("Export event log metrics to CSV");

        ioBtns.add(quickLoadJsonBtn);
        ioBtns.add(quickSaveJsonBtn);
        ioBtns.add(quickExportCsvBtn);
        ioCard.add(ioBtns);
        page.add(ioCard);

        page.add(Box.createVerticalGlue());
        return wrapScroll(page);
    }

    private JPanel buildInspectorAndLegendFooter() {
        JPanel footer = new JPanel();
        footer.setLayout(new BoxLayout(footer, BoxLayout.Y_AXIS));
        footer.setBackground(DarkTheme.BG_PANEL);

        JPanel inspectorCard = createCard("Robot Inspector (Click Any Robot on Map)");
        selIdVal = addRow(inspectorCard, "Robot:", "Click a robot on floor", DarkTheme.TEXT_HEADER);
        selTypeVal = addRow(inspectorCard, "Class:", "-", DarkTheme.TEXT_ACCENT);
        selStateVal = addRow(inspectorCard, "Status:", "-", DarkTheme.TEXT_HEADER);
        selOrderVal = addRow(inspectorCard, "Mission:", "-", DarkTheme.TEXT_HEADER);
        selDestVal = addRow(inspectorCard, "Destination:", "-", DarkTheme.TEXT_HEADER);
        selBatteryVal = addRow(inspectorCard, "Battery:", "-", DarkTheme.TEXT_HEADER);

        selBatteryBar = new JProgressBar(0, 100);
        selBatteryBar.setValue(100);
        selBatteryBar.setStringPainted(true);
        selBatteryBar.setFont(DarkTheme.FONT_TINY);
        selBatteryBar.setForeground(DarkTheme.ACCENT_GREEN);
        selBatteryBar.setBackground(new Color(22, 25, 32));
        selBatteryBar.setAlignmentX(Component.LEFT_ALIGNMENT);
        selBatteryBar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 13));
        inspectorCard.add(Box.createVerticalStrut(3));
        inspectorCard.add(selBatteryBar);
        inspectorCard.add(Box.createVerticalStrut(3));

        selDrainVal = addRow(inspectorCard, "Power Rate:", "-", DarkTheme.TEXT_MUTED);

        // Compact 2-column visual color key right beneath inspector
        inspectorCard.add(Box.createVerticalStrut(5));
        JPanel miniLegend = new JPanel(new GridLayout(2, 2, 6, 3));
        miniLegend.setOpaque(false);
        miniLegend.setAlignmentX(Component.LEFT_ALIGNMENT);
        miniLegend.add(makeSwatchLabel(DarkTheme.ROBOT_EN_ROUTE, "Fetching (Cyan=Fast)"));
        miniLegend.add(makeSwatchLabel(DarkTheme.ROBOT_CARRY, "Carrying (Gold=Heavy)"));
        miniLegend.add(makeSwatchLabel(DarkTheme.ROBOT_CHARGING, "Charging ⚡"));
        miniLegend.add(makeSwatchLabel(new Color(243, 156, 18), "Stocked Shelf"));
        inspectorCard.add(miniLegend);

        footer.add(inspectorCard);
        return footer;
    }

    private JPanel makeSwatchLabel(Color c, String text) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        p.setOpaque(false);
        JPanel box = new JPanel();
        box.setPreferredSize(new Dimension(9, 9));
        box.setBackground(c);
        JLabel l = new JLabel(text);
        l.setFont(DarkTheme.FONT_TINY);
        l.setForeground(DarkTheme.TEXT_MUTED);
        p.add(box);
        p.add(l);
        return p;
    }

    private void addBrushButton(JPanel parent, ButtonGroup group, WarehousePanel.EditTool tool, String label, boolean selected) {
        JToggleButton btn = new JToggleButton(label, selected);
        btn.setFont(DarkTheme.FONT_SMALL);
        btn.setFocusPainted(false);
        btn.setOpaque(true);
        btn.setBorderPainted(false);
        btn.setBorder(BorderFactory.createEmptyBorder(7, 8, 7, 8));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        styleBrushToggle(btn, selected);

        btn.addActionListener(e -> {
            selectBrushTool(tool, true);
        });

        group.add(btn);
        brushButtons.put(tool, btn);
        parent.add(btn);
    }

    public void selectBrushTool(WarehousePanel.EditTool tool, boolean notifyCallback) {
        for (Map.Entry<WarehousePanel.EditTool, JToggleButton> entry : brushButtons.entrySet()) {
            boolean active = (entry.getKey() == tool);
            entry.getValue().setSelected(active);
            styleBrushToggle(entry.getValue(), active);
        }
        brushToolBox.setSelectedItem(tool);
        if (notifyCallback && brushSelectionCallback != null) {
            brushSelectionCallback.accept(tool);
        }
    }

    private void styleBrushToggle(JToggleButton btn, boolean active) {
        btn.setBackground(active ? DarkTheme.ACCENT_TEAL : DarkTheme.BG_BUTTON);
        btn.setForeground(Color.WHITE);
    }

    public void setBrushSelectionCallback(Consumer<WarehousePanel.EditTool> cb) {
        this.brushSelectionCallback = cb;
    }

    public void updateStreamToggleUI(boolean streamOn) {
        continuousStreamToggle.setSelected(streamOn);
        continuousStreamToggle.setText(streamOn ? "Stream: ON" : "Stream: OFF");
        continuousStreamToggle.setBackground(streamOn ? DarkTheme.ACCENT_TEAL : DarkTheme.BG_BUTTON);
    }

    public void updateLiveFleetCount(int totalRobots) {
        liveFleetCountLabel.setText("Current Fleet: " + totalRobots + " robots");
    }

    private JScrollPane wrapScroll(JPanel content) {
        JScrollPane sp = new JScrollPane(content);
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        sp.getViewport().setBackground(DarkTheme.BG_PANEL);
        return sp;
    }

    private JPanel createCard(String title) {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(DarkTheme.BG_CARD);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(DarkTheme.GRID_LINE, 1),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)
        ));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel hdr = new JLabel(title);
        hdr.setFont(DarkTheme.FONT_LABEL);
        hdr.setForeground(DarkTheme.TEXT_HEADER);
        hdr.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(hdr);
        card.add(Box.createVerticalStrut(6));
        return card;
    }

    private void addLabeledField(JPanel parent, String label, JComponent comp) {
        JLabel l = new JLabel(label);
        l.setFont(DarkTheme.FONT_SMALL);
        l.setForeground(DarkTheme.TEXT_MUTED);
        comp.setFont(DarkTheme.FONT_SMALL);
        comp.setPreferredSize(new Dimension(110, 26));
        comp.setMinimumSize(new Dimension(80, 24));
        parent.add(l);
        parent.add(comp);
    }

    /**
     * Scrollable panel that strictly tracks JScrollPane viewport width so child cards
     * and buttons never clip horizontally on the right edge.
     */
    private static class ViewportTrackingPanel extends JPanel implements Scrollable {
        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) { return 16; }
        @Override public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) { return 64; }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
    }

    private JButton createButton(String text, Color bg) {
        JButton btn = new JButton(text);
        btn.setBackground(bg);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setFont(DarkTheme.FONT_SMALL);
        btn.setBorder(BorderFactory.createEmptyBorder(7, 8, 7, 8));
        btn.setOpaque(true);
        btn.setBorderPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }

    private JToggleButton createToggle(String text, Color bg) {
        JToggleButton btn = new JToggleButton(text);
        btn.setBackground(bg);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setFont(DarkTheme.FONT_SMALL);
        btn.setBorder(BorderFactory.createEmptyBorder(7, 8, 7, 8));
        btn.setOpaque(true);
        btn.setBorderPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }

    private JLabel addRow(JPanel parent, String label, String value, Color valColor) {
        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 17));

        JLabel l = new JLabel(label);
        l.setFont(DarkTheme.FONT_SMALL);
        l.setForeground(DarkTheme.TEXT_MUTED);

        JLabel v = new JLabel(value);
        v.setFont(DarkTheme.FONT_SMALL);
        v.setForeground(valColor);

        row.add(l, BorderLayout.WEST);
        row.add(v, BorderLayout.EAST);
        parent.add(row);
        parent.add(Box.createVerticalStrut(2));
        return v;
    }

    public void updateTelemetry(long ticks, int activeRobots, int totalRobots, double avgBattery, double ordersPerSec, int throughput) {
        updateLiveFleetCount(totalRobots);
    }

    public void updateSelection(Robot r, Order o) {
        if (r == null) {
            selIdVal.setText("Click a robot on floor");
            selTypeVal.setText("-");
            selStateVal.setText("-");
            selStateVal.setForeground(DarkTheme.TEXT_HEADER);
            selOrderVal.setText("-");
            selDestVal.setText("-");
            selBatteryVal.setText("-");
            selBatteryBar.setValue(0);
            selBatteryBar.setString("0%");
            selDrainVal.setText("-");
            return;
        }

        selIdVal.setText(r.getId() + "  @ (" + r.getX() + ", " + r.getY() + ")");
        selTypeVal.setText(r.getTypeLabel() + " (" + r.getMaxStepsPerTick() + " tile/tick)");
        RobotState state = r.getState();
        selStateVal.setText(state.name());

        switch (state) {
            case CARRYING, STOWING, SHIPPING -> selStateVal.setForeground(DarkTheme.ROBOT_CARRY);
            case CHARGING -> selStateVal.setForeground(DarkTheme.ROBOT_CHARGING);
            case STUCK -> selStateVal.setForeground(DarkTheme.ROBOT_STUCK);
            case RECEIVING, PICKING -> selStateVal.setForeground(DarkTheme.ROBOT_EN_ROUTE);
            default -> selStateVal.setForeground(DarkTheme.ROBOT_IDLE);
        }

        if (o != null) {
            String typeStr = (o.getType() == Order.Type.INBOUND) ? "Inbound" : "Outbound";
            double kg = o.getPackage() != null ? o.getPackage().getWeight() : 0.0;
            String pri = o.getPackage() != null ? o.getPackage().getPriority().name() : "NORMAL";
            selOrderVal.setText(String.format("%s (%s, %.0fkg, %s)", o.getId(), typeStr, kg, pri));
        } else {
            selOrderVal.setText("Standby / Staging");
        }

        if (r.getTarget() != null) {
            selDestVal.setText("(" + r.getTarget().x + ", " + r.getTarget().y + ")");
        } else if (!r.getPath().isEmpty()) {
            Point last = r.getPath().get(r.getPath().size() - 1);
            selDestVal.setText("(" + last.x + ", " + last.y + ")");
        } else {
            selDestVal.setText("None");
        }

        double batt = r.getBatteryLevel();
        selBatteryVal.setText(String.format("%.1f%%", batt));
        selBatteryBar.setValue((int) Math.round(batt));
        selBatteryBar.setString(String.format("%.1f%%", batt));
        selBatteryBar.setForeground(batt > 20.0 ? DarkTheme.ACCENT_GREEN : DarkTheme.ACCENT_RED);

        if (state == RobotState.CHARGING) {
            selDrainVal.setText(String.format("+%.2f%% / tick (Charging)", r.getChargeRatePerTick()));
            selDrainVal.setForeground(DarkTheme.ACCENT_GREEN);
        } else {
            double drain = r.getCurrentDrainPerTick();
            if (drain > 0.0) {
                selDrainVal.setText(String.format("−%.3f%% / tick (%s)", drain, r.hasLoad() ? "Loaded" : "Moving"));
                selDrainVal.setForeground(r.hasLoad() ? DarkTheme.ACCENT_RED : DarkTheme.TEXT_HEADER);
            } else {
                selDrainVal.setText("0.000% / tick (Standby)");
                selDrainVal.setForeground(DarkTheme.TEXT_MUTED);
            }
        }
    }

    public void setPlaybackState(boolean isRunning, boolean isPaused) {
        startButton.setEnabled(!isRunning || isPaused);
        pauseButton.setEnabled(isRunning && !isPaused);
        resumeButton.setEnabled(isRunning && isPaused);
    }

    // Legacy & new getters
    public JButton getStartButton() { return startButton; }
    public JButton getPauseButton() { return pauseButton; }
    public JButton getResumeButton() { return resumeButton; }
    public JSlider getSpeedSlider() { return speedSlider; }
    public JToggleButton getHeatmapToggle() { return heatmapToggle; }
    public JToggleButton getContinuousStreamToggle() { return continuousStreamToggle; }
    public JButton getRegenerateButton() { return regenerateButton; }
    public JButton getInjectOrdersButton() { return injectOrdersButton; }
    public JSpinner getRobotSpinner() { return robotSpinner; }
    public JComboBox<String> getOrderPresetBox() { return orderPresetBox; }
    public JComboBox<SimulationConfig.PathfindingMode> getQuickPathfinderBox() { return quickPathfinderBox; }
    public JComboBox<SimulationConfig.AssignmentMode> getQuickAssignerBox() { return quickAssignerBox; }
    public JComboBox<SimulationConfig.OrderPriorityMode> getQuickPriorityBox() { return quickPriorityBox; }
    public JComboBox<WarehousePanel.EditTool> getBrushToolBox() { return brushToolBox; }
    public JButton getAddFastBtn() { return addFastBtn; }
    public JButton getAddHeavyBtn() { return addHeavyBtn; }
    public JButton getAddStdBtn() { return addStdBtn; }
    public JButton getRemoveRobotBtn() { return removeRobotBtn; }
    public JButton getPresetBalancedBtn() { return presetBalancedBtn; }
    public JButton getPresetCompactBtn() { return presetCompactBtn; }
    public JButton getPresetRushBtn() { return presetRushBtn; }
    public JButton getPresetHeavyBtn() { return presetHeavyBtn; }
    public JComboBox<String> getCustomMapSizeBox() { return customMapSizeBox; }
    public JSlider getCustomDensitySlider() { return customDensitySlider; }
    public JButton getGenerateCustomMapBtn() { return generateCustomMapBtn; }
    public JButton getQuickSaveJsonBtn() { return quickSaveJsonBtn; }
    public JButton getQuickLoadJsonBtn() { return quickLoadJsonBtn; }
    public JButton getQuickExportCsvBtn() { return quickExportCsvBtn; }
    public int getRobotCount() { return (Integer) robotSpinner.getValue(); }
    public String getOrderPreset() { return (String) orderPresetBox.getSelectedItem(); }
}
