package com.amazonia.simulation;

import com.amazonia.model.*;
import com.amazonia.model.Package;
import java.awt.Point;
import java.util.*;

public class Dispatcher {
    private final WarehouseController controller;
    
    public Dispatcher(WarehouseController controller) {
        this.controller = controller;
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
            if (r.getBatteryLevel() < 35.0) {
                robotsToCharge.add(r);
            } else {
                availableWorkers.add(r);
            }
        }

        // Send robots to charge if they need it.
        for (Robot r : robotsToCharge) {
            sendToCharge(r);
        }

        // Opportunistic charging: if surplus idle robots and free chargers, charge robots < 70%
        if (availableWorkers.size() > 5) {
            for (Robot r : new ArrayList<>(availableWorkers)) {
                if (r.getBatteryLevel() < 70.0) {
                    if (sendToCharge(r)) {
                        availableWorkers.remove(r);
                    }
                }
            }
        }

        // 3. If there are no orders or no available workers, we're done.
        PriorityQueue<Order> inboundQueue = controller.getInboundQueue();
        PriorityQueue<Order> outboundQueue = controller.getOutboundQueue();
        
        if ((inboundQueue.isEmpty() && outboundQueue.isEmpty()) || availableWorkers.isEmpty()) return;

        // 4. Process Queues
        processInboundQueue(availableWorkers);
        processOutboundQueue(availableWorkers);
    }

    private boolean sendToCharge(Robot r) {
        List<Point> chargers = controller.getChargers();
        Set<Point> reservedResources = controller.getReservedResources();

        if (chargers.isEmpty()) return false;

        Point bestCharger = chargers.stream()
            .filter(c -> !reservedResources.contains(c) && !controller.isTileOccupied(c))
            .min(Comparator.comparingDouble(c -> c.distance(r.getX(), r.getY())))
            .orElse(null);

        if (bestCharger != null) {
            if (controller.getTrafficManager().assignRoute(r, bestCharger)) {
                reservedResources.add(bestCharger);
                controller.getMetricsCollector().logSystem(
                    controller.getTickCount(), 
                    MetricsCollector.EventType.CHARGING_STARTED, 
                    "Sent to charge at " + bestCharger.x + "," + bestCharger.y, 
                    bestCharger, 
                    r.getId()
                );
                return true;
            }
        }
        return false;
    }

    private void processInboundQueue(List<Robot> availableWorkers) {
        PriorityQueue<Order> inboundQueue = controller.getInboundQueue();
        if (inboundQueue.isEmpty()) return;

        List<Point> inboundDocks = controller.getInboundDocks();
        Set<Point> reservedResources = controller.getReservedResources();
        Grid grid = controller.getGrid();
        Set<String> warnedRobots = controller.getWarnedRobots();
        Map<String, Order> robotAssignments = controller.getRobotAssignments();

        int dockIndex = 0;
        while (!availableWorkers.isEmpty() && !inboundQueue.isEmpty()) {
            if (inboundDocks.isEmpty()) break;
            Point dock = inboundDocks.get(dockIndex % inboundDocks.size());
            dockIndex++;
            
            // Allow multiple assignments to the same dock
            if (true) {
                Robot worker = null;
                
                int attempts = 0;
                while (!availableWorkers.isEmpty() && attempts++ < 3) { // Limit attempts per dock
                    worker = conductAuction(availableWorkers, dock);
                    if (worker == null) break;

                    if ((worker.getX() == dock.x && worker.getY() == dock.y) || controller.getTrafficManager().canReach(new Point(worker.getX(), worker.getY()), dock)) {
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

                Order nextOrder = inboundQueue.peek();
                Point shelf = findReachableShelf(nextOrder != null ? nextOrder.getPackage() : null, dock);
                
                if (shelf != null) {
                    if ((worker.getX() == dock.x && worker.getY() == dock.y) || controller.getTrafficManager().assignRoute(worker, dock)) {
                        Order order = inboundQueue.poll();
                        reservedResources.add(shelf);
                        robotAssignments.put(worker.getId(), order);
                        order.setLocation(shelf);
                        availableWorkers.remove(worker);
                        continue;
                    }
                }
                availableWorkers.remove(worker);
            }
        }
    }

    private void processOutboundQueue(List<Robot> availableWorkers) {
        PriorityQueue<Order> outboundQueue = controller.getOutboundQueue();
        if (outboundQueue.isEmpty() || availableWorkers.isEmpty()) return;

        List<Point> outboundDocks = controller.getOutboundDocks();
        if (outboundDocks.isEmpty()) return;

        Set<Point> reservedResources = controller.getReservedResources();
        Map<String, Point> itemLocations = controller.getItemLocations();
        Set<String> warnedRobots = controller.getWarnedRobots();
        Map<String, Order> robotAssignments = controller.getRobotAssignments();

        List<Order> deferredOrders = new ArrayList<>();

        while (!availableWorkers.isEmpty() && !outboundQueue.isEmpty()) {
            Order order = outboundQueue.poll();
            Point shelfLocation = itemLocations.get(order.getItemDescription());
            
            if (shelfLocation == null || reservedResources.contains(shelfLocation)) {
                deferredOrders.add(order);
                continue; 
            }

            Point dock = controller.getDockDispatcher().selectBestDock(outboundDocks, shelfLocation);
            if (dock == null) dock = outboundDocks.get(0);

            Robot worker = null;
            int attempts = 0;
            while (!availableWorkers.isEmpty() && attempts++ < 3) {
                worker = conductAuction(availableWorkers, shelfLocation);
                if (worker == null) break;

                if (controller.getTrafficManager().canReach(new Point(worker.getX(), worker.getY()), shelfLocation)) {
                    break;
                } else {
                    if (!warnedRobots.contains(worker.getId())) {
                        warnedRobots.add(worker.getId());
                    }
                    availableWorkers.remove(worker);
                    worker = null;
                }
            }
            
            if (worker == null) {
                deferredOrders.add(order);
                continue;
            }

            if (controller.getTrafficManager().assignRoute(worker, shelfLocation)) {
                reservedResources.add(shelfLocation);
                worker.setTarget(shelfLocation);
                robotAssignments.put(worker.getId(), order);
                order.setLocation(shelfLocation);
                order.setFinalDestination(dock);
                availableWorkers.remove(worker);

                controller.getMetricsCollector().log(
                    controller.getTickCount(), 
                    MetricsCollector.EventType.ROBOT_DISPATCHED, 
                    order, 
                    shelfLocation, 
                    worker.getId()
                );
            } else {
                deferredOrders.add(order);
            }
        }

        outboundQueue.addAll(deferredOrders);
    }

    public double calculateBid(com.amazonia.model.Robot r, java.awt.Point target) {
        if (r.getBatteryLevel() < 20.0) return Double.MAX_VALUE;
        double dist = Math.abs(r.getX() - target.x) + Math.abs(r.getY() - target.y);
        double bid = dist * 1.5;
        if (r.getBatteryLevel() < 30.0) {
            bid += 2000.0;
        } else if (r.getBatteryLevel() < 50.0) {
            bid += 150.0;
        }
        return bid;
    }

    public com.amazonia.model.Robot conductAuction(java.util.List<com.amazonia.model.Robot> candidates, java.awt.Point target) {
        com.amazonia.model.Robot best = null;
        double bestBid = Double.MAX_VALUE;
        for (com.amazonia.model.Robot r : candidates) {
            double bid = calculateBid(r, target);
            if (bid < bestBid) {
                bestBid = bid;
                best = r;
            }
        }
        return best;
    }

    public boolean isHotZone(java.awt.Point p) {
        java.util.List<java.awt.Point> outboundDocks = controller.getOutboundDocks();
        if (outboundDocks.isEmpty()) {
            return p.x >= controller.getGrid().getWidth() * 2 / 3;
        }
        int minOutboundDist = outboundDocks.stream()
            .mapToInt(d -> Math.abs(d.x - p.x) + Math.abs(d.y - p.y))
            .min()
            .orElse(Integer.MAX_VALUE);
        return minOutboundDist <= Math.max(8, controller.getGrid().getWidth() / 3);
    }

    public boolean isReinforcedZone(java.awt.Point p) {
        int height = controller.getGrid().getHeight();
        return p.y >= (height * 2 / 3);
    }

    public java.awt.Point findReachableShelf(com.amazonia.model.Package pkg, java.awt.Point startNode) {
        java.util.Map<java.awt.Point, com.amazonia.model.Package> shelfInventory = controller.getShelfInventory();
        java.util.Set<java.awt.Point> reservedResources = controller.getReservedResources();

        java.util.List<java.awt.Point> candidates = new java.util.ArrayList<>();
        for (java.awt.Point p : controller.getAllShelfLocations()) {
            if (!shelfInventory.containsKey(p) && !reservedResources.contains(p)) {
                candidates.add(p);
            }
        }
        if (candidates.isEmpty()) return null;

        if (pkg != null && pkg.getPriority() == com.amazonia.model.Package.Priority.HIGH) {
            java.util.List<java.awt.Point> outboundDocks = controller.getOutboundDocks();
            candidates.sort(java.util.Comparator.comparingInt(p -> {
                int hotScore = isHotZone(p) ? 0 : 1000;
                int minDockDist = Integer.MAX_VALUE;
                for (java.awt.Point d : outboundDocks) {
                    int dist = Math.abs(d.x - p.x) + Math.abs(d.y - p.y);
                    if (dist < minDockDist) minDockDist = dist;
                }
                return hotScore + (minDockDist == Integer.MAX_VALUE ? 0 : minDockDist);
            }));
        } else if (pkg != null && pkg.getWeight() > 20.0) {
            candidates.sort(java.util.Comparator.comparingInt(p -> {
                int reinforcedScore = isReinforcedZone(p) ? 0 : 1000;
                int startDist = Math.abs(p.x - startNode.x) + Math.abs(p.y - startNode.y);
                return reinforcedScore + startDist;
            }));
        } else {
            candidates.sort(java.util.Comparator.comparingInt(p -> Math.abs(p.x - startNode.x) + Math.abs(p.y - startNode.y)));
        }

        int attempts = 0;
        for (java.awt.Point shelfCandidate : candidates) {
            if (attempts++ > 10) break;
            if (controller.getTrafficManager().canReach(startNode, shelfCandidate)) {
                return shelfCandidate;
            }
        }
        return null;
    }

}
