package com.warehouse.simulation;

import com.warehouse.model.Grid;
import com.warehouse.model.TileType;

import java.awt.Point;
import java.util.*;
import java.util.function.BiFunction;
import java.util.function.BiPredicate;

/**
 * Bidirectional obstacle-avoiding A* pathfinding strategy without one-way aisle penalties.
 * Reuses shared grid primitives from {@link AbstractGridPathfinder}.
 */
public class AStarStrategy extends AbstractGridPathfinder {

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

        PriorityQueue<Node> openSet = new PriorityQueue<>(Comparator.comparingInt(Node::f));
        Map<Point, Integer> gScore = new HashMap<>();
        Map<Point, Point> cameFrom = new HashMap<>();

        openSet.add(new Node(start, 0, manhattan(start, end), 0));
        gScore.put(start, 0);

        int explored = 0;

        while (!openSet.isEmpty() && explored++ < 14000) {
            Node current = openSet.poll();
            if (current.pos.equals(end)) {
                return reconstructPath(cameFrom, end);
            }
            if (current.g > gScore.getOrDefault(current.pos, Integer.MAX_VALUE)) {
                continue;
            }

            TileType fromTile = grid.getTile(current.pos.x, current.pos.y);

            for (int i = 0; i < 4; i++) {
                int nx = current.pos.x + DX[i];
                int ny = current.pos.y + DY[i];
                if (!grid.isValid(nx, ny)) continue;

                Point next = new Point(nx, ny);
                TileType toTile = grid.getTile(nx, ny);
                if (isBlockedByStructure(fromTile, toTile, next, end)) continue;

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

    private record Node(Point pos, int g, int f, int steps) {}
}
