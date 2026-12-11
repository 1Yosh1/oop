package com.warehouse.simulation;

import com.warehouse.model.Grid;
import java.awt.Point;
import java.util.ArrayList;
import java.util.List;

public class ManhattanStrategy implements PathfindingStrategy {
    @Override
    public List<Point> computePath(Point start, Point end, Grid grid) {
        List<Point> path = new ArrayList<>();
        int currentX = start.x;
        int currentY = start.y;

        // Simple "Manhattan" movement: Move X, then Move Y
        // Note: Real A* would go here for the "Optimal" strategy
        while (currentX != end.x) {
            currentX += (end.x > currentX) ? 1 : -1;
            path.add(new Point(currentX, currentY));
        }
        while (currentY != end.y) {
            currentY += (end.y > currentY) ? 1 : -1;
            path.add(new Point(currentX, currentY));
        }
        return path;
    }
}