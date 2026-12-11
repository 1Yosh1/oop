package com.warehouse.model;

/**
 * Reinforced heavy-duty Carrier robot optimized for high-mass industrial packages (>20 kg).
 * Incurs 60% lower payload weight battery drain penalty than standard robots.
 */
public class HeavyCarrierRobot extends Robot {
    public HeavyCarrierRobot(String id, int x, int y) {
        super(id, x, y);
    }

    @Override
    public double getChargeRatePerTick() {
        return 2.2;
    }

    @Override
    protected double getBaseMoveDrain() {
        return 0.024;
    }

    @Override
    protected double getWeightDrainFactor() {
        return 0.0018; // Reinforced torque motors: minimal extra drain on 25-50kg loads
    }

    @Override
    public double getStepDuration() {
        return (hasLoad() && getLoad().getWeight() > 25.0) ? 1.15 : 1.0;
    }

    @Override
    public String getTypeLabel() {
        return "HEAVY";
    }
}
