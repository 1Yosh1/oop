package com.warehouse.simulation;

import com.warehouse.des.SimulationEngine;
import com.warehouse.des.events.TaskStartEvent;
import com.warehouse.model.*;
import com.warehouse.model.Package;

import java.awt.Point;
import java.util.*;

/**
 * DES Task & Charging Dispatcher using encapsulated {@link WarehouseController} domain methods
 * and executing concrete {@link PickTaskCommand} / {@link StowTaskCommand} commands in production.
 */
public class Dispatcher {
    private final WarehouseController controller;

    public Dispatcher(WarehouseController controller) {
        this.controller = controller;
    }

    public void processSmartDispatcher() {
        List<Robot> robots = controller.getRobots();
        SimulationConfig config = controller.getConfig();
        int totalPendingOrders = controller.getInboundQueue().size() + controller.getOutboundQueue().size();

        // 0. Surge Preemption: wake opportunistic charger >= 82% if urgent orders are waiting
        List<Robot> idleRobots = collectAvailableIdleRobots(robots);
        if (idleRobots.isEmpty() && totalPendingOrders > 5) {
            for (Robot r : robots) {
                if (r.isCharging() && r.getBatteryLevel() >= 82.0) {
                    r.setState(RobotState.IDLE);
                    controller.releaseResource(new Point(r.getX(), r.getY()));
                    r.setTarget(null);
                    idleRobots.add(r);
                    break;
                }
            }
        }

        if (idleRobots.isEmpty()) return;

        // 1. Smart 3-Tier Battery & Charger Management
        double lowBattThreshold = config.getLowBatteryThreshold();
        double oppBattThreshold = config.getOpportunisticChargeThreshold();

        List<Robot> robotsToCharge = new ArrayList<>();
        List<Robot> availableWorkers = new ArrayList<>();
        for (Robot r : idleRobots) {
            if (r.getBatteryLevel() < lowBattThreshold) {
                robotsToCharge.add(r);
            } else {
                availableWorkers.add(r);
            }
        }

        robotsToCharge.sort(Comparator.comparingDouble(Robot::getBatteryLevel));
        for (Robot r : robotsToCharge) {
            sendToCharge(r);
        }

        long freeChargers = controller.getChargers().stream()
                .filter(c -> !controller.isResourceReserved(c) && !controller.isTileOccupied(c))
                .count();
        if (freeChargers > Math.max(2, controller.getChargers().size() / 4)
                && (availableWorkers.size() > totalPendingOrders + 2 || (totalPendingOrders == 0 && !availableWorkers.isEmpty()))) {
            availableWorkers.sort(Comparator.comparingDouble(Robot::getBatteryLevel));
            for (Robot r : new ArrayList<>(availableWorkers)) {
                if (r.getBatteryLevel() < oppBattThreshold && freeChargers > 2) {
                    if (sendToCharge(r)) {
                        availableWorkers.remove(r);
                        freeChargers--;
                    }
                }
            }
        }

        if ((controller.getInboundQueue().isEmpty() && controller.getOutboundQueue().isEmpty()) || availableWorkers.isEmpty()) {
            return;
        }

        // 2. Interleaved Fair Dispatch (1 Outbound <-> 1 Inbound) via DES TaskStartEvents & TaskCommands
        boolean tryOutboundFirst = (controller.getTickCount() % 2 == 0);
        int maxIterations = availableWorkers.size() * 2 + 4;

        while (!availableWorkers.isEmpty()
                && (!controller.getInboundQueue().isEmpty() || !controller.getOutboundQueue().isEmpty())
                && maxIterations-- > 0) {
            boolean dispatchedAny = false;
            if (tryOutboundFirst) {
                dispatchedAny |= tryDispatchOneOutbound(availableWorkers);
                if (!availableWorkers.isEmpty()) dispatchedAny |= tryDispatchOneInbound(availableWorkers);
            } else {
                dispatchedAny |= tryDispatchOneInbound(availableWorkers);
                if (!availableWorkers.isEmpty()) dispatchedAny |= tryDispatchOneOutbound(availableWorkers);
            }
            if (!dispatchedAny) break;
        }
    }

    private List<Robot> collectAvailableIdleRobots(List<Robot> robots) {
        List<Robot> idle = new ArrayList<>();
        for (Robot r : robots) {
            if (r.isIdle() && !r.isCharging() && !r.hasLoad()
                    && !controller.hasActiveAssignment(r.getId())
                    && !controller.isHeadingToCharger(r)) {
                idle.add(r);
            }
        }
        return idle;
    }

    private boolean tryDispatchOneInbound(List<Robot> availableWorkers) {
        List<Point> inboundDocks = controller.getInboundDocks();
        if (controller.getInboundQueue().isEmpty() || availableWorkers.isEmpty() || inboundDocks.isEmpty()) return false;

        Order nextOrder = controller.peekInboundOrder();
        if (nextOrder == null) return false;

        SimulationEngine engine = controller.getSimulationEngine();
        Point referencePt = new Point(availableWorkers.get(0).getX(), availableWorkers.get(0).getY());
        Point dock = controller.getDockDispatcher().selectAvailableDock(inboundDocks, referencePt, engine, "DISPATCH-IN");
        if (dock == null) return false;

        Point shelf = findReachableShelf(nextOrder.getPackage(), dock);
        if (shelf == null) {
            controller.getDockDispatcher().completeDockUsage(dock, engine);
            return false;
        }

        Robot worker = findReachableWinner(availableWorkers, dock, nextOrder);
        if (worker == null) {
            controller.getDockDispatcher().completeDockUsage(dock, engine);
            return false;
        }

        controller.releaseNonOrderTarget(worker);
        boolean atDock = (worker.getX() == dock.x && worker.getY() == dock.y);
        if (atDock || controller.getTrafficManager().assignRoute(worker, dock)) {
            Order order = controller.pollInboundOrder();
            availableWorkers.remove(worker);
            controller.reserveResource(shelf);
            controller.assignOrderToRobot(worker.getId(), order);
            controller.recordInboundDockAllocation(worker.getId(), dock);
            order.setLocation(shelf);

            engine.schedule(new TaskStartEvent(
                    engine.getCurrentTime(), 1, engine.nextSequenceId(), worker, order,
                    (w, ord) -> {
                        w.startReceiving(dock);
                        if (atDock) w.setPath(Collections.emptyList());
                        controller.ensureRobotScheduled(w);
                        controller.getMetricsCollector().log(
                                controller.getTickCount(),
                                MetricsCollector.EventType.ROBOT_DISPATCHED,
                                ord, dock, w.getId()
                        );
                    }
            ));
            return true;
        } else {
            controller.getDockDispatcher().completeDockUsage(dock, engine);
            return false;
        }
    }

    private boolean tryDispatchOneOutbound(List<Robot> availableWorkers) {
        List<Point> outboundDocks = controller.getOutboundDocks();
        if (controller.getOutboundQueue().isEmpty() || availableWorkers.isEmpty() || outboundDocks.isEmpty()) return false;

        int maxTotalOutboundInFlight = Math.max(4, outboundDocks.size() * controller.getConfig().getDockCapacity() + 4);
        long currentOutboundInFlight = controller.getRobotAssignments().values().stream()
                .filter(o -> o.getType() == Order.Type.OUTBOUND)
                .count();
        if (currentOutboundInFlight >= maxTotalOutboundInFlight) return false;

        List<Order> deferred = new ArrayList<>();
        boolean dispatched = false;

        int inspectLimit = Math.min(controller.getOutboundQueue().size(), 15);
        while (!controller.getOutboundQueue().isEmpty() && inspectLimit-- > 0) {
            Order order = controller.pollOutboundOrder();
            Point shelfLocation = controller.locateItem(order.getItemDescription());
            if (shelfLocation == null) shelfLocation = order.getLocation();

            if (shelfLocation == null || !controller.getShelfInventory().containsKey(shelfLocation)
                    || controller.isResourceReserved(shelfLocation)) {
                deferred.add(order);
                continue;
            }

            Robot worker = findReachableWinner(availableWorkers, shelfLocation, order);
            if (worker == null) {
                deferred.add(order);
                continue;
            }

            controller.releaseNonOrderTarget(worker);
            Point finalShelf = shelfLocation;
            boolean atShelf = (worker.getX() == finalShelf.x && worker.getY() == finalShelf.y);
            if (atShelf || controller.getTrafficManager().assignRoute(worker, finalShelf)) {
                availableWorkers.remove(worker);

                // Live Command Pattern execution: PickTaskCommand encapsulates outbound pick mission!
                TaskCommand pickCmd = new PickTaskCommand(controller, worker, order, finalShelf, order.getFinalDestination());
                pickCmd.execute();

                SimulationEngine engine = controller.getSimulationEngine();
                engine.schedule(new TaskStartEvent(
                        engine.getCurrentTime(), 1, engine.nextSequenceId(), worker, order,
                        (w, ord) -> {
                            if (atShelf) w.setPath(Collections.emptyList());
                            controller.ensureRobotScheduled(w);
                            controller.getMetricsCollector().log(
                                    controller.getTickCount(),
                                    MetricsCollector.EventType.ROBOT_DISPATCHED,
                                    ord, finalShelf, w.getId()
                            );
                        }
                ));
                dispatched = true;
                break;
            } else {
                deferred.add(order);
            }
        }

        for (Order d : deferred) controller.requeueOrder(d);
        return dispatched;
    }

    private Robot findReachableWinner(List<Robot> availableWorkers, Point target, Order order) {
        List<Robot> pool = new ArrayList<>(availableWorkers);
        int attempts = 0;
        while (!pool.isEmpty() && attempts++ < 4) {
            Robot candidate = selectWorker(pool, target, order);
            if (candidate == null) return null;
            if ((candidate.getX() == target.x && candidate.getY() == target.y)
                    || controller.getTrafficManager().canReach(new Point(candidate.getX(), candidate.getY()), target)) {
                return candidate;
            }
            controller.markRobotWarned(candidate.getId());
            pool.remove(candidate);
        }
        return null;
    }

    private boolean sendToCharge(Robot r) {
        List<Point> chargers = controller.getChargers();
        Grid grid = controller.getGrid();

        if (chargers.isEmpty()) return false;

        Point currentPos = new Point(r.getX(), r.getY());
        if (grid.getTile(currentPos.x, currentPos.y) == TileType.CHARGING_STATION
                && !controller.isResourceReserved(currentPos)) {
            controller.releaseNonOrderTarget(r);
            controller.reserveResource(currentPos);
            r.setTarget(currentPos);
            r.startCharging();
            controller.getMetricsCollector().logSystem(
                    controller.getTickCount(),
                    MetricsCollector.EventType.CHARGING_STARTED,
                    "Charging at " + currentPos.x + "," + currentPos.y,
                    currentPos,
                    r.getId()
            );
            return true;
        }

        Point bestCharger = chargers.stream()
                .filter(c -> !controller.isResourceReserved(c) && !controller.isTileOccupied(c))
                .min(Comparator.comparingDouble(c -> c.distance(r.getX(), r.getY())))
                .orElse(null);

        if (bestCharger != null) {
            controller.releaseNonOrderTarget(r);
            if (controller.getTrafficManager().assignRoute(r, bestCharger)) {
                controller.reserveResource(bestCharger);
                controller.ensureRobotScheduled(r);
                controller.getMetricsCollector().logSystem(
                        controller.getTickCount(),
                        MetricsCollector.EventType.CHARGING_STARTED,
                        "En route to charger " + bestCharger.x + "," + bestCharger.y,
                        bestCharger,
                        r.getId()
                );
                return true;
            }
        }
        return false;
    }

    private Robot selectWorker(List<Robot> candidates, Point target, Order order) {
        return controller.getActiveAssigner().selectRobot(candidates, target, order, controller.getConfig());
    }

    public double calculateBid(Robot r, Point target) {
        return controller.getActiveAssigner().calculateBid(r, target, null, controller.getConfig());
    }

    public Robot conductAuction(List<Robot> candidates, Point target) {
        return controller.getActiveAssigner().selectRobot(candidates, target, null, controller.getConfig());
    }

    public boolean isHotZone(Point p) {
        List<Point> outboundDocks = controller.getOutboundDocks();
        if (outboundDocks.isEmpty()) {
            return p.x >= controller.getGrid().getWidth() * 2 / 3;
        }
        int minOutboundDist = outboundDocks.stream()
                .mapToInt(d -> Math.abs(d.x - p.x) + Math.abs(d.y - p.y))
                .min()
                .orElse(Integer.MAX_VALUE);
        return minOutboundDist <= Math.max(8, controller.getGrid().getWidth() / 3);
    }

    public boolean isReinforcedZone(Point p) {
        int height = controller.getGrid().getHeight();
        return p.y >= (height * 2 / 3);
    }

    public Point findReachableShelf(Package pkg, Point startNode) {
        Map<Point, Package> shelfInventory = controller.getShelfInventory();

        List<Point> candidates = new ArrayList<>();
        for (Point p : controller.getAllShelfLocations()) {
            if (!shelfInventory.containsKey(p) && !controller.isResourceReserved(p)) {
                candidates.add(p);
            }
        }
        if (candidates.isEmpty()) return null;

        if (pkg != null && pkg.getPriority() == Package.Priority.HIGH) {
            List<Point> outboundDocks = controller.getOutboundDocks();
            candidates.sort(Comparator.comparingInt(p -> {
                int hotScore = isHotZone(p) ? 0 : 1000;
                int minDockDist = Integer.MAX_VALUE;
                for (Point d : outboundDocks) {
                    int dist = Math.abs(d.x - p.x) + Math.abs(d.y - p.y);
                    if (dist < minDockDist) minDockDist = dist;
                }
                return hotScore + (minDockDist == Integer.MAX_VALUE ? 0 : minDockDist);
            }));
        } else if (pkg != null && pkg.getWeight() > 20.0) {
            candidates.sort(Comparator.comparingInt(p -> {
                int reinforcedScore = isReinforcedZone(p) ? 0 : 1000;
                int startDist = Math.abs(p.x - startNode.x) + Math.abs(p.y - startNode.y);
                return reinforcedScore + startDist;
            }));
        } else {
            candidates.sort(Comparator.comparingInt(p -> Math.abs(p.x - startNode.x) + Math.abs(p.y - startNode.y)));
        }

        int attempts = 0;
        for (Point shelfCandidate : candidates) {
            if (attempts++ > 12) break;
            if (controller.getTrafficManager().canReach(startNode, shelfCandidate)) {
                return shelfCandidate;
            }
        }
        return null;
    }
}
