package com.warehouse.simulation;

import com.warehouse.model.FastRobot;
import com.warehouse.model.HeavyCarrierRobot;
import com.warehouse.model.Order;
import com.warehouse.model.Package;
import com.warehouse.model.Robot;

import java.awt.Point;
import java.util.List;

/**
 * Auction-based task assigner balancing Manhattan distance, battery reserves,
 * and polymorphic robot specialization affinity (FastRobot for priority/light, HeavyCarrierRobot for heavy).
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

        // Polymorphic specialization affinity bonus
        if (order != null && order.getPackage() != null) {
            Package pkg = order.getPackage();
            if (r instanceof HeavyCarrierRobot && pkg.getWeight() >= 20.0) {
                bid *= 0.65; // HeavyCarrierRobot favored for heavy payloads
            } else if (r instanceof FastRobot && (pkg.getPriority() == Package.Priority.HIGH || pkg.getWeight() <= 12.0)) {
                bid *= 0.70; // FastRobot favored for urgent or lightweight picks
            }
        }
        return bid;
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
