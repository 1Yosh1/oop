package com.warehouse.model;

/**
 * Factory pattern implementation for instantiating polymorphic warehouse robot specializations.
 */
public class AgentFactory {

    public static Robot createRobot(String type, String id, int x, int y) {
        if ("FAST".equalsIgnoreCase(type) || "FastRobot".equalsIgnoreCase(type)) {
            return new FastRobot(id, x, y);
        }
        if ("HEAVY".equalsIgnoreCase(type) || "HeavyCarrierRobot".equalsIgnoreCase(type)) {
            return new HeavyCarrierRobot(id, x, y);
        }
        return new StandardRobot(id, x, y);
    }
}
