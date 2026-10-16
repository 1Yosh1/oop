package com.amazonia.simulation;

import com.amazonia.model.Grid;
import com.amazonia.model.Order;
import com.amazonia.model.Robot;
import com.amazonia.model.RobotState;
import com.amazonia.model.TileType;

import java.awt.Point;
import java.util.*;

/**
 * Tracks robot blocked duration.
 * Triggers evasive maneuver vector when robot stuck > 10 ticks.
 */
public class StuckMonitor {
    private final Map<String, Integer> blockedTicks = new HashMap<>();
    private final Map<String, Point> lastPositions = new HashMap<>();
    private static final int STUCK_THRESHOLD = 5;

    /**
     * Updates blocked counters for all robots.
     * Triggers evasion if stuck exceeds threshold.
     */
    public void update(WarehouseController controller) {
        List<Robot> robots = controller.getRobots();
        Grid grid = controller.getGrid();

        for (Robot r : robots) {
            String id = r.getId();
            Point currentPos = new Point(r.getX(), r.getY());
            Point lastPos = lastPositions.get(id);

            if (r.isCharging()) {
                blockedTicks.put(id, 0);
                lastPositions.put(id, currentPos);
                continue;
            }

            // Robot blocked if has target/path or waitTime > 0 and position unchanged
            boolean hasIntent = r.getTarget() != null || !r.getPath().isEmpty() || r.getWaitTime() > 0;
            boolean notMoved = lastPos != null && lastPos.equals(currentPos);

            if (hasIntent && notMoved) {
                int count = blockedTicks.getOrDefault(id, 0) + 1;
                blockedTicks.put(id, count);

                if (count >= 20) {
                    Point emptyTile = findNearestEmptyTile(r, grid, controller);
                    if (emptyTile != null) {
                        r.setX(emptyTile.x);
                        r.setY(emptyTile.y);
                    }
                    blockedTicks.put(id, 0);
                } else if (count > STUCK_THRESHOLD) {
                    r.setState(RobotState.STUCK);
                    triggerEvasiveManeuver(r, grid, controller);
                }
            } else {
                blockedTicks.put(id, 0);
                if (r.getState() == RobotState.STUCK) {
                    r.setState(r.hasLoad() ? RobotState.CARRYING : RobotState.IDLE);
                }
            }

            lastPositions.put(id, currentPos);
        }
    }

    private Point findNearestEmptyTile(Robot r, Grid grid, WarehouseController controller) {
        Point best = null;
        int bestDist = Integer.MAX_VALUE;
        for (int x = 0; x < grid.getWidth(); x++) {
            for (int y = 0; y < grid.getHeight(); y++) {
                if (grid.getTile(x, y) == TileType.EMPTY) {
                    Point p = new Point(x, y);
                    if (!controller.isTileOccupied(p)) {
                        int dist = Math.abs(r.getX() - x) + Math.abs(r.getY() - y);
                        if (dist < bestDist) {
                            bestDist = dist;
                            best = p;
                        }
                    }
                }
            }
        }
        return best;
    }

    /**
     * Finds evasive step and assigns to stuck robot.
     */
    public boolean triggerEvasiveManeuver(Robot r, Grid grid, WarehouseController controller) {
        Point evasiveStep = computeEvasiveStep(r, grid, controller);
        if (evasiveStep != null) {
            List<Point> evasivePath = Collections.singletonList(evasiveStep);
            r.setPath(evasivePath);
            controller.reservePath(evasivePath, controller.getTickCount());
            blockedTicks.put(r.getId(), 0);
            return true;
        }

        if (r.getTarget() != null) {
            Set<Point> obstacles = new HashSet<>();
            for (Robot other : controller.getRobots()) {
                if (other != r) obstacles.add(new Point(other.getX(), other.getY()));
            }
            
            List<Point> newPath = controller.getHighwayManager().computeHighwayPath(
                new Point(r.getX(), r.getY()), r.getTarget(), grid, obstacles,
                (p, t) -> controller.isReserved(p, t),
                (p, t) -> controller.getCongestionPenalty(p, t),
                controller.getTickCount()
            );

            if (!newPath.isEmpty()) {
                r.setPath(newPath);
                controller.reservePath(newPath, controller.getTickCount());
                blockedTicks.put(r.getId(), 0);
                return true;
            }
        }

        if (r.getTarget() != null) {
            controller.getReservedResources().remove(r.getTarget());
        }
        r.setPath(Collections.emptyList());
        r.setTarget(null);
        r.setState(RobotState.IDLE);
        Order o = controller.getRobotAssignments().remove(r.getId());
        if (o != null) {
            controller.getReservedResources().remove(o.getLocation());
            controller.getReservedResources().remove(o.getFinalDestination());
            if (o.getType() == Order.Type.INBOUND) {
                controller.getInboundQueue().add(o);
            } else {
                controller.getOutboundQueue().add(o);
            }
        }
        if (r.hasLoad()) {
            com.amazonia.model.Package p = r.drop();
            Point floorPos = new Point(r.getX(), r.getY());
            controller.getShelfInventory().put(floorPos, p);
            if (o != null) {
                o.setLocation(floorPos);
                controller.getItemLocations().put(o.getItemDescription(), floorPos);
            }
        }
        blockedTicks.put(r.getId(), 0);
        return false;
    }

    /**
     * Calculates evasive step vector to adjacent unoccupied non-shelf tile.
     */
    public Point computeEvasiveStep(Robot r, Grid grid, WarehouseController controller) {
        int[] dx = {0, 0, 1, -1};
        int[] dy = {1, -1, 0, 0};

        List<Point> candidates = new ArrayList<>();
        long nextTick = controller.getTickCount() + 1;

        for (int i = 0; i < 4; i++) {
            int nx = r.getX() + dx[i];
            int ny = r.getY() + dy[i];

            if (!grid.isValid(nx, ny)) continue;
            if (grid.getTile(nx, ny) == TileType.SHELF) continue;

            Point candidate = new Point(nx, ny);
            if (controller.isTileOccupied(candidate)) continue;
            if (controller.isReserved(candidate, nextTick)) continue;

            candidates.add(candidate);
        }

        if (candidates.isEmpty()) {
            // Secondary search: find any valid adjacent step not currently occupied
            for (int i = 0; i < 4; i++) {
                int nx = r.getX() + dx[i];
                int ny = r.getY() + dy[i];
                if (grid.isValid(nx, ny) && grid.getTile(nx, ny) != TileType.SHELF) {
                    Point c = new Point(nx, ny);
                    if (!controller.isTileOccupied(c)) return c;
                }
            }
            return null;
        }

        // Pick neighbor with minimal congestion penalty
        candidates.sort(Comparator.comparingInt(p -> controller.getCongestionPenalty(p, nextTick)));
        return candidates.get(0);
    }

    public boolean isStuck(String robotId) {
        return blockedTicks.getOrDefault(robotId, 0) > STUCK_THRESHOLD;
    }

    public int getBlockedTicks(String robotId) {
        return blockedTicks.getOrDefault(robotId, 0);
    }

    public void reset(String robotId) {
        blockedTicks.put(robotId, 0);
    }

    public void clear() {
        blockedTicks.clear();
        lastPositions.clear();
    }
}
