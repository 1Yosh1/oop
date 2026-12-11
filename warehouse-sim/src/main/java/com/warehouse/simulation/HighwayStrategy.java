package com.warehouse.simulation;

import com.warehouse.model.Grid;
import com.warehouse.model.TileType;

import java.awt.Point;
import java.util.*;
import java.util.function.BiFunction;
import java.util.function.BiPredicate;

/**
 * One-Way Aisle Highway A* pathfinder with strict shelf/dock obstacle avoidance,
 * directional dock-apron rotary exits (preventing head-on dock jams), and predictive congestion costs.
 */
public class HighwayStrategy implements PathfindingStrategy {
    private boolean[] isStorageColumn;
    private Grid analyzedGrid;
    private boolean initialized = false;

    @Override
    public List<Point> computePath(Point start, Point end, Grid grid) {
        return computeHighwayPath(start, end, grid, Collections.emptySet(), (p, t) -> false, (p, t) -> 0, 0L);
    }

    @Override
    public List<Point> computeAwarePath(Point start, Point end, Grid grid, Set<Point> dynamicObstacles,
                                        BiPredicate<Point, Long> isReserved,
                                        BiFunction<Point, Long, Integer> congestionCost, long startTime) {
        return computeHighwayPath(start, end, grid, dynamicObstacles, isReserved, congestionCost, startTime);
    }

    public void analyzeMap(Grid grid) {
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

    public List<Point> computeHighwayPath(Point start, Point end, Grid grid, Set<Point> obstacles,
                                          BiPredicate<Point, Long> isReserved,
                                          BiFunction<Point, Long, Integer> congestionCost, long startTime) {
        if (!initialized || analyzedGrid != grid || isStorageColumn == null || isStorageColumn.length != grid.getWidth()) {
            analyzeMap(grid);
        }
        if (start.equals(end)) return new ArrayList<>();

        PriorityQueue<Node> openSet = new PriorityQueue<>(Comparator.comparingInt(n -> n.f));
        Map<Point, Integer> gScore = new HashMap<>();
        Map<Point, Point> cameFrom = new HashMap<>();

        openSet.add(new Node(start, 0, manhattanDistance(start, end)));
        gScore.put(start, 0);

        int[] dx = {0, 0, 1, -1};
        int[] dy = {-1, 1, 0, 0};
        int nodesExplored = 0;

        while (!openSet.isEmpty() && nodesExplored++ < 14000) {
            Node current = openSet.poll();
            Point currPt = current.pos;

            if (currPt.equals(end)) {
                return reconstruct(cameFrom, end);
            }
            if (current.g > gScore.getOrDefault(currPt, Integer.MAX_VALUE)) {
                continue;
            }

            TileType fromTile = grid.getTile(currPt.x, currPt.y);

            for (int i = 0; i < 4; i++) {
                int nx = currPt.x + dx[i];
                int ny = currPt.y + dy[i];
                if (!grid.isValid(nx, ny)) continue;

                Point next = new Point(nx, ny);
                TileType toTile = grid.getTile(nx, ny);

                // 1. Strict Shelf Obstacle: only enter a shelf if it is the exact target destination
                if (toTile == TileType.SHELF && !next.equals(end)) continue;
                if (fromTile == TileType.SHELF && toTile == TileType.SHELF) continue;

                // 2. Strict Station Apron Rule: never cut THROUGH non-destination docks or chargers
                if (!next.equals(end)) {
                    if (toTile == TileType.INBOUND_DOCK || toTile == TileType.OUTBOUND_DOCK || toTile == TileType.CHARGING_STATION) {
                        continue;
                    }
                }

                // 3. One-Way Dock & Charger Rotary Penalty (separates entry lane from exit lane!)
                int rotaryPenalty = 0;
                if (fromTile == TileType.INBOUND_DOCK && next.x == currPt.x + 1 && next.y == currPt.y) {
                    // Exiting West Inbound Dock: prefer stepping South/North along x=0 first if free, leaving (1,y) clear for arrivals!
                    rotaryPenalty = 14;
                } else if (fromTile == TileType.OUTBOUND_DOCK && next.x == currPt.x - 1 && next.y == currPt.y) {
                    // Exiting East Outbound Dock: prefer stepping South/North along x=W-1 first, leaving (W-2,y) clear for arrivals!
                    rotaryPenalty = 14;
                } else if (toTile == TileType.INBOUND_DOCK && next.equals(end) && currPt.x == 0) {
                    // Entering West Inbound Dock: prefer approaching straight from East (1, y) rather than vertically along x=0
                    rotaryPenalty = 8;
                } else if (toTile == TileType.OUTBOUND_DOCK && next.equals(end) && currPt.x == grid.getWidth() - 1) {
                    // Entering East Outbound Dock: prefer approaching straight from West (W-2, y)
                    rotaryPenalty = 8;
                }

                // 4. One-Way Aisle Directional Rule
                int dirPenalty = 0;
                boolean isAisle = !isStorageColumn[currPt.x] &&
                        ((currPt.x > 0 && isStorageColumn[currPt.x - 1]) || (currPt.x < grid.getWidth() - 1 && isStorageColumn[currPt.x + 1]));
                if (isAisle && toTile != TileType.SHELF) {
                    boolean southbound = (currPt.x % 2 == 0);
                    if (southbound && next.y < currPt.y) dirPenalty = 15;
                    if (!southbound && next.y > currPt.y) dirPenalty = 15;
                }

                // 5. Dynamic Congestion & Reservation Awareness
                int obstaclePenalty = (obstacles != null && obstacles.contains(next) && !next.equals(end)) ? 45 : 0;
                long arrivalTime = startTime + current.steps + 1;
                int predictivePenalty = (congestionCost != null) ? congestionCost.apply(next, arrivalTime) : 0;

                int newG = current.g + 1 + rotaryPenalty + dirPenalty + obstaclePenalty + predictivePenalty;
                if (newG < gScore.getOrDefault(next, Integer.MAX_VALUE)) {
                    cameFrom.put(next, currPt);
                    gScore.put(next, newG);
                    openSet.add(new Node(next, newG, newG + manhattanDistance(next, end), current.steps + 1));
                }
            }
        }
        return new ArrayList<>();
    }

    private List<Point> reconstruct(Map<Point, Point> cameFrom, Point end) {
        LinkedList<Point> path = new LinkedList<>();
        Point cur = end;
        while (cameFrom.containsKey(cur)) {
            path.addFirst(cur);
            cur = cameFrom.get(cur);
        }
        return path;
    }

    private int manhattanDistance(Point a, Point b) {
        return Math.abs(a.x - b.x) + Math.abs(a.y - b.y);
    }

    private static class Node {
        final Point pos;
        final int g;
        final int f;
        final int steps;

        Node(Point pos, int g, int h) {
            this(pos, g, g + h, 0);
        }

        Node(Point pos, int g, int f, int steps) {
            this.pos = pos;
            this.g = g;
            this.f = f;
            this.steps = steps;
        }
    }
}
