package com.amazonia.des;

import java.awt.Point;
import java.util.*;

/**
 * Dynamic dock allocator.
 * Distributes orders across all available docks using shortest wait and least loaded policy.
 */
public class DockDispatcher {
    private final Map<Point, CapacityResource> dockResources = new HashMap<>();
    private final Map<Point, Integer> pendingAssignments = new HashMap<>();
    private int roundRobinCursor = 0;

    public synchronized void registerDock(Point location, int capacity) {
        dockResources.put(location, new CapacityResource("DOCK-" + location.x + ":" + location.y, capacity));
        pendingAssignments.putIfAbsent(location, 0);
    }

    public synchronized void clear() {
        dockResources.values().forEach(CapacityResource::reset);
        pendingAssignments.clear();
        roundRobinCursor = 0;
    }

    public synchronized Point selectBestDock(List<Point> candidateDocks, Point origin) {
        if (candidateDocks == null || candidateDocks.isEmpty()) return null;
        if (candidateDocks.size() == 1) return candidateDocks.get(0);

        Point best = null;
        double minScore = Double.MAX_VALUE;

        for (Point dock : candidateDocks) {
            int queue = pendingAssignments.getOrDefault(dock, 0);
            CapacityResource res = dockResources.get(dock);
            if (res != null) queue += res.getQueueLength();

            double dist = origin != null ? (Math.abs(origin.x - dock.x) + Math.abs(origin.y - dock.y)) : 0;
            double score = (queue * 30.0) + dist;

            if (score < minScore) {
                minScore = score;
                best = dock;
            }
        }

        if (best == null) {
            best = candidateDocks.get((roundRobinCursor++) % candidateDocks.size());
        }

        pendingAssignments.put(best, pendingAssignments.getOrDefault(best, 0) + 1);
        return best;
    }

    public synchronized void completeDockUsage(Point dock) {
        if (dock == null) return;
        int cur = pendingAssignments.getOrDefault(dock, 0);
        if (cur > 0) pendingAssignments.put(dock, cur - 1);
        CapacityResource res = dockResources.get(dock);
        if (res != null) res.release(null);
    }
}
