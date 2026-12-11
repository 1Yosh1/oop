package com.warehouse.simulation;

import com.warehouse.model.Grid;
import com.warehouse.model.Order;
import com.warehouse.model.Robot;
import com.warehouse.model.RobotState;
import com.warehouse.model.TileType;

import java.awt.Point;
import java.util.*;

/**
 * Monitors consecutive stationary blocked ticks per robot and executes evasive step
 * maneuvers or dynamic path recovery according to {@link SimulationConfig.CollisionMode}.
 */
public class StuckMonitor {
    private final Map<String, Integer> blockedTicks = new HashMap<>();
    private final Map<String, Point> lastPositions = new HashMap<>();
    private static final int STUCK_THRESHOLD = 5;

    public void update(WarehouseController controller) {
        List<Robot> robots = controller.getRobots();
        Grid grid = controller.getGrid();
        boolean allowEmergencyHop = controller.getConfig().getCollisionMode() == SimulationConfig.CollisionMode.SMART_EVASION;

        for (Robot r : robots) {
            String id = r.getId();
            Point currentPos = new Point(r.getX(), r.getY());
            Point lastPos = lastPositions.get(id);

            if (r.isCharging() || r.getState() == RobotState.CRASHED) {
                blockedTicks.put(id, 0);
                lastPositions.put(id, currentPos);
                continue;
            }

            boolean hasIntent = r.getTarget() != null || !r.getPath().isEmpty() || r.getWaitTime() > 0;
            boolean notMoved = lastPos != null && lastPos.equals(currentPos);

            if (hasIntent && notMoved) {
                int count = blockedTicks.getOrDefault(id, 0) + 1;
                blockedTicks.put(id, count);

                if (allowEmergencyHop && count >= 20) {
                    Point emptyTile = findNearestEmptyTile(r, grid, controller);
                    if (emptyTile != null) {
                        r.setX(emptyTile.x);
                        r.setY(emptyTile.y);
                        // Clear stale path so TrafficManager cleanly recomputes path to target next tick
                        r.setPath(Collections.emptyList());
                        controller.getMetricsCollector().logSystem(
                                controller.getTickCount(),
                                MetricsCollector.EventType.DEADLOCK_RESOLVED,
                                "Emergency deadlock hop to " + emptyTile.x + "," + emptyTile.y,
                                emptyTile,
                                r.getId()
                        );
                    }
                    blockedTicks.put(id, 0);
                    restoreOperationalState(r, controller);
                } else if (count > STUCK_THRESHOLD) {
                    r.setState(RobotState.STUCK);
                    triggerEvasiveManeuver(r, grid, controller);
                }
            } else {
                blockedTicks.put(id, 0);
                if (r.getState() == RobotState.STUCK) {
                    restoreOperationalState(r, controller);
                }
            }

            lastPositions.put(id, currentPos);
        }
    }

    private void restoreOperationalState(Robot r, WarehouseController controller) {
        Order assigned = controller.getOrderForRobot(r.getId());
        if (assigned != null) {
            if (assigned.getType() == Order.Type.INBOUND) {
                r.setState(r.hasLoad() ? RobotState.STOWING : RobotState.RECEIVING);
            } else {
                r.setState(r.hasLoad() ? RobotState.SHIPPING : RobotState.PICKING);
            }
        } else {
            r.setState(r.hasLoad() ? RobotState.CARRYING : RobotState.IDLE);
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

    public boolean triggerEvasiveManeuver(Robot r, Grid grid, WarehouseController controller) {
        Point evasiveStep = computeEvasiveStep(r, grid, controller);
        if (evasiveStep != null) {
            List<Point> evasivePath = new ArrayList<>();
            evasivePath.add(evasiveStep);
            // Append path from evasiveStep directly to target so robot never stalls after 1 evasive tile
            if (r.getTarget() != null && !evasiveStep.equals(r.getTarget())) {
                Set<Point> obstacles = new HashSet<>();
                for (Robot other : controller.getRobots()) {
                    if (other != r) obstacles.add(new Point(other.getX(), other.getY()));
                }
                List<Point> followUp = controller.computePath(evasiveStep, r.getTarget(), obstacles);
                if (!followUp.isEmpty()) {
                    evasivePath.addAll(followUp);
                }
            }
            r.setPath(evasivePath);
            controller.reservePath(evasivePath, controller.getTickCount(), r.getId());
            blockedTicks.put(r.getId(), 0);
            return true;
        }

        if (r.getTarget() != null) {
            Set<Point> obstacles = new HashSet<>();
            for (Robot other : controller.getRobots()) {
                if (other != r) obstacles.add(new Point(other.getX(), other.getY()));
            }

            List<Point> newPath = controller.computePath(new Point(r.getX(), r.getY()), r.getTarget(), obstacles);
            if (!newPath.isEmpty()) {
                r.setPath(newPath);
                controller.reservePath(newPath, controller.getTickCount(), r.getId());
                blockedTicks.put(r.getId(), 0);
                return true;
            }

            // If target is still topologically reachable when congestion clears, wait patiently rather than dropping payload!
            if (controller.getTrafficManager().canReach(new Point(r.getX(), r.getY()), r.getTarget())) {
                return false;
            }
        }

        // Only release mission if target is topologically unreachable (e.g. walled off by floor edit)
        Order o = controller.clearRobotAssignment(r.getId());
        if (r.getTarget() != null) {
            controller.releaseResource(r.getTarget());
        }
        r.setPath(Collections.emptyList());
        r.setTarget(null);
        if (o != null) {
            controller.releaseResource(o.getLocation());
            if (r.hasLoad()) {
                com.warehouse.model.Package p = r.drop();
                if (o.getType() == Order.Type.OUTBOUND && o.getLocation() != null) {
                    controller.storeItemOnShelf(o.getLocation(), o.getItemDescription(), p);
                }
            }
            controller.requeueOrder(o);
        }
        r.setState(RobotState.IDLE);
        blockedTicks.put(r.getId(), 0);
        return false;
    }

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
