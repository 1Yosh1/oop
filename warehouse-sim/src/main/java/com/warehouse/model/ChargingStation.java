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
}
