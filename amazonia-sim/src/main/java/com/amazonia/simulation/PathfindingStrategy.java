package com.amazonia.simulation;

import com.amazonia.model.Grid;
import java.awt.Point;
import java.util.List;

public interface PathfindingStrategy {
    List<Point> computePath(Point start, Point end, Grid grid);
}