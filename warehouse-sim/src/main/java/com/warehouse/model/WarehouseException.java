package com.warehouse.model;

/**
 * Base runtime exception for domain-invariant violations within the warehouse simulation model.
 */
public abstract class WarehouseException extends RuntimeException {
    protected WarehouseException(String message) {
        super(message);
    }

    protected WarehouseException(String message, Throwable cause) {
        super(message, cause);
    }
}
