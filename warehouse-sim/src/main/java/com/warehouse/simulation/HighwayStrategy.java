package com.warehouse.simulation;

import com.warehouse.model.Grid;
import com.warehouse.model.TileType;

import java.awt.Point;
import java.util.*;
import java.util.function.BiFunction;
import java.util.function.BiPredicate;

/**
 * One-Way Aisle Highway A* pathfinder with strict shelf/dock obstacle avoidance,
 * directional dock-apron rotary exits, and predictive congestion costs.
 * Reuses shared grid primitives from {@link AbstractGridPathfinder}.
 */
public class HighwayStrategy extends AbstractGridPathfinder {
    private boolean[] isStorageColumn;
    private Grid analyzedGrid;
    private boolean initialized = false;

    @Override
    public List<Point> computeAwarePath(Point start, Point end, Grid grid, Set<Point> dynamicObstacles,
                                        BiPredicate<Point, Long> isReserved,
                                        BiFunction<Point, Long, Integer> congestionCost, long startTime) {
        return computeHighwayPath(start, end, grid, dynamicObstacles, isReserved, congestionCost, startTime);
    }

    public synchronized void analyzeMap(Grid grid) {
        int width = grid.getWidth();
        int height = grid.getHeight();
        isStorageColumn = new boolean[width];
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                if (grid.getTile(x, y) == TileType.SHELF) {
                    isStorageColumn[x] = true;
                    break;
                }
            }
        }
        analyzedGrid = grid;
        initialized = true;
    }

    public synchronized List<Point> computeHighwayPath(Point start, Point end, Grid grid, Set<Point> obstacles,
                                          BiPredicate<Point, Long> isReserved,
                                          BiFunction<Point, Long, Integer> congestionCost, long startTime) {
        if (!initialized || analyzedGrid != grid || isStorageColumn == null || isStorageColumn.length != grid.getWidth()) {
            analyzeMap(grid);
        }
        if (start.equals(end)) return new ArrayList<>();

        PriorityQueue<Node> openSet = new PriorityQueue<>(Comparator.comparingInt(Node::f));
        Map<Point, Integer> gScore = new HashMap<>();
        Map<Point, Point> cameFrom = new HashMap<>();

        openSet.add(new Node(start, 0, manhattan(start, end), 0));
        gScore.put(start, 0);

        int nodesExplored = 0;

        while (!openSet.isEmpty() && nodesExplored++ < 14000) {
            Node current = openSet.poll();
            Point currPt = current.pos;

            if (currPt.equals(end)) {
                return reconstructPath(cameFrom, end);
            }
            if (current.g > gScore.getOrDefault(currPt, Integer.MAX_VALUE)) {
                continue;
            }

            TileType fromTile = grid.getTile(currPt.x, currPt.y);

            for (int i = 0; i < 4; i++) {
                int nx = currPt.x + DX[i];
                int ny = currPt.y + DY[i];
                if (!grid.isValid(nx, ny)) continue;

                Point next = new Point(nx, ny);
                TileType toTile = grid.getTile(nx, ny);
                if (isBlockedByStructure(fromTile, toTile, next, end)) continue;

                int rotaryPenalty = 0;
                if (fromTile == TileType.INBOUND_DOCK && next.x == currPt.x + 1 && next.y == currPt.y) {
                    rotaryPenalty = 14;
                } else if (fromTile == TileType.OUTBOUND_DOCK && next.x == currPt.x - 1 && next.y == currPt.y) {
                    rotaryPenalty = 14;
                } else if (toTile == TileType.INBOUND_DOCK && next.equals(end) && currPt.x == 0) {
                    rotaryPenalty = 8;
                } else if (toTile == TileType.OUTBOUND_DOCK && next.equals(end) && currPt.x == grid.getWidth() - 1) {
                    rotaryPenalty = 8;
                }

                int dirPenalty = 0;
                boolean isAisle = !isStorageColumn[currPt.x] &&
                        ((currPt.x > 0 && isStorageColumn[currPt.x - 1]) || (currPt.x < grid.getWidth() - 1 && isStorageColumn[currPt.x + 1]));
                if (isAisle && toTile != TileType.SHELF) {
                    boolean southbound = (currPt.x % 2 == 0);
                    if (southbound && next.y < currPt.y) dirPenalty = 15;
                    if (!southbound && next.y > currPt.y) dirPenalty = 15;
                }

                int obstaclePenalty = (obstacles != null && obstacles.contains(next) && !next.equals(end)) ? 45 : 0;
                long arrivalTime = startTime + current.steps + 1;
                int predictivePenalty = (congestionCost != null) ? congestionCost.apply(next, arrivalTime) : 0;

                int newG = current.g + 1 + rotaryPenalty + dirPenalty + obstaclePenalty + predictivePenalty;
                if (newG < gScore.getOrDefault(next, Integer.MAX_VALUE)) {
                    cameFrom.put(next, currPt);
                    gScore.put(next, newG);
                    openSet.add(new Node(next, newG, newG + manhattan(next, end), current.steps + 1));
                }
            }
        }
        return new ArrayList<>();
    }

    private record Node(Point pos, int g, int f, int steps) {}
}
