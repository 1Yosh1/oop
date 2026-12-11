package com.warehouse.simulation;

import com.warehouse.model.Order;
import com.warehouse.model.Robot;

import java.awt.Point;
import java.util.List;

/**
 * Fair cyclic Round-Robin task assignment strategy distributing missions evenly across the fleet.
 */
public class RoundRobinAssigner implements TaskAssignmentStrategy {
    private int cursor = 0;

    @Override
    public double calculateBid(Robot r, Point target, Order order, SimulationConfig config) {
        double lockout = config != null ? config.getCriticalBatteryLockout() : 18.0;
        if (r.getBatteryLevel() < lockout) return Double.MAX_VALUE;
        return 1.0;
    }

    @Override
    public Robot selectRobot(List<Robot> candidates, Point target, Order order, SimulationConfig config) {
        if (candidates == null || candidates.isEmpty()) return null;
        int n = candidates.size();
        for (int i = 0; i < n; i++) {
            int idx = Math.floorMod(cursor + i, n);
            Robot candidate = candidates.get(idx);
            if (calculateBid(candidate, target, order, config) < Double.MAX_VALUE) {
                cursor = (idx + 1) % Math.max(1, n);
                return candidate;
            }
        }
        return null;
    }
}
