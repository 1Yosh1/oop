package com.amazonia.model;

import java.awt.Point;
import java.util.LinkedList;
import java.util.Queue;
import java.util.List;

public class Robot extends AbstractAgent {
    private double batteryLevel = 100.0;
    private RobotState state = RobotState.IDLE;
    private Package currentLoad = null;
    
    // Pathfinding queue
    private Queue<Point> currentPath = new LinkedList<>();

    public Robot(String id, int startX, int startY) {
        super(id, startX, startY);
    }

    /**
     * The MAIN logic loop for the robot.
     * This replaces any previous tick() methods.
     */
    @Override
    public void tick() {
        // 1. Check if we have a path to follow
        if (!currentPath.isEmpty()) {
            Point nextStep = currentPath.poll();
            this.x = nextStep.x;
            this.y = nextStep.y;
            
            // Trigger physics
            move(); 
            
            // If we arrived at the last step, we are idle again
            if (currentPath.isEmpty()) {
                // Logic for "Arrived" could go here later
            }
        } else {
            // No path? We are waiting.
            // In the future, this is where we ask for new tasks.
        }
    }

    public void setPath(List<Point> path) {
        this.currentPath.clear();
        this.currentPath.addAll(path);
    }

    public boolean isIdle() {
        return currentPath.isEmpty();
    }

    /**
     * Physics: Drain Battery based on Package Weight
     */
    private void move() {
        double drain = 0.5; // Base cost
        if (currentLoad != null) {
            drain += (currentLoad.getWeight() * 0.1); // Heavier = more drain
        }
        consumeBattery(drain);
    }

    // Encapsulation: Battery cannot be set directly
    private void consumeBattery(double amount) {
        this.batteryLevel = Math.max(0, this.batteryLevel - amount);
        if (this.batteryLevel == 0) {
            this.state = RobotState.CRASHED; // Dead battery
        }
    }

    public void loadPackage(Package p) {
        this.currentLoad = p;
        this.state = RobotState.CARRYING;
    }

    public double getBatteryLevel() { return batteryLevel; }
    public RobotState getState() { return state; }
}