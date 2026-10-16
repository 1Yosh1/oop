package com.amazonia.simulation;

import com.amazonia.model.Grid;
import com.amazonia.model.TileType;
import java.awt.Point;
import java.util.*;
import java.util.function.BiFunction;
import java.util.function.BiPredicate;

public class HighwayStrategy {
    private Map<Point, List<Point>> staticValidMoves = new HashMap<>();
    private boolean[] isStorageColumn;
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
        isStorageColumn = new boolean[width];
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

        List<Point> startPath = new ArrayList<>();
        openSet.add(new Node(start, 0, manhattanDistance(start, end), startPath));
        gScore.put(start, 0);

        int nodesExplored = 0;

        while (!openSet.isEmpty()) {
            if (nodesExplored++ > 10000) { System.out.println("A* EXHAUSTED! start=" + start + " end=" + end); break; }
            
            Node current = openSet.poll();
            Point currPt = current.pos;

            if (currPt.equals(end)) return current.path;

            // Get valid neighbors based on HIGHWAY RULES
            List<Point> neighbors = new ArrayList<>(staticValidMoves.getOrDefault(currPt, Collections.emptyList()));
            if (Math.abs(currPt.x - end.x) + Math.abs(currPt.y - end.y) == 1) {
                if (!neighbors.contains(end) && grid.isValid(end.x, end.y)) {
                    neighbors.add(end);
                }
            }
            
            for (Point next : neighbors) {
                for (int wait = 0; wait <= 3; wait++) {
                    long arrivalTime = startTime + current.path.size() + wait + 1;
                    
                    // SOFT RESERVATION PENALTY (handled via predictivePenalty instead of hard block)

                    // CONGESTION AWARENESS:
                    int congestionPenalty = obstacles.contains(next) && !next.equals(end) ? 50 : 0;
                    
                    // SOFT DIRECTIONAL PENALTY:
                    int dirPenalty = 0;
                    boolean isAisle = !isStorageColumn[currPt.x] && 
                                      ((currPt.x > 0 && isStorageColumn[currPt.x-1]) || (currPt.x < grid.getWidth()-1 && isStorageColumn[currPt.x+1]));
                    if (isAisle && grid.getTile(next.x, next.y) != TileType.SHELF) {
                        boolean southbound = (currPt.x % 2 == 0);
                        if (southbound && next.y < currPt.y) dirPenalty = 15;
                        if (!southbound && next.y > currPt.y) dirPenalty = 15;
                    }
                    
                    // PREDICTIVE CONGESTION (Soft Penalty)
                    int predictivePenalty = congestionCost.apply(next, arrivalTime);
                    
                    int newG = current.g + wait * 5 + 1 + congestionPenalty + predictivePenalty + dirPenalty;
                    
                    if (newG < gScore.getOrDefault(next, Integer.MAX_VALUE)) {
                        gScore.put(next, newG);
                        List<Point> newPath = new ArrayList<>(current.path);
                        for (int w = 0; w < wait; w++) newPath.add(currPt);
                        newPath.add(next);
                        openSet.add(new Node(next, newG, manhattanDistance(next, end), newPath));
                    }
                    break; // If a smaller wait is valid, prefer it.
                }
            }
        }
        return new ArrayList<>(); // No path found
    }

    private void addIfValid(Point from, int toX, int toY, Grid grid, List<Point> moves, boolean[] isStorageCol) {
        if (!grid.isValid(toX, toY)) return;
        TileType fromTile = grid.getTile(from.x, from.y);
        TileType toTile = grid.getTile(toX, toY);

        // Cannot move between two shelves (cannot tunnel through racks)
        if (fromTile == TileType.SHELF && toTile == TileType.SHELF) return;

        moves.add(new Point(toX, toY));
    }

    private int manhattanDistance(Point a, Point b) {
        return Math.abs(a.x - b.x) + Math.abs(a.y - b.y);
    }

    private static class Node {
        Point pos;
        int g, f;
        List<Point> path;
        Node(Point p, int g, double h, List<Point> path) { 
            this.pos = p; this.g = g; this.f = (int)(g + h); 
            this.path = path;
        }
    }
}