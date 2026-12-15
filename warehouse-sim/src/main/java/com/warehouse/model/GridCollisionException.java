package com.warehouse.model;

/**
 * Thrown when two robots attempt to occupy the same grid tile.
 */
public class GridCollisionException extends WarehouseException {
    public GridCollisionException(String message) {
        super(message);
    }
}
