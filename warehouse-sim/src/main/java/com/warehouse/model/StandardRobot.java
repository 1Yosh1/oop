package com.warehouse.model;

/**
 * Standard balanced autonomous warehouse robot implementing baseline drivetrain kinematics,
 * recharge rate, and payload energy consumption.
 */
public class StandardRobot extends Robot {

    public StandardRobot(String id, int x, int y) {
        super(id, x, y);
    }

    @Override
    public double getChargeRatePerTick() {
        return 2.5;
    }

    @Override
    protected double getBaseMoveDrain() {
        return 0.02;
    }

    @Override
    protected double getWeightDrainFactor() {
        return 0.005;
    }

    @Override
    public double getStepDuration() {
        return hasLoad() ? 1.05 : 1.0;
    }

    @Override
    public String getTypeLabel() {
        return "STANDARD";
    }
}
