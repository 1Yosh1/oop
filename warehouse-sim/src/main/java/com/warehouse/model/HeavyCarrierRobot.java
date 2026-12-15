package com.warehouse.model;

/**
 * Reinforced heavy-duty Carrier robot optimized for high-mass industrial packages (>=20 kg).
 * Incurs 64% lower payload weight battery drain penalty than StandardRobot.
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
    public double getTaskAffinity(Package pkg) {
        if (pkg != null && pkg.getWeight() >= 20.0) {
            return 0.65;
        }
        return 1.0;
    }

    @Override
    public int getAccentColorRgb() {
        return 0xE1FFC300; // Gold specialist rim
    }

    @Override
    public String getTypeLabel() {
        return "HEAVY";
    }
}
