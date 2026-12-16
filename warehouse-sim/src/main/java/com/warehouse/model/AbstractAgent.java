package com.warehouse.model;

import java.util.List;
import java.util.Objects;

/**
 * Abstract superclass for autonomous mobile warehouse agents.
 * Enforces strict information hiding via private identity and coordinates
 * exposed through validated accessors and immutable {@link Position} snapshots.
 */
public abstract class AbstractAgent {
    private final String id;
    private int x;
    private int y;

    protected AbstractAgent(String id, int x, int y) {
        this.id = Objects.requireNonNull(id, "Agent id must not be null");
        this.x = Math.max(0, x);
        this.y = Math.max(0, y);
    }

    public abstract void tick(Grid grid, List<? extends AbstractAgent> agents);

    public String getId() { return id; }
    public synchronized int getX() { return x; }
    public synchronized int getY() { return y; }
    public synchronized Position getPosition() { return new Position(x, y); }

    public synchronized void setX(int x) {
        if (x >= 0) this.x = x;
    }

    public synchronized void setY(int y) {
        if (y >= 0) this.y = y;
    }

    protected synchronized void setCoordinates(int x, int y) {
        if (x >= 0 && y >= 0) {
            this.x = x;
            this.y = y;
        }
    }

    public synchronized void moveTo(Position pos) {
        if (pos != null && pos.x() >= 0 && pos.y() >= 0) {
            this.x = pos.x();
            this.y = pos.y();
        }
    }

    /**
     * Overloaded coordinate move (Ad-Hoc Polymorphism) delegating to {@link #setCoordinates(int, int)}.
     */
    public synchronized void moveTo(int x, int y) {
        setCoordinates(x, y);
    }
}
