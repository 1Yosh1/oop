package com.warehouse.io;

/**
 * Checked exception thrown when scenario configuration JSON is missing, malformed,
 * or violates warehouse layout constraints.
 */
public class InvalidScenarioException extends Exception {
    public InvalidScenarioException(String message) {
        super(message);
    }

    public InvalidScenarioException(String message, Throwable cause) {
        super(message, cause);
    }
}
