package com.warehouse.simulation;

import com.warehouse.model.Order;
import com.warehouse.model.Robot;

import java.awt.Point;

/**
 * Auction-based task assigner balancing Manhattan distance, battery reserves,
 * and dynamic polymorphic robot affinity via {@link Robot#getTaskAffinity(com.warehouse.model.Package)}.
 */
public class BatteryAwareAssigner implements TaskAssignmentStrategy {

    @Override
    public double calculateBid(Robot r, Point target, Order order, SimulationConfig config) {
        double lockout = config != null ? config.getCriticalBatteryLockout() : 18.0;
        if (r.getBatteryLevel() < lockout) return Double.MAX_VALUE;

        double dist = Math.abs(r.getX() - target.x) + Math.abs(r.getY() - target.y);
        double bid = dist * 1.5;

        double lowThresh = config != null ? config.getLowBatteryThreshold() : 35.0;
        if (r.getBatteryLevel() < Math.max(lockout + 5.0, lowThresh - 5.0)) {
            bid += 2000.0;
        } else if (r.getBatteryLevel() < lowThresh + 15.0) {
            bid += 150.0;
        }

        // True runtime polymorphism: no instanceof or downcasting
        if (order != null && order.getPackage() != null) {
            bid *= r.getTaskAffinity(order.getPackage());
        }
        return bid;
    }
}
