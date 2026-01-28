package com.amazonia.simulation;

import com.amazonia.model.Grid;
import com.amazonia.model.TileType;
import java.awt.Point;
import java.util.*;

public class HighwayStrategy {

    /**
     * Calculates a path that respects "One-Way" warehouse traffic rules.
     * Rule 1: Even Columns -> SOUTH only.
     * Rule 2: Odd Columns -> NORTH only.
     * Rule 3: Cross-Streets (Every 5th Row) -> EAST/WEST allowed.
     */
    public List<Point> computeHighwayPath(Point start, Point end, Grid grid, Set<Point> obstacles) {
        if (start.equals(end)) return new ArrayList<>();

        // Priority Queue for A* (Cost + Heuristic)
        PriorityQueue<Node> openSet = new PriorityQueue<>(Comparator.comparingInt(n -> n.f));
        Map<Point, Integer> gScore = new HashMap<>();
        Map<Point, Point> cameFrom = new HashMap<>();

        openSet.add(new Node(start, 0, start.distance(end)));
        gScore.put(start, 0);

        while (!openSet.isEmpty()) {
            Node current = openSet.poll();
            Point currPt = current.pos;

            if (currPt.equals(end)) return reconstructPath(cameFrom, end);

            // Get valid neighbors based on HIGHWAY RULES
            for (Point next : getValidMoves(currPt, grid)) {
                if (obstacles.contains(next) && !next.equals(end)) continue;

                int newG = gScore.get(currPt) + 1;
                if (newG < gScore.getOrDefault(next, Integer.MAX_VALUE)) {
                    gScore.put(next, newG);
                    cameFrom.put(next, currPt);
                    openSet.add(new Node(next, newG, next.distance(end)));
                }
            }
        }
        return new ArrayList<>(); // No path found
    }

    private List<Point> getValidMoves(Point p, Grid grid) {
        List<Point> moves = new ArrayList<>();
        int x = p.x;
        int y = p.y;

        // --- THE KIVA RULES ---
        
        // 1. VERTICAL HIGHWAYS
        // If X is Even, you can go DOWN (South)
        if (x % 2 == 0) addMove(moves, x, y + 1, grid);
        // If X is Odd, you can go UP (North)
        else addMove(moves, x, y - 1, grid);

        // 2. HORIZONTAL CROSS-STREETS (Every 3rd row)
        // Allows changing lanes
        if (y % 3 == 0 || y == 0 || y == grid.getHeight() - 1) {
            addMove(moves, x + 1, y, grid); // East
            addMove(moves, x - 1, y, grid); // West
        }

        // 3. TARGET EXCEPTION
        // If you are in a shelf zone/dock, you can move in any direction 
        // to get out of the parking spot
        TileType type = grid.getTile(x, y);
        if (type == TileType.INBOUND_DOCK || type == TileType.SHELF || type == TileType.CHARGING_STATION) {
            addMove(moves, x + 1, y, grid);
            addMove(moves, x - 1, y, grid);
            addMove(moves, x, y + 1, grid);
            addMove(moves, x, y - 1, grid);
        }

        return moves;
    }

    private void addMove(List<Point> moves, int x, int y, Grid grid) {
        if (grid.isValid(x, y)) {
            // Don't walk through shelves unless it's the target (logic handled by caller)
            if (grid.getTile(x, y) != TileType.SHELF) {
                moves.add(new Point(x, y));
            }
        }
    }

    private List<Point> reconstructPath(Map<Point, Point> cameFrom, Point current) {
        List<Point> path = new ArrayList<>();
        while (cameFrom.containsKey(current)) {
            path.add(current);
            current = cameFrom.get(current);
        }
        Collections.reverse(path);
        return path;
    }

    private static class Node {
        Point pos;
        int g, f;
        Node(Point p, int g, double h) { this.pos = p; this.g = g; this.f = (int)(g + h); }
    }
}