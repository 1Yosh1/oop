package com.warehouse.model;

import com.warehouse.des.SimContext;

import java.awt.Point;
import java.util.*;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Abstract autonomous warehouse mobile robot agent implementing Template Method battery/charging physics,
 * polymorphic specialization hooks (drivetrain speed, energy drain, task auction affinity, accent color),
 * direct peer-to-peer collision yielding, and station interaction.
 */
public abstract class Robot extends AbstractAgent implements Movable, Rechargeable {
    private double battery = 100.0;
    private RobotState state = RobotState.IDLE;
    private Package load = null;
    private double drainMultiplier = 1.0;

    // Navigation (guarded by intrinsic lock for thread-safe Swing EDT reads)
    private final Queue<Point> path = new LinkedList<>();
    private Point target = null;
    private int waitTime = 0;

    protected Robot(String id, int x, int y) {
        super(id, x, y);
    }

    /**
     * Template Method advancing battery recharge or active energy consumption via polymorphic hooks.
     */
    @Override
    public synchronized void tick(Grid grid, List<? extends AbstractAgent> others) {
        if (state == RobotState.CRASHED) return;

        if (state == RobotState.CHARGING) {
            recharge();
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
    public abstract double getChargeRatePerTick();

    /**
     * Polymorphic base energy drain (% per active tick) when moving unloaded.
     */
    protected abstract double getBaseMoveDrain();

    /**
     * Polymorphic payload weight energy factor (% per kg per active tick).
     */
    protected abstract double getWeightDrainFactor();

    /**
     * Polymorphic asynchronous DES step duration (sim-time units per grid tile).
     */
    public abstract double getStepDuration();

    /**
     * Human-readable specialization type label for UI telemetry and persistence.
     */
    public abstract String getTypeLabel();

    /**
     * Polymorphic auction affinity multiplier for a given package payload (< 1.0 = preferred specialist).
     * Eliminates runtime {@code instanceof} branching in {@code BatteryAwareAssigner}.
     */
    public double getTaskAffinity(Package pkg) {
        return 1.0;
    }

    /**
     * Polymorphic ARGB accent border color used by the UI canvas without {@code instanceof} checks.
     */
    public int getAccentColorRgb() {
        return 0x46000000;
    }

    /**
     * Polymorphic maximum movement steps per simulation tick.
     */
    public int getMaxStepsPerTick() {
        return 1;
    }

    /**
     * Direct peer-to-peer collision negotiation: attempts to sidestep onto an adjacent free tile
     * to clear the path for an approaching peer robot.
     */
    public synchronized boolean tryYieldTo(Robot approaching, Grid grid, Predicate<Point> isOccupied) {
        if (approaching == null || approaching == this || !state.canMove() || grid == null) {
            return false;
        }
        int forbiddenX = approaching.getX();
        int forbiddenY = approaching.getY();
        int[] dx = {0, 0, 1, -1};
        int[] dy = {1, -1, 0, 0};
        for (int i = 0; i < 4; i++) {
            int nx = getX() + dx[i];
            int ny = getY() + dy[i];
            if (!grid.isValid(nx, ny)) continue;
            if (nx == forbiddenX && ny == forbiddenY) continue;
            if (grid.getTile(nx, ny) != TileType.EMPTY) continue;
            Point candidate = new Point(nx, ny);
            if (!isOccupied.test(candidate)) {
                setCoordinates(nx, ny);
                this.path.clear();
                this.waitTime = 0;
                return true;
            }
        }
        return false;
    }

    /**
     * Direct robot-to-station interaction returning polymorphic service dwell duration.
     */
    public double interactWithStation(Station station, SimContext ctx, Consumer<SimContext> onGranted) {
        if (station == null) return 0.2;
        if (onGranted != null) {
            station.requestAccess(getId(), ctx, onGranted);
        }
        return Math.min(0.4, station.getServiceDuration());
    }

    /**
     * Computes instantaneous battery drain (% per tick) given current movement/load state.
     */
    public synchronized double getCurrentDrainPerTick() {
        if (!state.canMove()) {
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

    public synchronized void setDrainMultiplier(double multiplier) {
        this.drainMultiplier = Math.max(0.1, multiplier);
    }

    public synchronized double getDrainMultiplier() {
        return drainMultiplier;
    }

    public synchronized void move() {
        if (!state.canMove()) return;

        if (!path.isEmpty()) {
            Point p = path.poll();
            setCoordinates(p.x, p.y);
            this.waitTime = 0;
        }
    }

    public synchronized void waitOneTick() { this.waitTime++; }

    // --- Rechargeable Interface & Ad-Hoc Polymorphism (Overloaded recharge) ---
    @Override
    public synchronized void recharge() {
        recharge(getChargeRatePerTick());
    }

    @Override
    public synchronized void recharge(double amount) {
        if (state == RobotState.CRASHED || amount <= 0.0) return;
        battery = Math.min(100.0, battery + amount);
        if (battery >= 100.0 && state == RobotState.CHARGING) {
            state = RobotState.IDLE;
        }
    }

    @Override
    public synchronized boolean needsRecharge(double thresholdPercent) {
        return state != RobotState.CRASHED && battery <= thresholdPercent;
    }

    // --- Battery Physics ---
    public synchronized void drainBattery(double amount) {
        if (amount < 0.0) return;
        battery = Math.max(0.0, battery - amount);
        if (battery <= 0.0) {
            battery = 0.0;
            state = RobotState.CRASHED;
            throw new BatteryDepletedException("Robot " + getId() + " battery depleted!");
        }
    }

    public synchronized void setBatteryLevel(double level) {
        this.battery = Math.max(0.0, Math.min(100.0, level));
        if (this.battery <= 0.0) {
            state = RobotState.CRASHED;
            throw new BatteryDepletedException("Robot " + getId() + " battery depleted!");
        }
    }

    // --- Fulfillment State Machine Transitions ---
    public synchronized void startReceiving(Point dock) {
        if (state == RobotState.CRASHED) return;
        this.state = RobotState.RECEIVING;
        this.target = dock != null ? new Point(dock) : null;
    }

    public synchronized void startStowing(Point shelf) {
        if (state == RobotState.CRASHED) return;
        this.state = RobotState.STOWING;
        this.target = shelf != null ? new Point(shelf) : null;
    }

    public synchronized void startPicking(Point shelf) {
        if (state == RobotState.CRASHED) return;
        this.state = RobotState.PICKING;
        this.target = shelf != null ? new Point(shelf) : null;
    }

    public synchronized void startShipping(Point dock) {
        if (state == RobotState.CRASHED) return;
        this.state = RobotState.SHIPPING;
        this.target = dock != null ? new Point(dock) : null;
    }

    public synchronized void startCharging() {
        if (state == RobotState.CRASHED) return;
        this.state = RobotState.CHARGING;
        this.path.clear();
    }

    // --- API ---
    public synchronized void setPath(List<Point> p) {
        this.path.clear();
        if (p != null) {
            for (Point pt : p) {
                if (pt != null) this.path.add(new Point(pt));
            }
        }
        this.waitTime = 0;
    }

    public synchronized void pickup(Package p) {
        this.load = p;
        if (this.state != RobotState.STOWING && this.state != RobotState.SHIPPING && this.state != RobotState.CRASHED) {
            this.state = RobotState.CARRYING;
        }
    }

    public synchronized Package drop() {
        Package dropped = this.load;
        this.load = null;
        if (this.state != RobotState.CRASHED) {
            this.state = RobotState.IDLE;
        }
        return dropped;
    }

    // --- Encapsulated Thread-Safe Getters and Defensive Copies ---
    public synchronized boolean isIdle() { return state == RobotState.IDLE && path.isEmpty(); }
    public synchronized boolean isCharging() { return state == RobotState.CHARGING; }
    public synchronized boolean hasLoad() { return load != null; }
    public synchronized Package getLoad() { return load; }
    public synchronized double getBatteryLevel() { return battery; }
    public synchronized Point getTarget() { return target != null ? new Point(target) : null; }
    public synchronized void setTarget(Point t) { this.target = t != null ? new Point(t) : null; }
    public synchronized int getWaitTime() { return waitTime; }
    public synchronized RobotState getState() { return state; }

    public synchronized void setState(RobotState state) {
        if (state == null) return;
        if (this.state == RobotState.CRASHED && state != RobotState.CRASHED) return;
        this.state = state;
    }

    public synchronized boolean isStuck() { return state == RobotState.STUCK; }

    public synchronized void setStuck(boolean stuck) {
        if (this.state == RobotState.CRASHED) return;
        if (stuck) {
            this.state = RobotState.STUCK;
        } else if (this.state == RobotState.STUCK) {
            this.state = (load != null ? RobotState.CARRYING : RobotState.IDLE);
        }
    }

    public synchronized Point peekNextStep() {
        Point next = path.peek();
        return next != null ? new Point(next) : null;
    }

    public synchronized List<Point> getPath() {
        List<Point> copy = new ArrayList<>(path.size());
        for (Point p : path) {
            copy.add(new Point(p));
        }
        return copy;
    }
}
