package com.warehouse.simulation;

import com.warehouse.model.Order;
import com.warehouse.model.Robot;

import java.awt.Point;

/**
 * Greedy task assignment strategy selecting the closest available robot by Manhattan distance,
 * subject only to critical battery lockout safety floor.
 * Reuses default auction loop from {@link TaskAssignmentStrategy}.
 */
public class NearestRobotAssigner implements TaskAssignmentStrategy {

    @Override
    public double calculateBid(Robot r, Point target, Order order, SimulationConfig config) {
        double lockout = config != null ? config.getCriticalBatteryLockout() : 18.0;
        if (r.getBatteryLevel() < lockout) return Double.MAX_VALUE;
        return Math.abs(r.getX() - target.x) + Math.abs(r.getY() - target.y);
    }
}
