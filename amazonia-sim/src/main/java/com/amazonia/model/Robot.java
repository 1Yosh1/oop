package com.amazonia.model;

import java.awt.Point;
import java.util.*;

public class Robot extends AbstractAgent {
    private double battery = 100.0;
    private RobotState state = RobotState.IDLE;
    private Package load = null;
    
    // Navigation
    private Queue<Point> path = new LinkedList<>();
    private Point target = null;
    private int waitTime = 0;

    public Robot(String id, int x, int y) { 
        super(id, x, y); 
    }

    @Override
    public void tick(Grid grid, List<Robot> others) {
        if (state == RobotState.CRASHED) return;

        if (state == RobotState.CHARGING) {
            battery += 2.5; // Charge up 2.5% per tick (4 seconds to full)
            if (battery >= 100.0) {
                battery = 100.0;
                state = RobotState.IDLE; // Auto-wake up when full
            }
        } else {
            // Drain battery proportional to Package weight
            double drain = 0.0;
            if (!path.isEmpty() || load != null) {
                drain = 0.02;
                if (load != null) {
                    drain += load.getWeight() * 0.005;
                }
            }
            if (drain > 0.0) {
                drainBattery(drain);
            }
        }
    }

    public void move() {
        // STRICT RULE: If charging or dead, DO NOT MOVE.
        if (state == RobotState.CHARGING || state == RobotState.CRASHED) return;

        if (!path.isEmpty()) {
            Point p = path.poll();
            this.x = p.x;
            this.y = p.y;
            this.waitTime = 0;
        }
    }

    public void waitOneTick() { this.waitTime++; }

    // --- Battery Physics ---
    public void drainBattery(double amount) {
        battery = Math.max(0.0, battery - amount);
        if (battery <= 0.0) {
            battery = 0.0;
            state = RobotState.CRASHED;
            throw new BatteryDepletedException("Robot " + id + " battery depleted!");
        }
    }

    public void setBatteryLevel(double level) {
        this.battery = Math.max(0.0, Math.min(100.0, level));
        if (this.battery <= 0.0) {
            state = RobotState.CRASHED;
            throw new BatteryDepletedException("Robot " + id + " battery depleted!");
        }
    }

    // --- Fulfillment State Machine Transitions ---
    public void startReceiving(Point dock) {
        this.state = RobotState.RECEIVING;
        this.target = dock;
    }

    public void startStowing(Point shelf) {
        this.state = RobotState.STOWING;
        this.target = shelf;
    }

    public void startPicking(Point shelf) {
        this.state = RobotState.PICKING;
        this.target = shelf;
    }

    public void startShipping(Point dock) {
        this.state = RobotState.SHIPPING;
        this.target = dock;
    }

    public void startCharging() { 
        this.state = RobotState.CHARGING; 
        this.path.clear(); // Stop moving
    }

    // --- API ---
    public void setPath(List<Point> p) { 
        this.path.clear(); 
        this.path.addAll(p); 
        this.waitTime = 0;
    }
    
    public void pickup(Package p) { 
        this.load = p; 
        if (this.state != RobotState.STOWING && this.state != RobotState.SHIPPING) {
            this.state = RobotState.CARRYING; 
        }
    }
    
    public Package drop() { 
        Package dropped = this.load;
        this.load = null; 
        this.state = RobotState.IDLE; 
        return dropped;
    }
    
    // Getters and Setters
    public boolean isIdle() { return state == RobotState.IDLE && path.isEmpty(); }
    public boolean isCharging() { return state == RobotState.CHARGING; }
    public boolean hasLoad() { return load != null; }
    public Package getLoad() { return load; }
    public double getBatteryLevel() { return battery; }
    public Point getTarget() { return target; }
    public void setTarget(Point t) { this.target = t; }
    public int getWaitTime() { return waitTime; }
    public RobotState getState() { return state; }
    public void setState(RobotState state) { this.state = state; }
    public boolean isStuck() { return state == RobotState.STUCK; }
    public void setStuck(boolean stuck) {
        if (stuck) {
            this.state = RobotState.STUCK;
        } else if (this.state == RobotState.STUCK) {
            this.state = (load != null ? RobotState.CARRYING : RobotState.IDLE);
        }
    }
    public Point peekNextStep() { return path.peek(); }

    public List<Point> getPath() {
        return new ArrayList<>(path);
    }
}