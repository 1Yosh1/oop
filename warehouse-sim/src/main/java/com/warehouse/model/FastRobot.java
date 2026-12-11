package com.warehouse.model;

/**
 * High-speed Picker/Scout Kiva robot with low-friction drivetrain,
 * 2-tile/tick unloaded sprint speed, 1.6x fast charging, and 30% lower base energy drain.
 */
public class FastRobot extends Robot {
    public FastRobot(String id, int x, int y) {
        super(id, x, y);
    }

    @Override
    public double getChargeRatePerTick() {
        return 4.0; // Charges 1.6x faster
    }

    @Override
    protected double getBaseMoveDrain() {
        return 0.014; // 30% lower base energy consumption
    }

    @Override
    protected double getWeightDrainFactor() {
        return 0.0035;
    }

    @Override
    public int getMaxStepsPerTick() {
        return hasLoad() ? 1 : 2; // Sprints 2 tiles/tick when unloaded
    }

    @Override
    public double getStepDuration() {
        return hasLoad() ? 0.85 : 0.50; // Asynchronous DES interval: 2 moves/unit unloaded, faster loaded
    }

    @Override
    public String getTypeLabel() {
        return "FAST";
    }
}
