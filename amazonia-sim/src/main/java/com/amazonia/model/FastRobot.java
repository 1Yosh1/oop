package com.amazonia.model;

import java.util.List;

/**
 * Fast Kiva robot agent with optimized low-friction motors and reduced battery drain.
 */
public class FastRobot extends Robot {
    public FastRobot(String id, int x, int y) {
        super(id, x, y);
    }

    @Override
    public void tick(Grid grid, List<Robot> others) {
        if (getState() == RobotState.CHARGING) {
            setBatteryLevel(Math.min(100.0, getBatteryLevel() + 4.0)); // Charges 1.6x faster
            if (getBatteryLevel() >= 100.0) {
                setState(RobotState.IDLE);
            }
        } else {
            // High-efficiency drive train: 30% lower base energy consumption
            double drain = 0.014;
            if (hasLoad()) {
                drain += getLoad().getWeight() * 0.0035;
            }
            drainBattery(drain);
        }
    }
}
