package com.warehouse.model;

import com.warehouse.des.CapacityResource;
import com.warehouse.des.SimContext;

import java.util.function.Consumer;

/**
 * Abstract domain superclass for physical warehouse stations (Docks, Chargers, Storage Shelves).
 * Encapsulates immutable {@link Position}, station identity, and capacity-constrained resource access.
 */
public abstract class Station {
    private final String stationId;
    private final Position position;
    private final CapacityResource resource;

    protected Station(String stationId, Position position, int capacity) {
        this.stationId = stationId;
        this.position = position;
        this.resource = new CapacityResource(stationId, capacity);
    }

    public String getStationId() { return stationId; }
    public Position getPosition() { return position; }
    public int getCapacity() { return resource.getCapacity(); }
    public int getActiveUsers() { return resource.getActiveAllocations(); }
    public int getQueueLength() { return resource.getQueueLength(); }
    public boolean hasAvailableCapacity() { return resource.getAvailableCapacity() > 0; }

    public void requestAccess(String robotId, SimContext ctx, Consumer<SimContext> onGranted) {
        resource.acquire(robotId, ctx, onGranted);
    }

    public void releaseAccess(SimContext ctx) {
        resource.release(ctx);
    }

    public void resetResource() {
        resource.reset();
    }

    /**
     * Polymorphic service time (in simulated time units) for interacting with this station.
     */
    public abstract double getServiceDuration();

    /**
     * Polymorphic station category descriptor.
     */
    public abstract TileType getTileType();
}
