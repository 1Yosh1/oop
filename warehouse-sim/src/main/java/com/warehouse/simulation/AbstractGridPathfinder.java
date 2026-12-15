package com.warehouse.simulation;

import com.warehouse.model.Grid;
import com.warehouse.model.TileType;

import java.awt.Point;
import java.util.*;

/**
 * Abstract base pathfinder factoring out shared grid-search primitives
 * (Manhattan heuristic, path reconstruction, cardinal neighbor offsets, and static
 * shelf/dock/charger obstacle boundary rules) for reuse across concrete pathfinding strategies.
 */
public abstract class AbstractGridPathfinder implements PathfindingStrategy {
    protected static final int[] DX = {0, 0, 1, -1};
    protected static final int[] DY = {-1, 1, 0, 0};

    @Override
    public List<Point> computePath(Point start, Point end, Grid grid) {
        return computeAwarePath(start, end, grid, Collections.emptySet(), (p, t) -> false, (p, t) -> 0, 0L);
    }

    /**
     * Checks whether stepping from {@code fromTile} onto {@code next} ({@code toTile})
     * violates physical shelf, dock, or charging station obstacle boundaries.
     */
    protected boolean isBlockedByStructure(TileType fromTile, TileType toTile, Point next, Point end) {
        if (toTile == TileType.SHELF && !next.equals(end)) return true;
        if (fromTile == TileType.SHELF && toTile == TileType.SHELF) return true;
        if (!next.equals(end) && (toTile == TileType.INBOUND_DOCK
                || toTile == TileType.OUTBOUND_DOCK
                || toTile == TileType.CHARGING_STATION)) {
            return true;
        }
        return false;
    }

    protected List<Point> reconstructPath(Map<Point, Point> cameFrom, Point end) {
        LinkedList<Point> path = new LinkedList<>();
        Point cursor = end;
        while (cameFrom.containsKey(cursor)) {
            path.addFirst(cursor);
            cursor = cameFrom.get(cursor);
        }
        return path;
    }

    protected int manhattan(Point a, Point b) {
        return Math.abs(a.x - b.x) + Math.abs(a.y - b.y);
    }
}
