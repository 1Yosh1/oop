package com.warehouse.model;

import java.awt.Point;
import java.util.*;

/**
 * Autonomous warehouse mobile robot agent with battery physics, payload handling,
 * path navigation queue, and fulfillment lifecycle state machine.
 */
public class Robot extends AbstractAgent {
    private double battery = 100.0;
    private RobotState state = RobotState.IDLE;
    private Package load = null;
    private double drainMultiplier = 1.0;

    // Navigation
    private final Queue<Point> path = new LinkedList<>();
    private Point target = null;
    private int waitTime = 0;

    public Robot(String id, int x, int y) {
        super(id, x, y);
    }

    @Override
    public void tick(Grid grid, List<Robot> others) {
        if (state == RobotState.CRASHED) return;

        if (state == RobotState.CHARGING) {
            battery += getChargeRatePerTick();
            if (battery >= 100.0) {
                battery = 100.0;
                state = RobotState.IDLE; // Auto-wake up when full
            }
        } else {
            double drain = getCurrentDrainPerTick();
            if (drain > 0.0) {
                drainBattery(drain);
            }
        }
    }

    /**
     * Polymorphic recharge rate (% per tick) while docked at a charging station.
     */
    public double getChargeRatePerTick() {
        return 2.5;
    }

    /**
     * Polymorphic base energy drain (% per active tick) when moving unloaded.
     */
    protected double getBaseMoveDrain() {
        return 0.02;
    }

    /**
     * Polymorphic payload weight energy factor (% per kg per active tick).
     */
    protected double getWeightDrainFactor() {
        return 0.005;
    }

    /**
     * Polymorphic maximum movement steps per simulation tick.
     */
    public int getMaxStepsPerTick() {
        return 1;
    }

    /**
     * Polymorphic asynchronous DES step duration (sim-time units per grid tile).
     */
    public double getStepDuration() {
        return hasLoad() ? 1.05 : 1.0;
    }

    /**
     * Human-readable specialization type label for UI telemetry.
     */
    public String getTypeLabel() {
        return "STANDARD";
    }

    /**
     * Computes instantaneous battery drain (% per tick) given current movement/load state.
     */
    public double getCurrentDrainPerTick() {
        if (state == RobotState.CHARGING || state == RobotState.CRASHED) {
            return 0.0;
        }
        if (!path.isEmpty() || load != null) {
            double drain = getBaseMoveDrain();
            if (load != null) {
                drain += load.getWeight() * getWeightDrainFactor();
            }
            return drain * drainMultiplier;
        }
        return 0.0;
    }

    public void setDrainMultiplier(double multiplier) {
        this.drainMultiplier = Math.max(0.1, multiplier);
    }

    public double getDrainMultiplier() {
        return drainMultiplier;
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
