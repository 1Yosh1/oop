package com.warehouse.simulation;

import com.warehouse.model.Order;
import java.io.File;
import java.util.Comparator;

/**
 * Central customizable configuration model for the autonomous warehouse simulation.
 * Supports both structural layout generation parameters and hot-swappable runtime policies.
 */
public class SimulationConfig {

    public enum ScenarioSource {
        MEGA_WAREHOUSE("Mega Warehouse (70x60)"),
        BASIC_LAYOUT("Compact Basic Layout"),
        PROCEDURAL("Custom Procedural Layout"),
        CUSTOM_FILE("Loaded JSON File");

        private final String label;
        ScenarioSource(String label) { this.label = label; }
        @Override public String toString() { return label; }
    }

    public enum PathfindingMode {
        HIGHWAY_ASTAR("Highway One-Way A*"),
        PURE_ASTAR("Bidirectional A*"),
        GREEDY_BEST_FIRST("Greedy Best-First");

        private final String label;
        PathfindingMode(String label) { this.label = label; }
        @Override public String toString() { return label; }
    }

    public enum AssignmentMode {
        BATTERY_SPECIALIST("Battery & Specialist Auction"),
        NEAREST_GREEDY("Nearest Robot (Greedy)"),
        ROUND_ROBIN("Round-Robin Fair");

        private final String label;
        AssignmentMode(String label) { this.label = label; }
        @Override public String toString() { return label; }
    }

    public enum OrderPriorityMode {
        PRIORITY_FIRST("Priority > Lighter > FIFO"),
        FIFO("FIFO (Arrival Order)"),
        HEAVIEST_FIRST("Heaviest Payload First"),
        LIGHTEST_FIRST("Lightest Payload First");

        private final String label;
        OrderPriorityMode(String label) { this.label = label; }
        @Override public String toString() { return label; }
    }

    public enum CollisionMode {
        SMART_EVASION("Pipelined + Evasive Reroute"),
        STRICT_WAIT("Conservative Wait (No Teleport)");

        private final String label;
        CollisionMode(String label) { this.label = label; }
        @Override public String toString() { return label; }
    }

    // --- Layout & Scenario Parameters ---
    private ScenarioSource scenarioSource = ScenarioSource.MEGA_WAREHOUSE;
    private File customScenarioFile = null;
    private int gridWidth = 70;
    private int gridHeight = 60;
    private int shelfDensityPercent = 45;
    private int inboundDockCount = 10;
    private int outboundDockCount = 10;
    private int chargerCount = 25;
    private int dockCapacity = 2;

    // --- Fleet Parameters ---
    private int fleetSize = 20;
    private int fastRobotPercent = 25;
    private int heavyRobotPercent = 20;
    private boolean staggerInitialBattery = false;

    // --- Order & Arrival Parameters ---
    private String orderProfile = "MIXED";
    private int initialOrderCount = 200;
    private int continuousOrdersPer100Ticks = 0; // 0 = batch only

    // --- Runtime Hot-Swappable Policies ---
    private PathfindingMode pathfindingMode = PathfindingMode.HIGHWAY_ASTAR;
    private AssignmentMode assignmentMode = AssignmentMode.BATTERY_SPECIALIST;
    private OrderPriorityMode orderPriorityMode = OrderPriorityMode.PRIORITY_FIRST;
    private CollisionMode collisionMode = CollisionMode.SMART_EVASION;

    // --- Energy & Charging Thresholds ---
    private double lowBatteryThreshold = 35.0;
    private double opportunisticChargeThreshold = 70.0;
    private double criticalBatteryLockout = 18.0;
    private double batteryDrainMultiplier = 1.0;

    public Comparator<Order> buildOrderComparator() {
        return switch (orderPriorityMode) {
            case FIFO -> Comparator.comparing(Order::getId);
            case HEAVIEST_FIRST -> (a, b) -> {
                int cmp = Double.compare(b.getPackage().getWeight(), a.getPackage().getWeight());
                return cmp != 0 ? cmp : a.compareTo(b);
            };
            case LIGHTEST_FIRST -> (a, b) -> {
                int cmp = Double.compare(a.getPackage().getWeight(), b.getPackage().getWeight());
                return cmp != 0 ? cmp : a.compareTo(b);
            };
            case PRIORITY_FIRST -> Order::compareTo;
        };
    }

    // --- Getters & Setters ---
    public ScenarioSource getScenarioSource() { return scenarioSource; }
    public void setScenarioSource(ScenarioSource scenarioSource) { this.scenarioSource = scenarioSource; }

    public File getCustomScenarioFile() { return customScenarioFile; }
    public void setCustomScenarioFile(File customScenarioFile) { this.customScenarioFile = customScenarioFile; }

    public int getGridWidth() { return gridWidth; }
    public void setGridWidth(int gridWidth) { this.gridWidth = Math.max(20, Math.min(120, gridWidth)); }

    public int getGridHeight() { return gridHeight; }
    public void setGridHeight(int gridHeight) { this.gridHeight = Math.max(20, Math.min(100, gridHeight)); }

    public int getShelfDensityPercent() { return shelfDensityPercent; }
    public void setShelfDensityPercent(int shelfDensityPercent) {
        this.shelfDensityPercent = Math.max(10, Math.min(75, shelfDensityPercent));
    }

    public int getInboundDockCount() { return inboundDockCount; }
    public void setInboundDockCount(int inboundDockCount) {
        this.inboundDockCount = Math.max(1, Math.min(20, inboundDockCount));
    }

    public int getOutboundDockCount() { return outboundDockCount; }
    public void setOutboundDockCount(int outboundDockCount) {
        this.outboundDockCount = Math.max(1, Math.min(20, outboundDockCount));
    }

    public int getChargerCount() { return chargerCount; }
    public void setChargerCount(int chargerCount) {
        this.chargerCount = Math.max(1, Math.min(40, chargerCount));
    }

    public int getDockCapacity() { return dockCapacity; }
    public void setDockCapacity(int dockCapacity) {
        this.dockCapacity = Math.max(1, Math.min(10, dockCapacity));
    }

    public int getFleetSize() { return fleetSize; }
    public void setFleetSize(int fleetSize) { this.fleetSize = Math.max(1, Math.min(120, fleetSize)); }

    public int getFastRobotPercent() { return fastRobotPercent; }
    public void setFastRobotPercent(int fastRobotPercent) {
        this.fastRobotPercent = Math.max(0, Math.min(100, fastRobotPercent));
    }

    public int getHeavyRobotPercent() { return heavyRobotPercent; }
    public void setHeavyRobotPercent(int heavyRobotPercent) {
        this.heavyRobotPercent = Math.max(0, Math.min(100, heavyRobotPercent));
    }

    public boolean isStaggerInitialBattery() { return staggerInitialBattery; }
    public void setStaggerInitialBattery(boolean staggerInitialBattery) {
        this.staggerInitialBattery = staggerInitialBattery;
    }

    public String getOrderProfile() { return orderProfile; }
    public void setOrderProfile(String orderProfile) { this.orderProfile = orderProfile; }

    public int getInitialOrderCount() { return initialOrderCount; }
    public void setInitialOrderCount(int initialOrderCount) {
        this.initialOrderCount = Math.max(0, Math.min(2000, initialOrderCount));
    }

    public int getContinuousOrdersPer100Ticks() { return continuousOrdersPer100Ticks; }
    public void setContinuousOrdersPer100Ticks(int rate) {
        this.continuousOrdersPer100Ticks = Math.max(0, Math.min(50, rate));
    }

    public PathfindingMode getPathfindingMode() { return pathfindingMode; }
    public void setPathfindingMode(PathfindingMode pathfindingMode) { this.pathfindingMode = pathfindingMode; }

    public AssignmentMode getAssignmentMode() { return assignmentMode; }
    public void setAssignmentMode(AssignmentMode assignmentMode) { this.assignmentMode = assignmentMode; }

    public OrderPriorityMode getOrderPriorityMode() { return orderPriorityMode; }
    public void setOrderPriorityMode(OrderPriorityMode orderPriorityMode) { this.orderPriorityMode = orderPriorityMode; }

    public CollisionMode getCollisionMode() { return collisionMode; }
    public void setCollisionMode(CollisionMode collisionMode) { this.collisionMode = collisionMode; }

    public double getLowBatteryThreshold() { return lowBatteryThreshold; }
    public void setLowBatteryThreshold(double lowBatteryThreshold) {
        this.lowBatteryThreshold = Math.max(10.0, Math.min(80.0, lowBatteryThreshold));
    }

    public double getOpportunisticChargeThreshold() { return opportunisticChargeThreshold; }
    public void setOpportunisticChargeThreshold(double opportunisticChargeThreshold) {
        this.opportunisticChargeThreshold = Math.max(20.0, Math.min(95.0, opportunisticChargeThreshold));
    }

    public double getCriticalBatteryLockout() { return criticalBatteryLockout; }
    public void setCriticalBatteryLockout(double criticalBatteryLockout) {
        this.criticalBatteryLockout = Math.max(5.0, Math.min(50.0, criticalBatteryLockout));
    }

    public double getBatteryDrainMultiplier() { return batteryDrainMultiplier; }
    public void setBatteryDrainMultiplier(double batteryDrainMultiplier) {
        this.batteryDrainMultiplier = Math.max(0.2, Math.min(5.0, batteryDrainMultiplier));
    }
}
