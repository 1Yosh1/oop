package com.warehouse.model;

/**
 * Capability interface representing any battery-powered warehouse unit that can dock and recharge.
 * Enables {@link ChargingStation} and battery monitors to operate uniformly on any rechargeable type
 * without coupling to concrete {@link Robot} subclasses.
 */
public interface Rechargeable {
    double getBatteryLevel();
    double getChargeRatePerTick();
    boolean isCharging();
    void recharge();
    void recharge(double amount);
    boolean needsRecharge(double thresholdPercent);
}
