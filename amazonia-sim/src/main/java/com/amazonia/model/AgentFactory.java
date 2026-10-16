package com.amazonia.model;

/**
 * Factory pattern implementation for instantiating warehouse agent types.
 */
public class AgentFactory {

    public static Robot createRobot(String type, String id, int x, int y) {
        if ("FAST".equalsIgnoreCase(type) || "FastRobot".equalsIgnoreCase(type)) {
            return new FastRobot(id, x, y);
        }
        return new StandardRobot(id, x, y);
    }
}
