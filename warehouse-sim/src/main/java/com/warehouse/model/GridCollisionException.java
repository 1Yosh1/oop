package com.warehouse.model;

/**
 * Thrown when two robots attempt to occupy the same grid tile.
 */
public class GridCollisionException extends RuntimeException {
    public GridCollisionException(String message) {
        super(message);
    }
}
