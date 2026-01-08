package com.amazonia.simulation;

import com.amazonia.model.*;
import java.awt.Point;
import java.util.ArrayList;
import java.util.List;
import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;

public class WarehouseController {
    private final Grid grid;
    private final List<Robot> robots;
    private long tickCount = 0;
    
    // Observer Support (Java Beans)
    private final PropertyChangeSupport support;
    private PathfindingStrategy pathfinder;

    public WarehouseController(int width, int height, int robotCount) {
        this.grid = new Grid(width, height);
        this.robots = new ArrayList<>();
        this.support = new PropertyChangeSupport(this);
        this.pathfinder = new ManhattanStrategy(); // Default strategy

        initializeRobots(robotCount);
    }

    private void initializeRobots(int count) {
        for (int i = 0; i < count; i++) {
            // Spawn robots at (0,0) for now. Logic can be improved later.
            robots.add(new Robot("R-" + i, 0, 0));
        }
    }

    /**
     * The Main Loop Step [cite: 47]
     */
    public void tick() {
        tickCount++;

        // 1. Move all robots
        for (Robot r : robots) {
            r.tick();
        }

        // 2. Task Auctioning [cite: 117]
        // (Simple placeholder logic: If robot is idle, send to random point)
        for (Robot r : robots) {
            if (r.isIdle()) {
                assignRandomTask(r);
            }
        }

        // 3. Notify UI (The Observer) [cite: 48]
        support.firePropertyChange("modelUpdate", tickCount - 1, tickCount);
    }

    private void assignRandomTask(Robot r) {
        int targetX = (int) (Math.random() * grid.getWidth());
        int targetY = (int) (Math.random() * grid.getHeight());
        
        List<Point> path = pathfinder.computePath(
            new Point(r.getX(), r.getY()), 
            new Point(targetX, targetY), 
            grid
        );
        r.setPath(path);
    }

    // --- Observer Methods ---
    public void addObserver(PropertyChangeListener pcl) {
        support.addPropertyChangeListener(pcl);
    }

    // --- Getters for UI ---
    public List<Robot> getRobots() { return robots; }
    public Grid getGrid() { return grid; }
    public long getTickCount() { return tickCount; }
}