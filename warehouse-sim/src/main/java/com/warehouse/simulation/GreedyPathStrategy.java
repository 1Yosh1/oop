package com.warehouse.simulation;

import com.warehouse.model.Grid;
import com.warehouse.model.TileType;

import java.awt.Point;
import java.util.*;
import java.util.function.BiFunction;
import java.util.function.BiPredicate;

/**
 * Greedy Best-First Search pathfinding strategy prioritizing heuristic distance to goal.
 * Reuses shared grid primitives from {@link AbstractGridPathfinder}.
 */
public class GreedyPathStrategy extends AbstractGridPathfinder {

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

        PriorityQueue<Node> openSet = new PriorityQueue<>(Comparator.comparingInt(Node::h));
        Set<Point> visited = new HashSet<>();
        Map<Point, Point> cameFrom = new HashMap<>();

        openSet.add(new Node(start, manhattan(start, end)));
        visited.add(start);

        int explored = 0;

        while (!openSet.isEmpty() && explored++ < 10000) {
            Node current = openSet.poll();
            if (current.pos.equals(end)) {
                return reconstructPath(cameFrom, end);
            }

            TileType fromTile = grid.getTile(current.pos.x, current.pos.y);

            for (int i = 0; i < 4; i++) {
                int nx = current.pos.x + DX[i];
                int ny = current.pos.y + DY[i];
                if (!grid.isValid(nx, ny)) continue;

                Point next = new Point(nx, ny);
                if (visited.contains(next)) continue;

                TileType toTile = grid.getTile(nx, ny);
                if (isBlockedByStructure(fromTile, toTile, next, end)) continue;

                visited.add(next);
                cameFrom.put(next, current.pos);
                int penalty = (dynamicObstacles != null && dynamicObstacles.contains(next) && !next.equals(end)) ? 25 : 0;
                openSet.add(new Node(next, manhattan(next, end) + penalty));
            }
        }
        return new ArrayList<>();
    }

    private record Node(Point pos, int h) {}
}
