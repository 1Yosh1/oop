package com.warehouse.simulation;

import com.warehouse.model.Order;
import com.warehouse.model.Robot;
import java.awt.Point;
import java.util.List;

/**
 * Strategy Pattern interface for selecting which available robot wins a warehouse task.
 */
public interface TaskAssignmentStrategy {
    Robot selectRobot(List<Robot> candidates, Point target, Order order, SimulationConfig config);
    double calculateBid(Robot robot, Point target, Order order, SimulationConfig config);
}
