package com.amazonia.model;

public abstract class AbstractAgent {
    protected int x;
    protected int y;
    protected final String id;

    public AbstractAgent(String id, int startX, int startY) {
        this.id = id;
        this.x = startX;
        this.y = startY;
    }

    // Abstract method forces subclasses to define their own behavior
    public abstract void tick();

    public int getX() { return x; }
    public int getY() { return y; }
    public String getId() { return id; }
}