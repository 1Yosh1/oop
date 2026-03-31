package com.amazonia.simulation;

import com.amazonia.model.Grid;
import com.amazonia.model.TileType;
import java.awt.Point;
import java.util.*;
import java.util.function.BiFunction;
import java.util.function.BiPredicate;

public class HighwayStrategy {
    private Map<Point, List<Point>> staticValidMoves = new HashMap<>();
    private boolean initialized = false;

    /**
     * Analyzes the grid to build a static traffic graph.
     * Detects aisles and enforces one-way rules automatically based on layout.
     */
    public void analyzeMap(Grid grid) {
        staticValidMoves.clear();
        int width = grid.getWidth();
        int height = grid.getHeight();

        // 1. Identify Storage Columns (Columns containing shelves)
        boolean[] isStorageColumn = new boolean[width];
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                if (grid.getTile(x, y) == TileType.SHELF) {
                    isStorageColumn[x] = true;
                    break;
                }
            }
        }

        // 2. Build the Traffic Graph
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                if (grid.getTile(x, y) == TileType.SHELF) continue;

                Point current = new Point(x, y);
                List<Point> moves = new ArrayList<>();
                
                // Check 4 directions
                addIfValid(current, x, y-1, grid, moves, isStorageColumn); // North
                addIfValid(current, x, y+1, grid, moves, isStorageColumn); // South
                addIfValid(current, x+1, y, grid, moves, isStorageColumn); // East
                addIfValid(current, x-1, y, grid, moves, isStorageColumn); // West
                
                staticValidMoves.put(current, moves);
            }
        }
        initialized = true;
        System.out.println("✅ BRAIN: Map Analyzed. Traffic Graph Built.");
    }

    /**
     * Calculates a path that respects "One-Way" warehouse traffic rules.
     * Uses A* with congestion awareness.
     */
    public List<Point> computeHighwayPath(Point start, Point end, Grid grid, Set<Point> obstacles, BiPredicate<Point, Long> isReserved, BiFunction<Point, Long, Integer> congestionCost, long startTime) {
        if (!initialized) analyzeMap(grid); // Lazy init if needed
        if (start.equals(end)) return new ArrayList<>();

        // Priority Queue for A* (Cost + Heuristic)
        PriorityQueue<Node> openSet = new PriorityQueue<>(Comparator.comparingInt(n -> n.f));
        Map<Point, Integer> gScore = new HashMap<>();
        Map<Point, Point> cameFrom = new HashMap<>();

        openSet.add(new Node(start, 0, manhattanDistance(start, end)));
        gScore.put(start, 0);

        while (!openSet.isEmpty()) {
            Node current = openSet.poll();
            Point currPt = current.pos;

            if (currPt.equals(end)) return reconstructPath(cameFrom, end);

            // Get valid neighbors based on HIGHWAY RULES
            List<Point> neighbors = staticValidMoves.getOrDefault(currPt, Collections.emptyList());
            
            for (Point next : neighbors) {
                // CONGESTION AWARENESS:
                // If a tile is occupied by another robot (obstacle), add a high penalty cost (50)
                // instead of treating it as a wall. This encourages routing around jams.
                int congestionPenalty = obstacles.contains(next) && !next.equals(end) ? 50 : 0;
                
                long arrivalTime = startTime + gScore.get(currPt) + 1;

                // RESERVATION CHECK:
                // If the tile is reserved at the time we would arrive, it's a hard block.
                if (isReserved.test(next, arrivalTime)) continue;
                
                // PREDICTIVE CONGESTION (Soft Penalty)
                int predictivePenalty = congestionCost.apply(next, arrivalTime);
                
                int newG = gScore.get(currPt) + 1 + congestionPenalty + predictivePenalty;
                
                if (newG < gScore.getOrDefault(next, Integer.MAX_VALUE)) {
                    gScore.put(next, newG);
                    cameFrom.put(next, currPt);
                    openSet.add(new Node(next, newG, manhattanDistance(next, end)));
                }
            }
        }
        return new ArrayList<>(); // No path found
    }

    private void addIfValid(Point from, int toX, int toY, Grid grid, List<Point> moves, boolean[] isStorageCol) {
        if (!grid.isValid(toX, toY)) return;
        if (grid.getTile(toX, toY) == TileType.SHELF) return;

        // DYNAMIC TRAFFIC RULES
        // 1. Is this an Aisle? (An empty column adjacent to a storage column)
        boolean isAisle = !isStorageCol[from.x] && 
                          ((from.x > 0 && isStorageCol[from.x-1]) || (from.x < grid.getWidth()-1 && isStorageCol[from.x+1]));
        
        if (isAisle) {
            // Enforce One-Way Traffic in Aisles
            // Even columns go SOUTH, Odd columns go NORTH
            boolean southbound = (from.x % 2 == 0);
            
            if (southbound && toY < from.y) return; // Block North
            if (!southbound && toY > from.y) return; // Block South
        }
        
        moves.add(new Point(toX, toY));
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

    private int manhattanDistance(Point a, Point b) {
        return Math.abs(a.x - b.x) + Math.abs(a.y - b.y);
    }

    private static class Node {
        Point pos;
        int g, f;
        Node(Point p, int g, double h) { this.pos = p; this.g = g; this.f = (int)(g + h); }
    }
}