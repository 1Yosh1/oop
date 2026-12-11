package com.warehouse.io;

/**
 * Thrown when scenario configuration JSON contains invalid grid dimensions,
 * overlapping entities, or broken layout constraints.
 */
public class InvalidScenarioException extends RuntimeException {
    public InvalidScenarioException(String message) {
        super(message);
    }

    public InvalidScenarioException(String message, Throwable cause) {
        super(message, cause);
    }
}
