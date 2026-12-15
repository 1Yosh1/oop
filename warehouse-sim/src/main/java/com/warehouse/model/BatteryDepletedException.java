package com.warehouse.model;

/**
 * Thrown when a robot's battery level reaches zero.
 */
public class BatteryDepletedException extends WarehouseException {
    public BatteryDepletedException(String message) {
        super(message);
    }

    public BatteryDepletedException(String message, Throwable cause) {
        super(message, cause);
    }
}
