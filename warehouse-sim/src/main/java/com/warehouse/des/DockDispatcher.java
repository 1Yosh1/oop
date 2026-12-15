package com.warehouse.des;

import com.warehouse.model.DockStation;

import java.awt.Point;
import java.util.*;

/**
 * Dynamic capacity-aware dock allocator delegating directly to each {@link DockStation}'s
 * composed {@link CapacityResource} to enforce bounded concurrent robot admission per dock.
 */
public class DockDispatcher {
    private final Map<Point, CapacityResource> dockResources = new HashMap<>();
    private final Map<Point, Integer> pendingAssignments = new HashMap<>();
    private int roundRobinCursor = 0;

    /**
     * Registers a domain {@link DockStation} so its own composed {@link CapacityResource}
     * governs live admission control without duplicating resource objects.
     */
    public synchronized void registerStation(DockStation station) {
        if (station == null) return;
        Point location = station.getPosition().toPoint();
        dockResources.put(location, station.getResource());
        pendingAssignments.putIfAbsent(location, 0);
    }

    public synchronized void registerDock(Point location, int capacity) {
        Point key = new Point(location);
        dockResources.put(key, new CapacityResource("DOCK-" + key.x + ":" + key.y, capacity));
        pendingAssignments.putIfAbsent(key, 0);
    }

    public synchronized void clear() {
        dockResources.values().forEach(CapacityResource::reset);
        dockResources.clear();
        pendingAssignments.clear();
        roundRobinCursor = 0;
    }

    /**
     * Selects the best dock that currently has free admission capacity (active < maxCapacity).
     * Returns null if every candidate dock is currently full, preventing visual dock pile-ups.
     */
    public synchronized Point selectAvailableDock(List<Point> candidateDocks, Point origin, SimContext ctx, String requesterId) {
        if (candidateDocks == null || candidateDocks.isEmpty()) return null;

        Point best = null;
        double minScore = Double.MAX_VALUE;

        for (Point dock : candidateDocks) {
            CapacityResource res = dockResources.get(dock);
            int maxCap = (res != null) ? res.getCapacity() : 2;
            int active = pendingAssignments.getOrDefault(dock, 0);
            if (active >= maxCap) {
                continue;
            }

            double dist = origin != null ? (Math.abs(origin.x - dock.x) + Math.abs(origin.y - dock.y)) : 0;
            double score = (active * 35.0) + dist;
            if (score < minScore) {
                minScore = score;
                best = dock;
            }
        }

        if (best != null) {
            pendingAssignments.put(best, pendingAssignments.getOrDefault(best, 0) + 1);
            CapacityResource res = dockResources.get(best);
            if (res != null) {
                res.acquire(requesterId != null ? requesterId : "SYS", ctx, c -> {});
            }
        }
        return best;
    }

    /**
     * Selects least-loaded dock (unbounded fallback used when pre-planning or benchmarking).
     */
    public synchronized Point selectBestDock(List<Point> candidateDocks, Point origin) {
        if (candidateDocks == null || candidateDocks.isEmpty()) return null;
        if (candidateDocks.size() == 1) {
            Point only = candidateDocks.get(0);
            pendingAssignments.put(only, pendingAssignments.getOrDefault(only, 0) + 1);
            return only;
        }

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
        completeDockUsage(dock, null);
    }

    public synchronized void completeDockUsage(Point dock, SimContext ctx) {
        if (dock == null) return;
        int cur = pendingAssignments.getOrDefault(dock, 0);
        if (cur > 0) pendingAssignments.put(dock, cur - 1);
        CapacityResource res = dockResources.get(dock);
        if (res != null) res.release(ctx);
    }

    public synchronized int getActiveLoad(Point dock) {
        return pendingAssignments.getOrDefault(dock, 0);
    }

    public synchronized int getTotalActiveDockLoad() {
        return pendingAssignments.values().stream().mapToInt(Integer::intValue).sum();
    }

    public synchronized int getTotalQueuedRequests() {
        return dockResources.values().stream().mapToInt(CapacityResource::getQueueLength).sum();
    }
}
