package com.warehouse.simulation;

import com.warehouse.des.SimContext;
import com.warehouse.des.SimulationEngine;
import com.warehouse.des.events.DockServiceEvent;
import com.warehouse.model.*;
import com.warehouse.model.Package;

import java.awt.Point;
import java.util.*;

/**
 * Asynchronous per-robot warehouse traffic coordinator.
 * Validates moves via {@link Grid#validateMoveTarget} catching {@link GridCollisionException} at the boundary,
 * executes {@link StowTaskCommand} in live inbound fulfillment, and schedules station {@link DockServiceEvent}s.
 */
public class TrafficManager {
    private final WarehouseController controller;

    public TrafficManager(WarehouseController controller) {
        this.controller = controller;
    }

    /**
     * Executes one asynchronous DES movement step for an individual robot at its irregular timestamp.
     * @return true if this robot still has active movement/arrival work and should reschedule its next MoveEvent.
     */
    public boolean executeAsynchronousRobotStep(Robot r, SimContext ctx) {
        if (r == null || r.getState() == RobotState.CRASHED || r.isCharging()) return false;

        Grid grid = controller.getGrid();
        boolean hasAssignment = controller.hasActiveAssignment(r.getId());

        // 1. Periodic dynamic congestion rerouting
        if (!r.isIdle() && r.getTarget() != null && Math.floorMod(controller.getTickCount() + r.getId().hashCode(), 12) == 0) {
            Point myPos = new Point(r.getX(), r.getY());
            if (!myPos.equals(r.getTarget())) {
                rerouteToTarget(r);
            }
        }

        // 2. Idle robot sitting on dock apron, charger lane, or shelf -> evacuate to Staging Bay
        if (r.isIdle() && r.getTarget() == null && !hasAssignment) {
            TileType tileHere = grid.getTile(r.getPosition());
            boolean onApronOrStation = r.getX() <= 6
                    || r.getX() >= grid.getWidth() - 7
                    || r.getY() <= 1
                    || tileHere != TileType.EMPTY;
            if (onApronOrStation) {
                sendToParking(r);
                return !r.getPath().isEmpty();
            }
            return false;
        }

        // 3. Check arrival or missing path
        Point nextStep = r.peekNextStep();
        if (nextStep == null) {
            Point target = r.getTarget();
            if (target != null && (r.getX() != target.x || r.getY() != target.y)) {
                rerouteToTarget(r);
                return !r.getPath().isEmpty() || r.getTarget() != null;
            }
            handleArrival(r, ctx);
            return !r.getPath().isEmpty() || r.getTarget() != null || controller.hasActiveAssignment(r.getId());
        }

        // 4. Validate move boundary using GridCollisionException!
        Position nextPos = Position.from(nextStep);
        Position destPos = Position.from(r.getTarget());
        Robot blocker = controller.getRobotAt(nextStep.x, nextStep.y);

        try {
            grid.validateMoveTarget(nextPos, destPos, blocker != null);
            r.move();
            drainStepBattery(r);
            settleImmediateNonOrderArrival(r);
            return !r.getPath().isEmpty() || r.getTarget() != null || controller.hasActiveAssignment(r.getId());
        } catch (GridCollisionException gce) {
            controller.recordCollisionBoundaryHandled();
            if (blocker != null && tryCooperativeYieldOrPass(r, blocker)) {
                drainStepBattery(r);
                settleImmediateNonOrderArrival(r);
                return !r.getPath().isEmpty() || r.getTarget() != null || controller.hasActiveAssignment(r.getId());
            }
            r.waitOneTick();
            if (r.getWaitTime() >= 3 && r.getTarget() != null) {
                rerouteToTarget(r);
            }
            return true;
        }
    }

    private void drainStepBattery(Robot r) {
        try {
            double drain = r.getCurrentDrainPerTick();
            if (drain > 0.0) {
                // Scale drain by step duration so FastRobot sprints consume accurate energy per unit time
                r.drainBattery(drain * Math.min(1.0, r.getStepDuration()));
            }
        } catch (BatteryDepletedException bde) {
            r.setState(RobotState.CRASHED);
        }
    }

    private boolean tryCooperativeYieldOrPass(Robot r, Robot blocker) {
        if (blocker == r || blocker.isCharging() || blocker.getState() == RobotState.CRASHED) return false;

        Grid grid = controller.getGrid();
        boolean blockerUnassigned = !controller.hasActiveAssignment(blocker.getId()) && !controller.isHeadingToCharger(blocker);

        // Case 1: Idle/unassigned blocker sidesteps immediately
        if (blockerUnassigned && getRobotPriority(r) > getRobotPriority(blocker)) {
            Point yieldTile = findFreeSidestep(blocker, new Point(r.getX(), r.getY()), grid);
            if (yieldTile != null) {
                controller.releaseNonOrderTarget(blocker);
                blocker.moveTo(Position.from(yieldTile));
                blocker.setPath(Collections.emptyList());
                r.move();
                return true;
            }
        }

        // Case 2: Head-on swap (r wants blocker's tile AND blocker wants r's tile)
        Point blockerNext = blocker.peekNextStep();
        if (blockerNext != null && blockerNext.x == r.getX() && blockerNext.y == r.getY()) {
            Point sidestep = findFreeSidestep(blocker, new Point(r.getX(), r.getY()), grid);
            if (sidestep != null) {
                blocker.moveTo(Position.from(sidestep));
                blocker.setPath(Collections.emptyList());
                r.move();
                return true;
            }
            // Narrow 1-tile dock/aisle throat: coordinated 2-robot pass
            r.move();
            blocker.move();
            settleImmediateNonOrderArrival(blocker);
            return true;
        }
        return false;
    }

    private Point findFreeSidestep(Robot robotToMove, Point forbiddenTile, Grid grid) {
        int[] dx = {0, 0, 1, -1};
        int[] dy = {1, -1, 0, 0};
        for (int i = 0; i < 4; i++) {
            int nx = robotToMove.getX() + dx[i];
            int ny = robotToMove.getY() + dy[i];
            if (!grid.isValid(nx, ny)) continue;
            if (nx == forbiddenTile.x && ny == forbiddenTile.y) continue;
            if (grid.getTile(nx, ny) != TileType.EMPTY) continue;
            Point candidate = new Point(nx, ny);
            if (!controller.isTileOccupied(candidate)) return candidate;
        }
        return null;
    }

    private void settleImmediateNonOrderArrival(Robot r) {
        if (r.peekNextStep() == null && r.getTarget() != null
                && r.getX() == r.getTarget().x && r.getY() == r.getTarget().y
                && !controller.hasActiveAssignment(r.getId())) {
            handleNonOrderArrival(r, r.getTarget());
        }
    }

    private void rerouteToTarget(Robot r) {
        Point target = r.getTarget();
        if (target == null) return;
        Point current = new Point(r.getX(), r.getY());
        if (current.equals(target)) return;

        Set<Point> obs = new HashSet<>();
        for (Robot other : controller.getRobots()) {
            if (other != r) obs.add(new Point(other.getX(), other.getY()));
        }

        List<Point> newPath = controller.computePath(current, target, obs);
        if (newPath.isEmpty()) {
            newPath = controller.computePath(current, target, Collections.emptySet());
        }
        if (!newPath.isEmpty()) {
            r.setPath(newPath);
            controller.reservePath(newPath, controller.getTickCount(), r.getId());
        }
    }

    public void onDesChargingCompleted(Robot r) {
        Point chargerLocation = new Point(r.getX(), r.getY());
        boolean released = controller.releaseResource(chargerLocation);
        if (chargerLocation.equals(r.getTarget())) {
            r.setTarget(null);
        }
        if (released) {
            controller.getMetricsCollector().logSystem(
                    controller.getTickCount(),
                    MetricsCollector.EventType.CHARGING_COMPLETED,
                    "Charged 100%",
                    chargerLocation,
                    r.getId()
            );
        }
        sendToParking(r);
    }

    public void manageChargingRobots() {
        Grid grid = controller.getGrid();
        for (Robot r : controller.getRobots()) {
            TileType currentTile = grid.getTile(r.getX(), r.getY());
            if (currentTile == TileType.CHARGING_STATION && r.isIdle()) {
                Point chargerLocation = new Point(r.getX(), r.getY());
                if (r.getBatteryLevel() >= 99.0) {
                    onDesChargingCompleted(r);
                } else if (chargerLocation.equals(r.getTarget())) {
                    r.startCharging();
                } else {
                    sendToParking(r);
                }
            }
        }
    }

    private void handleArrival(Robot r, SimContext ctx) {
        Point target = r.getTarget();
        Point currentPos = new Point(r.getX(), r.getY());

        Order o = controller.getOrderForRobot(r.getId());
        if (o == null) {
            handleNonOrderArrival(r, target);
            return;
        }

        // Polymorphic Station service time on DES Event Calendar!
        Station station = controller.getStationAt(Position.from(currentPos));
        double serviceDelay = (station != null) ? Math.min(0.4, station.getServiceDuration()) : 0.2;

        ctx.schedule(new DockServiceEvent(
                ctx.getCurrentTime() + serviceDelay, 1, ctx.nextSequenceId(), r, currentPos,
                simCtx -> {
                    if (o.getType() == Order.Type.INBOUND) {
                        handleInboundArrival(r, o, target, currentPos);
                    } else {
                        handleOutboundArrival(r, o, target, currentPos);
                    }
                    controller.ensureRobotScheduled(r);
                }
        ));
    }

    private void handleInboundArrival(Robot r, Order o, Point target, Point currentPos) {
        if (!r.hasLoad()) {
            // Leg 1 complete at Inbound Dock -> release Inbound Dock capacity immediately & execute live StowTaskCommand!
            controller.releaseInboundDockAllocation(r.getId());
            r.pickup(o.getPackage());

            TaskCommand stowCmd = new StowTaskCommand(controller, r, o, currentPos, o.getLocation());
            stowCmd.execute();

            List<Point> path = controller.computePath(currentPos, o.getLocation(), Collections.emptySet());
            if (!path.isEmpty() || currentPos.equals(o.getLocation())) {
                r.setPath(path);
                controller.reservePath(path, controller.getTickCount(), r.getId());
            } else {
                r.drop();
                controller.clearRobotAssignment(r.getId());
                controller.releaseResource(o.getLocation());
                r.setTarget(null);
                controller.requeueOrder(o);
                sendToParking(r);
            }
        } else {
            // Leg 2 complete at Shelf -> DES TaskCompleteEvent
            controller.scheduleDesTaskCompletion(r, o, () -> {
                controller.releaseResource(target);
                controller.releaseResource(o.getLocation());
                r.drop();
                controller.clearRobotAssignment(r.getId());
                r.setTarget(null);

                controller.storeItemOnShelf(o.getLocation(), o.getItemDescription(), o.getPackage());
                controller.incrementOrdersCompleted();
                controller.getMetricsCollector().log(controller.getTickCount(), MetricsCollector.EventType.INBOUND_STORED, o, o.getLocation(), r.getId());

                postMissionNextAction(r);
            });
        }
    }

    private void handleOutboundArrival(Robot r, Order o, Point target, Point currentPos) {
        SimulationEngine engine = controller.getSimulationEngine();

        if (!r.hasLoad()) {
            Package pkg = controller.pickItemFromShelf(o.getLocation(), o.getItemDescription());
            if (pkg == null) {
                controller.releaseResource(o.getLocation());
                controller.clearRobotAssignment(r.getId());
                r.setState(RobotState.IDLE);
                r.setTarget(null);
                postMissionNextAction(r);
                return;
            }

            r.pickup(pkg);
            controller.releaseResource(o.getLocation());
            controller.getMetricsCollector().log(controller.getTickCount(), MetricsCollector.EventType.OUTBOUND_PICKED, o, o.getLocation(), r.getId());

            Point outboundDock = controller.getDockDispatcher().selectAvailableDock(
                    controller.getOutboundDocks(), currentPos, engine, r.getId()
            );
            if (outboundDock == null) {
                outboundDock = controller.getDockDispatcher().selectBestDock(controller.getOutboundDocks(), currentPos);
            }
            if (outboundDock == null) {
                outboundDock = controller.getOutboundDocks().get(0);
            }
            o.setFinalDestination(outboundDock);

            r.startShipping(outboundDock);
            List<Point> path = controller.computePath(currentPos, outboundDock, Collections.emptySet());

            if (!path.isEmpty() || currentPos.equals(outboundDock)) {
                r.setPath(path);
                controller.reservePath(path, controller.getTickCount(), r.getId());
            } else {
                controller.getDockDispatcher().completeDockUsage(outboundDock, engine);
                r.drop();
                controller.storeItemOnShelf(o.getLocation(), o.getItemDescription(), pkg);
                controller.clearRobotAssignment(r.getId());
                r.setTarget(null);
                controller.requeueOrder(o);
                sendToParking(r);
            }
        } else {
            Point deliveredDock = target != null ? target : o.getFinalDestination();
            controller.scheduleDesTaskCompletion(r, o, () -> {
                if (deliveredDock != null) {
                    controller.releaseResource(deliveredDock);
                    controller.getDockDispatcher().completeDockUsage(deliveredDock, engine);
                }
                r.drop();
                controller.clearRobotAssignment(r.getId());
                r.setTarget(null);

                controller.incrementOrdersCompleted();
                controller.getMetricsCollector().log(controller.getTickCount(), MetricsCollector.EventType.OUTBOUND_DELIVERED, o, deliveredDock, r.getId());

                postMissionNextAction(r);
            });
        }
    }

    private void postMissionNextAction(Robot r) {
        if (r.getBatteryLevel() < controller.getConfig().getLowBatteryThreshold()) {
            controller.sendRobotToCharge(r);
            if (r.getTarget() != null) return;
        }
        sendToParking(r);
    }

    private void handleNonOrderArrival(Robot r, Point target) {
        Grid grid = controller.getGrid();
        if (target != null) {
            TileType targetType = grid.getTile(target.x, target.y);
            if (targetType == TileType.CHARGING_STATION && r.getX() == target.x && r.getY() == target.y) {
                r.startCharging();
                controller.getMetricsCollector().logSystem(
                        controller.getTickCount(),
                        MetricsCollector.EventType.CHARGING_STARTED,
                        "Charging at " + target.x + "," + target.y,
                        target,
                        r.getId()
                );
            } else {
                controller.releaseResource(target);
                r.setTarget(null);
            }
        } else {
            r.setTarget(null);
        }
    }

    private void sendToParking(Robot r) {
        List<Point> parkingSpots = controller.getParkingSpots();
        controller.releaseNonOrderTarget(r);
        if (parkingSpots.isEmpty()) return;

        int strideOffset = Math.floorMod(r.getId().hashCode() * 7, parkingSpots.size());
        Point bestSpot = null;
        double bestScore = Double.MAX_VALUE;

        int sampleCount = Math.min(parkingSpots.size(), 45);
        for (int i = 0; i < sampleCount; i++) {
            Point p = parkingSpots.get((strideOffset + i * 3) % parkingSpots.size());
            if (controller.isResourceReserved(p) || controller.isTileOccupied(p)) continue;
            double dist = Math.abs(p.x - r.getX()) + Math.abs(p.y - r.getY());
            double checkerboardBonus = ((p.x + p.y) % 2 == 0) ? 0.0 : 12.0;
            double score = dist * 0.6 + checkerboardBonus;
            if (score < bestScore) {
                bestScore = score;
                bestSpot = p;
            }
        }

        if (bestSpot != null && (r.getX() != bestSpot.x || r.getY() != bestSpot.y)) {
            List<Point> path = controller.computePath(new Point(r.getX(), r.getY()), bestSpot, Collections.emptySet());
            if (!path.isEmpty()) {
                r.setPath(path);
                r.setTarget(bestSpot);
                controller.reserveResource(bestSpot);
                controller.reservePath(path, controller.getTickCount(), r.getId());
                controller.ensureRobotScheduled(r);
            }
        }
    }

    public int getRobotPriority(Robot r) {
        TileType tileHere = controller.getGrid().getTile(r.getX(), r.getY());
        if (tileHere == TileType.INBOUND_DOCK || tileHere == TileType.OUTBOUND_DOCK) return 5;
        RobotState st = r.getState();
        if (st == RobotState.CARRYING || st == RobotState.STOWING || st == RobotState.SHIPPING || r.hasLoad()) return 4;
        if (st == RobotState.RECEIVING || st == RobotState.PICKING) return 3;
        if (controller.isHeadingToCharger(r)) return 2;
        return 1;
    }

    public boolean assignRoute(Robot worker, Point destination) {
        if (worker.getX() == destination.x && worker.getY() == destination.y) {
            worker.setPath(Collections.emptyList());
            worker.setTarget(destination);
            return true;
        }
        List<Point> path = controller.computePath(
                new Point(worker.getX(), worker.getY()), destination, Collections.emptySet()
        );
        if (!path.isEmpty()) {
            worker.setPath(path);
            worker.setTarget(destination);
            controller.reservePath(path, controller.getTickCount(), worker.getId());
            return true;
        }
        return false;
    }

    public boolean canReach(Point start, Point destination) {
        if (start.equals(destination)) return true;
        List<Point> path = controller.computePath(start, destination, Collections.emptySet());
        return !path.isEmpty();
    }
}
