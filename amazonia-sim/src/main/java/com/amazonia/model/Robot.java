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
        // --- THE FIX IS HERE ---
        if (state == RobotState.CHARGING) {
            battery += 2.5; // Charge up 2.5% per tick (4 seconds to full)
            if (battery >= 100.0) {
                battery = 100.0;
                state = RobotState.IDLE; // Auto-wake up when full
            }
        } else {
            // Normal drain
            double drain = (load != null) ? 0.05 : 0.02;
            battery = Math.max(0, battery - drain);
        }
    }

    public void move() {
        // STRICT RULE: If charging, DO NOT MOVE.
        if (state == RobotState.CHARGING) return;

        if (!path.isEmpty()) {
            Point p = path.poll();
            this.x = p.x;
            this.y = p.y;
            this.waitTime = 0;
        }
    }

    public void waitOneTick() { this.waitTime++; }

    // --- API ---
    public void setPath(List<Point> p) { 
        this.path.clear(); 
        this.path.addAll(p); 
        this.waitTime = 0;
    }
    
    public void pickup(Package p) { 
        this.load = p; 
        this.state = RobotState.CARRYING; 
    }
    
    public void drop() { 
        this.load = null; 
        this.state = RobotState.IDLE; 
    }
    
    public void startCharging() { 
        this.state = RobotState.CHARGING; 
        this.path.clear(); // Stop moving
    }
    
    // Getters
    public boolean isIdle() { return state == RobotState.IDLE && path.isEmpty(); }
    public boolean isCharging() { return state == RobotState.CHARGING; }
    public boolean hasLoad() { return load != null; }
    public double getBatteryLevel() { return battery; }
    public Point getTarget() { return target; }
    public void setTarget(Point t) { this.target = t; }
    public int getWaitTime() { return waitTime; }
    public RobotState getState() { return state; }
    public Point peekNextStep() { return path.peek(); }

    public List<Point> getPath() {
        return new ArrayList<>(path);
    }
}