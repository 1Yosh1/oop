package com.amazonia.simulation;

import com.amazonia.model.*;
import com.amazonia.model.Package;
import java.awt.Point;
import java.util.*;

public class Dispatcher {
    private final WarehouseController controller;
    private final HighwayStrategy highwayManager;

    public Dispatcher(WarehouseController controller) {
        this.controller = controller;
        this.highwayManager = controller.getHighwayManager();
    }

    public void processSmartDispatcher() {
        List<Robot> robots = controller.getRobots();
        // 1. Find all idle robots that are not currently charging.
        List<Robot> idleRobots = new ArrayList<>();
        for(Robot r : robots) {
            if(r.isIdle() && !r.isCharging()) {
                idleRobots.add(r);
            }
        }
        if (idleRobots.isEmpty()) return;

        // 2. Prioritize charging for any robot with low battery.
        List<Robot> robotsToCharge = new ArrayList<>();
        List<Robot> availableWorkers = new ArrayList<>();
        for (Robot r : idleRobots) {
            if (r.getBatteryLevel() < 20.0) {
                robotsToCharge.add(r);
            } else {
                availableWorkers.add(r);
            }
        }

        // Send robots to charge if they need it.
        for (Robot r : robotsToCharge) {
            sendToCharge(r);
        }

        // 3. If there are no orders or no available workers, we're done.
        PriorityQueue<Order> inboundQueue = controller.getInboundQueue();
        PriorityQueue<Order> outboundQueue = controller.getOutboundQueue();
        
        if ((inboundQueue.isEmpty() && outboundQueue.isEmpty()) || availableWorkers.isEmpty()) return;

        // 4. Process Queues
        processInboundQueue(availableWorkers);
        processOutboundQueue(availableWorkers);
    }

    private void sendToCharge(Robot r) {
        List<Point> chargers = controller.getChargers();
        Set<Point> reservedResources = controller.getReservedResources();
        Grid grid = controller.getGrid();

        if (chargers.isEmpty()) return;

        chargers.stream()
            .filter(c -> !reservedResources.contains(c) && !controller.isTileOccupied(c))
            .min(Comparator.comparingDouble(c -> c.distance(r.getX(), r.getY())))
            .ifPresent(charger -> {
                List<Point> path = highwayManager.computeHighwayPath(new Point(r.getX(), r.getY()), charger, grid, Collections.emptySet(), (p, t) -> controller.isReserved(p, t), (p, t) -> controller.getCongestionPenalty(p, t), controller.getTickCount());
                if (!path.isEmpty()) {
                    r.setPath(path);
                    r.setTarget(charger);
                    reservedResources.add(charger);
                    controller.reservePath(path, controller.getTickCount());
                }
            });
    }

    private void processInboundQueue(List<Robot> availableWorkers) {
        PriorityQueue<Order> inboundQueue = controller.getInboundQueue();
        if (inboundQueue.isEmpty()) return;

        List<Point> inboundDocks = controller.getInboundDocks();
        Set<Point> reservedResources = controller.getReservedResources();
        Grid grid = controller.getGrid();
        Set<String> warnedRobots = controller.getWarnedRobots();
        Map<String, Order> robotAssignments = controller.getRobotAssignments();

        for (Point dock : inboundDocks) {
            if (availableWorkers.isEmpty()) break;
            if (inboundQueue.isEmpty()) break;

            if (!reservedResources.contains(dock) && !controller.isTileOccupied(dock)) {
                Robot worker = null;
                
                int attempts = 0;
                while (!availableWorkers.isEmpty() && attempts++ < 3) { // Limit attempts per dock
                    worker = findClosestRobot(availableWorkers, dock);
                    if (worker == null) break;

                    List<Point> pathToDock = highwayManager.computeHighwayPath(new Point(worker.getX(), worker.getY()), dock, grid, Collections.emptySet(), (p, t) -> controller.isReserved(p, t), (p, t) -> controller.getCongestionPenalty(p, t), controller.getTickCount());
                    if (!pathToDock.isEmpty() || (worker.getX() == dock.x && worker.getY() == dock.y)) {
                        break; 
                    } else {
                        if (!warnedRobots.contains(worker.getId())) {
                            warnedRobots.add(worker.getId());
                        }
                        availableWorkers.remove(worker);
                        worker = null;
                    }
                }
                
                if (worker == null) continue;

                Point shelf = findReachableShelf(dock);
                
                if (shelf != null) {
                    List<Point> path = highwayManager.computeHighwayPath(new Point(worker.getX(), worker.getY()), dock, grid, Collections.emptySet(), (p, t) -> controller.isReserved(p, t), (p, t) -> controller.getCongestionPenalty(p, t), controller.getTickCount());
                    if (!path.isEmpty() || (worker.getX() == dock.x && worker.getY() == dock.y)) {
                        Order order = inboundQueue.poll();
                        
                        reservedResources.add(dock);
                        reservedResources.add(shelf);
                        worker.setPath(path);
                        worker.setTarget(dock);
                        robotAssignments.put(worker.getId(), order);
                        order.setLocation(shelf);
                        controller.reservePath(path, controller.getTickCount());
                        availableWorkers.remove(worker);
                        return;
                    }
                }
            }
        }
    }

    private void processOutboundQueue(List<Robot> availableWorkers) {
        PriorityQueue<Order> outboundQueue = controller.getOutboundQueue();
        if (outboundQueue.isEmpty()) return;

        List<Point> outboundDocks = controller.getOutboundDocks();
        Set<Point> reservedResources = controller.getReservedResources();
        Map<String, Point> itemLocations = controller.getItemLocations();
        Grid grid = controller.getGrid();
        Set<String> warnedRobots = controller.getWarnedRobots();
        Map<String, Order> robotAssignments = controller.getRobotAssignments();

        for (Point dock : outboundDocks) {
            if (availableWorkers.isEmpty()) break;
            if (outboundQueue.isEmpty()) break;

            if (!reservedResources.contains(dock) && !controller.isTileOccupied(dock)) {
                Order order = outboundQueue.peek();
                Point shelfLocation = itemLocations.get(order.getItemDescription());
                
                if (shelfLocation == null || reservedResources.contains(shelfLocation)) {
                    return; 
                }

                Robot worker = null;
                int attempts = 0;
                while (!availableWorkers.isEmpty() && attempts++ < 3) { // Limit attempts per order
                    worker = findClosestRobot(availableWorkers, shelfLocation);
                    if (worker == null) break;

                    List<Point> pathToShelf = highwayManager.computeHighwayPath(new Point(worker.getX(), worker.getY()), shelfLocation, grid, Collections.emptySet(), (p, t) -> controller.isReserved(p, t), (p, t) -> controller.getCongestionPenalty(p, t), controller.getTickCount());
                    if (!pathToShelf.isEmpty()) {
                        break;
                    } else {
                        if (!warnedRobots.contains(worker.getId())) {
                            warnedRobots.add(worker.getId());
                        }
                        availableWorkers.remove(worker);
                        worker = null;
                    }
                }
                
                if (worker == null) continue;

                List<Point> pathToShelf = highwayManager.computeHighwayPath(new Point(worker.getX(), worker.getY()), shelfLocation, grid, Collections.emptySet(), (p, t) -> controller.isReserved(p, t), (p, t) -> controller.getCongestionPenalty(p, t), controller.getTickCount());

                if (!pathToShelf.isEmpty()) {
                    outboundQueue.poll();
                    reservedResources.add(shelfLocation);
                    reservedResources.add(dock);
                    worker.setPath(pathToShelf);
                    worker.setTarget(shelfLocation);
                    robotAssignments.put(worker.getId(), order);
                    order.setLocation(shelfLocation);
                    order.setFinalDestination(dock);
                    controller.reservePath(pathToShelf, controller.getTickCount());
                    availableWorkers.remove(worker);
                    return;
                }
            }
        }
    }

    private Point findReachableShelf(Point startNode) {
        // Create a copy to avoid modifying the master list
        List<Point> candidates = new ArrayList<>(controller.getAllShelfLocations());
        Map<Point, Package> shelfInventory = controller.getShelfInventory();
        Set<Point> reservedResources = controller.getReservedResources();
        Grid grid = controller.getGrid();

        // OPTIMIZATION: Sort shelves by Manhattan distance to the start node (Dock)
        // This ensures we always try to fill the closest shelves first.
        candidates.sort(Comparator.comparingInt(p -> Math.abs(p.x - startNode.x) + Math.abs(p.y - startNode.y)));

        int attempts = 0;
        for (Point shelfCandidate : candidates) {
            if (attempts++ > 5) break; // Limit shelf search depth
            if (!shelfInventory.containsKey(shelfCandidate) && !reservedResources.contains(shelfCandidate)) {
                List<Point> testPath = highwayManager.computeHighwayPath(startNode, shelfCandidate, grid, Collections.emptySet(), (p, t) -> controller.isReserved(p, t), (p, t) -> controller.getCongestionPenalty(p, t), controller.getTickCount());
                if (!testPath.isEmpty()) {
                    return shelfCandidate;
                }
            }
        }
        return null; 
    }

    private Robot findClosestRobot(List<Robot> candidates, Point target) {
        return candidates.stream()
            .min(Comparator.comparingDouble(r -> Math.abs(r.getX() - target.x) + Math.abs(r.getY() - target.y)))
            .orElse(null);
    }
}