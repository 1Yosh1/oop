package com.amazonia.model;

public class Robot extends AbstractAgent {
    private double batteryLevel = 100.0;
    private RobotState state = RobotState.IDLE;
    private Package currentLoad = null;

    public Robot(String id, int startX, int startY) {
        super(id, startX, startY);
    }

    @Override
    public void tick() {
        // Logic will be added in Phase 2
    }

    /**
     * Physics: Drain Battery based on Package Weight [cite: 120, 264]
     */
    public void move() {
        double drain = 0.5; // Base cost
        if (currentLoad != null) {
            drain += (currentLoad.getWeight() * 0.1); // Heavier = more drain
        }
        consumeBattery(drain);
    }

    // Encapsulation: Battery cannot be set directly 
    private void consumeBattery(double amount) {
        this.batteryLevel = Math.max(0, this.batteryLevel - amount);
        if (this.batteryLevel == 0) {
            this.state = RobotState.CRASHED; // Dead battery
        }
    }

    public void loadPackage(Package p) {
        this.currentLoad = p;
        this.state = RobotState.CARRYING;
    }

    public double getBatteryLevel() { return batteryLevel; }
    public RobotState getState() { return state; }
}