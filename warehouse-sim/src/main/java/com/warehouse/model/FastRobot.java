package com.warehouse.model;

/**
 * High-speed Picker/Scout autonomous robot with low-friction drivetrain,
 * 0.50 sim-t unloaded sprint interval, 1.6x fast charging, and 30% lower base energy drain.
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
        return hasLoad() ? 1 : 2;
    }

    @Override
    public double getStepDuration() {
        return hasLoad() ? 0.85 : 0.50;
    }

    @Override
    public double getTaskAffinity(Package pkg) {
        if (pkg != null && (pkg.getPriority() == Package.Priority.HIGH || pkg.getWeight() <= 12.0)) {
            return 0.70;
        }
        return 1.0;
    }

    @Override
    public int getAccentColorRgb() {
        return 0xD700FFD2; // Cyan specialist rim
    }

    @Override
    public String getTypeLabel() {
        return "FAST";
    }
}
