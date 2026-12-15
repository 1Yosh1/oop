package com.warehouse.simulation;

import com.warehouse.model.Order;
import com.warehouse.model.Robot;
import java.awt.Point;
import java.util.List;

/**
 * Strategy Pattern interface for selecting which available robot wins a warehouse task.
 * Provides a reusable default argmin auction selector shared by bid-based strategies.
 */
public interface TaskAssignmentStrategy {
    double calculateBid(Robot robot, Point target, Order order, SimulationConfig config);

    default Robot selectRobot(List<Robot> candidates, Point target, Order order, SimulationConfig config) {
        if (candidates == null || candidates.isEmpty()) return null;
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
