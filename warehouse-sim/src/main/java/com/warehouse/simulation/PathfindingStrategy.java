package com.warehouse.simulation;

import com.warehouse.model.Grid;
import java.awt.Point;
import java.util.List;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.BiPredicate;

/**
 * Strategy Pattern interface for pluggable warehouse robot pathfinding algorithms.
 */
public interface PathfindingStrategy {
    List<Point> computePath(Point start, Point end, Grid grid);

    default List<Point> computeAwarePath(
            Point start,
            Point end,
            Grid grid,
            Set<Point> dynamicObstacles,
            BiPredicate<Point, Long> isReserved,
            BiFunction<Point, Long, Integer> congestionCost,
            long startTime
    ) {
        return computePath(start, end, grid);
    }
}
