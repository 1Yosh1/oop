package com.warehouse.simulation;

import com.warehouse.model.Grid;
import com.warehouse.model.TileType;

import java.awt.Point;
import java.util.*;
import java.util.function.BiFunction;
import java.util.function.BiPredicate;

/**
 * Bidirectional obstacle-avoiding A* pathfinding strategy without one-way aisle penalties.
 * Still enforces physical shelf, dock, and charger collision boundaries.
 */
public class AStarStrategy implements PathfindingStrategy {

    @Override
    public List<Point> computePath(Point start, Point end, Grid grid) {
        return computeAwarePath(start, end, grid, Collections.emptySet(), (p, t) -> false, (p, t) -> 0, 0L);
    }

    @Override
    public List<Point> computeAwarePath(
            Point start,
            Point end,
            Grid grid,
            Set<Point> dynamicObstacles,
            BiPredicate<Point, Long> isReserved,
            BiFunction<Point, Long, Integer> congestionCost,
            long startTime
    ) {
        if (start.equals(end)) return new ArrayList<>();

        PriorityQueue<Node> openSet = new PriorityQueue<>(Comparator.comparingInt(n -> n.f));
        Map<Point, Integer> gScore = new HashMap<>();
        Map<Point, Point> cameFrom = new HashMap<>();

        openSet.add(new Node(start, 0, manhattan(start, end), 0));
        gScore.put(start, 0);

        int[] dx = {0, 0, 1, -1};
        int[] dy = {-1, 1, 0, 0};
        int explored = 0;

        while (!openSet.isEmpty() && explored++ < 14000) {
            Node current = openSet.poll();
            if (current.pos.equals(end)) {
                return reconstruct(cameFrom, end);
            }
            if (current.g > gScore.getOrDefault(current.pos, Integer.MAX_VALUE)) {
                continue;
            }

            TileType fromTile = grid.getTile(current.pos.x, current.pos.y);

            for (int i = 0; i < 4; i++) {
                int nx = current.pos.x + dx[i];
                int ny = current.pos.y + dy[i];
                if (!grid.isValid(nx, ny)) continue;

                Point next = new Point(nx, ny);
                TileType toTile = grid.getTile(nx, ny);

                if (toTile == TileType.SHELF && !next.equals(end)) continue;
                if (fromTile == TileType.SHELF && toTile == TileType.SHELF) continue;
                if (!next.equals(end) && (toTile == TileType.INBOUND_DOCK
                        || toTile == TileType.OUTBOUND_DOCK
                        || toTile == TileType.CHARGING_STATION)) {
                    continue;
                }

                int obstaclePenalty = (dynamicObstacles != null && dynamicObstacles.contains(next) && !next.equals(end)) ? 40 : 0;
                int predictivePenalty = (congestionCost != null) ? congestionCost.apply(next, startTime + current.steps + 1) : 0;

                int tentativeG = current.g + 1 + obstaclePenalty + predictivePenalty;
                if (tentativeG < gScore.getOrDefault(next, Integer.MAX_VALUE)) {
                    cameFrom.put(next, current.pos);
                    gScore.put(next, tentativeG);
                    openSet.add(new Node(next, tentativeG, tentativeG + manhattan(next, end), current.steps + 1));
                }
            }
        }
        return new ArrayList<>();
    }

    private List<Point> reconstruct(Map<Point, Point> cameFrom, Point current) {
        LinkedList<Point> path = new LinkedList<>();
        Point cursor = current;
        while (cameFrom.containsKey(cursor)) {
            path.addFirst(cursor);
            cursor = cameFrom.get(cursor);
        }
        return path;
    }

    private int manhattan(Point a, Point b) {
        return Math.abs(a.x - b.x) + Math.abs(a.y - b.y);
    }

    private record Node(Point pos, int g, int f, int steps) {}
}
