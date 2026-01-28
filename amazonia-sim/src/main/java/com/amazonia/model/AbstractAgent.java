package com.amazonia.model;

import java.util.List;

public abstract class AbstractAgent {
    protected String id;
    protected int x;
    protected int y;

    public AbstractAgent(String id, int x, int y) {
        this.id = id;
        this.x = x;
        this.y = y;
    }

    // --- THIS IS THE FIX ---
    // We force all agents to accept the Grid and Robot List for collision logic
    public abstract void tick(Grid grid, List<Robot> robots);
    // -----------------------

    public String getId() { return id; }
    public int getX() { return x; }
    public int getY() { return y; }
    
    public void setX(int x) { this.x = x; }
    public void setY(int y) { this.y = y; }
}