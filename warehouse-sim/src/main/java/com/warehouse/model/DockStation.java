package com.warehouse.model;

/**
 * Concrete {@link Station} representing a West Inbound receiving dock or East Outbound shipping dock.
 */
public class DockStation extends Station {
    public enum Direction { INBOUND, OUTBOUND }

    private final Direction direction;

    public DockStation(String stationId, Position position, Direction direction, int capacity) {
        super(stationId, position, capacity);
        this.direction = direction;
    }

    public Direction getDirection() {
        return direction;
    }

    @Override
    public double getServiceDuration() {
        return direction == Direction.INBOUND ? 0.5 : 0.4;
    }

    @Override
    public TileType getTileType() {
        return direction == Direction.INBOUND ? TileType.INBOUND_DOCK : TileType.OUTBOUND_DOCK;
    }
}
