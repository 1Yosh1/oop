package com.warehouse.model;

/**
 * Concrete {@link Station} representing a storage shelf pod encapsulating inventory stow/pick state.
 */
public class ShelfStation extends Station {
    private Package storedPackage;
    private String itemDescription;

    public ShelfStation(String stationId, Position position) {
        super(stationId, position, 1);
    }

    public synchronized boolean isOccupied() {
        return storedPackage != null;
    }

    @Override
    public synchronized boolean hasStoredItem() {
        return storedPackage != null;
    }

    @Override
    public synchronized boolean acceptStow(String itemDesc, Package pkg) {
        if (pkg == null) return false;
        stow(itemDesc, pkg);
        return true;
    }

    @Override
    public synchronized Package dispensePick() {
        return pick();
    }

    public synchronized void stow(String itemDesc, Package pkg) {
        this.itemDescription = itemDesc;
        this.storedPackage = pkg;
    }

    public synchronized Package pick() {
        Package picked = this.storedPackage;
        this.storedPackage = null;
        this.itemDescription = null;
        return picked;
    }

    public synchronized Package getStoredPackage() {
        return storedPackage;
    }

    public synchronized String getItemDescription() {
        return itemDescription;
    }

    @Override
    public double getServiceDuration() {
        return 0.3;
    }

    @Override
    public TileType getTileType() {
        return TileType.SHELF;
    }
}
