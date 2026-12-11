package com.warehouse.model;

import java.util.List;

/**
 * Abstract superclass for autonomous mobile warehouse agents.
 * Encapsulates identity and immutable {@link Position} accessors.
 */
public abstract class AbstractAgent {
    protected String id;
    protected int x;
    protected int y;

    public AbstractAgent(String id, int x, int y) {
        this.id = id;
        this.x = x;
        this.y = y;
    }

    public abstract void tick(Grid grid, List<Robot> robots);

    public String getId() { return id; }
    public int getX() { return x; }
    public int getY() { return y; }
    public Position getPosition() { return new Position(x, y); }

    public void setX(int x) { this.x = x; }
    public void setY(int y) { this.y = y; }
    public void moveTo(Position pos) {
        if (pos != null) {
            this.x = pos.x();
            this.y = pos.y();
        }
    }
}
