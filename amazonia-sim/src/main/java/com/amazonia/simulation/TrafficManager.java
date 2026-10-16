package com.amazonia.simulation;

import com.amazonia.model.*;
import com.amazonia.model.Package;
import java.awt.Point;
import java.util.*;

public class TrafficManager {
    private final WarehouseController controller;
    private final HighwayStrategy highwayManager;

    public TrafficManager(WarehouseController controller) {
        this.controller = controller;
        this.highwayManager = controller.getHighwayManager();
    }

    public void resolveTraffic() {
        List<Robot> robots = controller.getRobots();
        Map<String, Order> robotAssignments = controller.getRobotAssignments();
        Grid grid = controller.getGrid();
        long currentTick = controller.getTickCount();

        // 0. DYNAMIC RE-ROUTING
        // Optimization: Pre-calculate all robot positions for obstacle checks
        Set<Point> allRobotPositions = new HashSet<>();
        for (Robot r : robots) {
            allRobotPositions.add(new Point(r.getX(), r.getY()));
        }

        // Periodically check for better paths based on updated congestion/reservations
        for (Robot r : robots) {
            if (!r.isIdle() && !r.isCharging() && r.getTarget() != null) {
                // Check every 10 ticks, staggered by Robot ID to prevent CPU spikes
                if ((currentTick + r.getId().hashCode()) % 10 == 0) {
                    Point myPos = new Point(r.getX(), r.getY());
                    allRobotPositions.remove(myPos); // Temporarily remove self

                    List<Point> newPath = highwayManager.computeHighwayPath(
                        new Point(r.getX(), r.getY()), 
                        r.getTarget(), 
                        grid, 
                        allRobotPositions, 
                        (p, t) -> controller.isReserved(p, t), 
                        (p, t) -> controller.getCongestionPenalty(p, t), 
                        currentTick
                    );
                    
                    allRobotPositions.add(myPos); // Add back

                    if (!newPath.isEmpty()) {
                        r.setPath(newPath);
                        controller.reservePath(newPath, currentTick);
                    }
                }
            }
        }

        // SMART TRAFFIC: Multi-pass resolution
        // This allows "pipelining": If Robot A moves, Robot B behind it can move into A's old spot in the same tick.
        List<Robot> pendingRobots = new ArrayList<>(robots);
        
        // PRIORITIZE: Carrying > Has Target > Idle
        // This prevents deadlocks by giving right-of-way to robots doing actual work.
        pendingRobots.sort((r1, r2) -> Integer.compare(getPriority(r2), getPriority(r1)));
        
        boolean movementOccurred = true;
        int safetyCounter = 0;
        
        // Keep trying to move robots as long as spots are opening up
        while (movementOccurred && !pendingRobots.isEmpty() && safetyCounter++ < 50) {
            movementOccurred = false;
            Iterator<Robot> it = pendingRobots.iterator();
            
            while (it.hasNext()) {
                Robot r = it.next();

                // 1. Charging or Idle logic
                if (r.isCharging()) {
                    it.remove(); // Done
                    continue;
                }
                if (r.isIdle() && !robotAssignments.containsKey(r.getId())) {
                    if (r.getX() < 5) sendToParking(r);
                    it.remove(); // Done
                    continue;
                }

                // 2. Check Intent
                Point nextStep = r.peekNextStep();
                if (nextStep == null) {
                    handleArrival(r);
                    it.remove(); // Done
                    movementOccurred = true; // Arrival counts as state change
                    continue;
                }

                // 3. Try Move
                // Since r.move() updates the robot's X/Y immediately, isTileOccupied checks the LIVE state.
                if (!controller.isTileOccupied(nextStep)) {
                    r.move();
                    it.remove(); // Successfully moved
                    movementOccurred = true;
                }
            }
        }

        // 4. Handle Stuck Robots (Remaining in list)
        for (Robot r : pendingRobots) {
            r.waitOneTick();
            // Only re-route if stuck for significant time (e.g. 5 ticks)
            if (r.getWaitTime() > 5 && r.getTarget() != null) {
                Point nextStep = r.peekNextStep();
                if (nextStep != null) {
                    // CONGESTION AVOIDANCE:
                    // Create a set of obstacles containing ALL other robots' current positions.
                    Set<Point> obs = new HashSet<>();
                    for (Robot other : controller.getRobots()) {
                        if (other != r) obs.add(new Point(other.getX(), other.getY()));
                    }
                    
                    List<Point> newPath = highwayManager.computeHighwayPath(
                        new Point(r.getX(), r.getY()), r.getTarget(), grid, obs, (p, t) -> controller.isReserved(p, t), (p, t) -> controller.getCongestionPenalty(p, t), controller.getTickCount()
                    );
                    if (!newPath.isEmpty()) {
                        r.setPath(newPath);
                        controller.reservePath(newPath, controller.getTickCount());
                    }
                }
            }
        }
    }

    public void manageChargingRobots() {
        List<Robot> robots = controller.getRobots();
        Grid grid = controller.getGrid();
        Set<Point> reservedResources = controller.getReservedResources();

        for (Robot r : robots) {
            TileType currentTile = grid.getTile(r.getX(), r.getY());
            if (currentTile == TileType.CHARGING_STATION && r.isIdle()) {
                Point chargerLocation = new Point(r.getX(), r.getY());
                if (reservedResources.remove(chargerLocation)) {
                     System.out.println("🔋 CHARGED: " + r.getId() + " is full. Leaving charger " + chargerLocation);
                     controller.getMetricsCollector().logSystem(
                         controller.getTickCount(), 
                         MetricsCollector.EventType.CHARGING_COMPLETED, 
                         "Charged 100%", 
                         chargerLocation, 
                         r.getId()
                     );
                     sendToParking(r);
                }
            }
        }
    }

    private void handleArrival(Robot r) {
        Point target = r.getTarget();
        Point currentPos = new Point(r.getX(), r.getY());
        Map<String, Order> robotAssignments = controller.getRobotAssignments();
        
        Order o = robotAssignments.get(r.getId());

        if (o == null) {
            handleNonOrderArrival(r, target);
            return;
        }

        if (o.getType() == Order.Type.INBOUND) {
            handleInboundArrival(r, o, target, currentPos);
        } else { 
            handleOutboundArrival(r, o, target, currentPos);
        }
    }

    private void handleInboundArrival(Robot r, Order o, Point target, Point currentPos) {
        Set<Point> reservedResources = controller.getReservedResources();
        Map<String, Order> robotAssignments = controller.getRobotAssignments();
        PriorityQueue<Order> inboundQueue = controller.getInboundQueue();
        Map<Point, Package> shelfInventory = controller.getShelfInventory();
        Map<String, Point> itemLocations = controller.getItemLocations();
        Grid grid = controller.getGrid();

        if (!r.hasLoad()) {
            r.pickup(o.getPackage());
            
            List<Point> path = highwayManager.computeHighwayPath(currentPos, o.getLocation(), grid, Collections.emptySet(), (p, t) -> controller.isReserved(p, t), (p, t) -> controller.getCongestionPenalty(p, t), controller.getTickCount());
            
            if (!path.isEmpty()) {
                r.setPath(path);
                controller.reservePath(path, controller.getTickCount());
                r.setTarget(o.getLocation()); 
                System.out.println("📦 LOADED (IN): " + r.getId() + " -> Shelf " + o.getLocation());
            } else {
                System.out.println("🆘 CRITICAL: " + r.getId() + " at dock " + currentPos + " cannot find path to shelf " + o.getLocation() + ". Check connectivity!");
                r.drop();
                robotAssignments.remove(r.getId());
                reservedResources.remove(o.getLocation()); 
                reservedResources.remove(currentPos);      
                inboundQueue.add(o); 
                sendToParking(r); 
            }
        } else {
            reservedResources.remove(target); 
            r.drop();
            robotAssignments.remove(r.getId());
            r.setTarget(null);
            
            shelfInventory.put(o.getLocation(), o.getPackage());
            itemLocations.put(o.getItemDescription(), o.getLocation());
            
            controller.incrementOrdersCompleted();
            controller.getMetricsCollector().log(controller.getTickCount(), MetricsCollector.EventType.INBOUND_STORED, o, o.getLocation(), r.getId());
            System.out.println("✅ COMPLETED (IN): " + r.getId() + " stored " + o.getItemDescription() + " at " + o.getLocation());
            if (r.getBatteryLevel() < 40.0) {
                controller.sendRobotToCharge(r);
            } else {
                sendToParking(r);
            }
        }
    }

    private void handleOutboundArrival(Robot r, Order o, Point target, Point currentPos) {
        Set<Point> reservedResources = controller.getReservedResources();
        Map<String, Order> robotAssignments = controller.getRobotAssignments();
        PriorityQueue<Order> outboundQueue = controller.getOutboundQueue();
        Map<Point, Package> shelfInventory = controller.getShelfInventory();
        Map<String, Point> itemLocations = controller.getItemLocations();
        Grid grid = controller.getGrid();

        if (!r.hasLoad()) {
            Package pkg = shelfInventory.remove(o.getLocation());
            itemLocations.remove(o.getItemDescription());
            
            if (pkg == null) {
                System.err.println("❌ INVENTORY ERROR: " + r.getId() + " expected " + o.getItemDescription() + " at " + o.getLocation() + " but it was missing.");
                reservedResources.remove(o.getLocation());
                reservedResources.remove(o.getFinalDestination());
                robotAssignments.remove(r.getId());
                outboundQueue.add(o); 
                sendToParking(r);
                return;
            }
            
            r.pickup(pkg);
            reservedResources.remove(o.getLocation()); 
            controller.getMetricsCollector().log(controller.getTickCount(), MetricsCollector.EventType.OUTBOUND_PICKED, o, o.getLocation(), r.getId());
            
            Point outboundDock = o.getFinalDestination();
            List<Point> path = highwayManager.computeHighwayPath(currentPos, outboundDock, grid, Collections.emptySet(), (p, t) -> controller.isReserved(p, t), (p, t) -> controller.getCongestionPenalty(p, t), controller.getTickCount());
            
            if (!path.isEmpty()) {
                r.setPath(path);
                controller.reservePath(path, controller.getTickCount());
                r.setTarget(outboundDock);
                System.out.println("📤 PICKED (OUT): " + r.getId() + " has " + o.getItemDescription() + ", heading to Dock " + outboundDock);
            } else {
                System.out.println("🆘 CRITICAL: " + r.getId() + " at shelf " + currentPos + " cannot find path to dock " + outboundDock + ". Check connectivity!");
                r.drop();
                shelfInventory.put(o.getLocation(), pkg);
                itemLocations.put(o.getItemDescription(), o.getLocation());
                reservedResources.remove(outboundDock);
                robotAssignments.remove(r.getId());
                outboundQueue.add(o);
                sendToParking(r);
            }
        } else {
            reservedResources.remove(target); 
            r.drop();
            robotAssignments.remove(r.getId());
            r.setTarget(null);
            controller.incrementOrdersCompleted();
            controller.getMetricsCollector().log(controller.getTickCount(), MetricsCollector.EventType.OUTBOUND_DELIVERED, o, target, r.getId());
            controller.getDockDispatcher().completeDockUsage(target);
            System.out.println("✅ COMPLETED (OUT): " + r.getId() + " delivered " + o.getItemDescription() + " to " + target);
            if (r.getBatteryLevel() < 40.0) {
                controller.sendRobotToCharge(r);
            } else {
                sendToParking(r);
            }
        }
    }

    private void handleNonOrderArrival(Robot r, Point target) {
        Grid grid = controller.getGrid();
        Set<Point> reservedResources = controller.getReservedResources();

        if (target != null) {
            TileType targetType = grid.getTile(target.x, target.y);
            if (targetType == TileType.CHARGING_STATION) {
                r.startCharging();
                controller.getMetricsCollector().logSystem(
                    controller.getTickCount(),
                    MetricsCollector.EventType.CHARGING_STARTED,
                    "Charging at " + target.x + "," + target.y,
                    target,
                    r.getId()
                );
                System.out.println("⚡️ CHARGING: " + r.getId() + " at " + target);
            } else {
                reservedResources.remove(target); 
                r.setTarget(null); 
            }
        } else {
            r.setTarget(null); 
        }
    }

    private void sendToParking(Robot r) {
        List<Point> parkingSpots = controller.getParkingSpots();
        Set<Point> reservedResources = controller.getReservedResources();
        Grid grid = controller.getGrid();

        if (parkingSpots.isEmpty()) return; 

        parkingSpots.stream()
            .filter(p -> !reservedResources.contains(p) && !controller.isTileOccupied(p))
            .min(Comparator.comparingDouble(p -> p.distance(r.getX(), r.getY())))
            .ifPresent(p -> {
                List<Point> path = highwayManager.computeHighwayPath(new Point(r.getX(), r.getY()), p, grid, Collections.emptySet(), (pt, t) -> controller.isReserved(pt, t), (pt, t) -> controller.getCongestionPenalty(pt, t), controller.getTickCount());
                if (!path.isEmpty()) {
                    r.setPath(path);
                    r.setTarget(p);
                    reservedResources.add(p); 
                    controller.reservePath(path, controller.getTickCount());
                    System.out.println("🅿️ PARKING: " + r.getId() + " -> " + p);
                } else {
                    System.err.println("🆘 CRITICAL: Robot " + r.getId() + " is stranded and cannot find a path to available parking spot " + p);
                }
            });
    }

    private int getPriority(Robot r) {
        if (r.getState() == RobotState.CARRYING) return 3; // Highest Priority
        if (r.getTarget() != null) return 2;               // Active Priority
        return 1;                                          // Yield to others
    }

    public boolean assignRoute(Robot worker, Point destination) {
        List<Point> path = highwayManager.computeHighwayPath(
            new Point(worker.getX(), worker.getY()), destination, controller.getGrid(), Collections.emptySet(),
            (p, t) -> controller.isReserved(p, t),
            (p, t) -> controller.getCongestionPenalty(p, t),
            controller.getTickCount()
        );
        if (!path.isEmpty()) {
            worker.setPath(path);
            worker.setTarget(destination);
            controller.reservePath(path, controller.getTickCount());
            return true;
        }
        return false;
    }

    public boolean canReach(Point start, Point destination) {
        List<Point> path = highwayManager.computeHighwayPath(
            start, destination, controller.getGrid(), Collections.emptySet(),
            (p, t) -> controller.isReserved(p, t),
            (p, t) -> controller.getCongestionPenalty(p, t),
            controller.getTickCount()
        );
        return !path.isEmpty();
    }

}
