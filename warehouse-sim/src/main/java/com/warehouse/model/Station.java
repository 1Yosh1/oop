package com.warehouse.model;

import com.warehouse.des.CapacityResource;
import com.warehouse.des.SimContext;

import java.util.Objects;
import java.util.function.Consumer;

/**
 * Abstract domain superclass for physical warehouse stations (Docks, Chargers, Storage Shelves).
 * Composes immutable {@link Position} and {@link CapacityResource}, and defines polymorphic
 * service duration and storage hooks without runtime {@code instanceof} checks.
 */
public abstract class Station {
    private final String stationId;
    private final Position position;
    private final CapacityResource resource;

    protected Station(String stationId, Position position, int capacity) {
        this.stationId = Objects.requireNonNull(stationId, "stationId must not be null");
        this.position = Objects.requireNonNull(position, "position must not be null");
        this.resource = new CapacityResource(stationId, Math.max(1, capacity));
    }

    public String getStationId() { return stationId; }
    public Position getPosition() { return position; }
    public CapacityResource getResource() { return resource; }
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
     * Polymorphic inventory stow hook (overridden by {@link ShelfStation}).
     */
    public boolean acceptStow(String itemDesc, Package pkg) {
        return false;
    }

    /**
     * Polymorphic inventory pick hook (overridden by {@link ShelfStation}).
     */
    public Package dispensePick() {
        return null;
    }

    /**
     * Polymorphic inventory occupancy query (overridden by {@link ShelfStation}).
     */
    public boolean hasStoredItem() {
        return false;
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
