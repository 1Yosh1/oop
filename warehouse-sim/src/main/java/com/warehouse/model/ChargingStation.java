package com.warehouse.model;

/**
 * Concrete {@link Station} representing a single-bay autonomous robot charging dock.
 */
public class ChargingStation extends Station {

    public ChargingStation(String stationId, Position position) {
        super(stationId, position, 1);
    }

    @Override
    public double getServiceDuration() {
        return 1.0;
    }

    @Override
    public TileType getTileType() {
        return TileType.CHARGING_STATION;
    }

    /**
     * Estimates ticks required to restore any {@link Rechargeable} unit to 100% battery.
     */
    public double estimateRechargeTicks(Rechargeable unit) {
        if (unit == null) return 0.0;
        double deficit = Math.max(0.0, 100.0 - unit.getBatteryLevel());
        double rate = Math.max(0.1, unit.getChargeRatePerTick());
        return deficit / rate;
    }
}
