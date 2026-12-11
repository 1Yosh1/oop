package com.warehouse.simulation;

import com.warehouse.model.Order;
import com.warehouse.model.Robot;

import java.awt.Point;
import java.util.List;

/**
 * Greedy task assignment strategy selecting purely the closest available robot by Manhattan distance,
 * subject only to critical battery lockout safety floor.
 */
public class NearestRobotAssigner implements TaskAssignmentStrategy {

    @Override
    public double calculateBid(Robot r, Point target, Order order, SimulationConfig config) {
        double lockout = config != null ? config.getCriticalBatteryLockout() : 18.0;
        if (r.getBatteryLevel() < lockout) return Double.MAX_VALUE;
        return Math.abs(r.getX() - target.x) + Math.abs(r.getY() - target.y);
    }

    @Override
    public Robot selectRobot(List<Robot> candidates, Point target, Order order, SimulationConfig config) {
        Robot best = null;
        double bestBid = Double.MAX_VALUE;
        for (Robot r : candidates) {
            double bid = calculateBid(r, target, order, config);
            if (bid < bestBid) {
                bestBid = bid;
                best = r;
            }
        }
        return best;
    }
}
