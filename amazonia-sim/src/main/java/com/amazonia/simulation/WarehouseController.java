package com.amazonia.simulation;

import com.amazonia.model.*;
import com.amazonia.model.Package; 
import com.amazonia.io.ScenarioLoader;
import com.amazonia.io.OrderLoader;
import java.awt.Point;
import java.util.*;
import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import com.amazonia.des.SimulationEngine;
import com.amazonia.des.DockDispatcher;
import com.amazonia.des.events.OrderArrivalEvent;
import com.amazonia.des.events.TaskCompleteEvent;

public class WarehouseController {
    private final Grid grid;
    private final List<Robot> robots;
    private final PropertyChangeSupport support;
    
    private final HighwayStrategy highwayManager;
    private final Dispatcher dispatcher;
    private final TrafficManager trafficManager;
    private final MetricsCollector metricsCollector;
    private final StuckMonitor stuckMonitor;
    private final SimulationEngine simulationEngine;
    private final DockDispatcher dockDispatcher;
    
    private final List<Point> inboundDocks = new ArrayList<>();
    private final List<Point> outboundDocks = new ArrayList<>();
    private final List<Point> chargers = new ArrayList<>();
    private final List<Point> parkingSpots = new ArrayList<>();
    private final List<Point> allShelfLocations = new ArrayList<>();
    
    private final Map<Point, Package> shelfInventory = new HashMap<>();
    private final Map<String, Point> itemLocations = new HashMap<>();
    private final Set<Point> reservedResources = new HashSet<>();
    private final PriorityQueue<Order> inboundQueue = new PriorityQueue<>();
    private final PriorityQueue<Order> outboundQueue = new PriorityQueue<>();
    private final Map<String, Order> robotAssignments = new HashMap<>();
    
    private int ordersCompleted = 0;
    private long tickCount = 0;
    private final Set<String> warnedRobots = new HashSet<>();
    
    // Time-Space Reservation: Tick -> (Point -> RobotId)
    private final Map<Long, Map<Point, String>> reservationTable = new HashMap<>();

    public WarehouseController(int width, int height) {
        this.grid = new Grid(width, height);
        this.robots = new ArrayList<>();
        this.support = new PropertyChangeSupport(this);
        this.highwayManager = new HighwayStrategy();
        this.dispatcher = new Dispatcher(this);
        this.trafficManager = new TrafficManager(this);
        this.metricsCollector = new MetricsCollector();
        this.stuckMonitor = new StuckMonitor();
        this.simulationEngine = new SimulationEngine();
        this.dockDispatcher = new DockDispatcher();
    }
    
    public synchronized void resetSimulation(int robotCount) {
        metricsCollector.dumpToCSV("warehouse_metrics.csv");
        
        robots.clear();
        inboundQueue.clear();
        outboundQueue.clear();
        shelfInventory.clear();
        itemLocations.clear();
        reservedResources.clear();
        robotAssignments.clear();
        ordersCompleted = 0;
        tickCount = 0;
        metricsCollector.clear();
        reservationTable.clear();
        stuckMonitor.clear();
        simulationEngine.clear();
        dockDispatcher.clear();

        startSimulation(robotCount);
    }

    public synchronized void startSimulation(int robotCount) {
        List<Robot> scenarioRobots = ScenarioLoader.loadGridAndRobots("/scenarios/mega_warehouse.json", this.grid);

        this.robots.clear();
        int targetFleet = robotCount > 0 ? robotCount : (scenarioRobots != null && !scenarioRobots.isEmpty() ? scenarioRobots.size() : 10);
        spawnSmartFleet(targetFleet);
        scanForLocations();
        highwayManager.analyzeMap(grid);
        loadOrders();
        System.out.println("✅ SCENARIO LOADED. KIVA OS v2.0 ONLINE. Fleet size: " + robots.size() + ". Highway Rules Active.");
    }

    private void scanForLocations() {
        List<Integer> dockRows = new ArrayList<>();
        for (int y = 0; y < grid.getHeight(); y++) {
            if (grid.getTile(0, y) == TileType.INBOUND_DOCK || grid.getTile(grid.getWidth()-1, y) == TileType.OUTBOUND_DOCK) {
                dockRows.add(y);
            }
        }

        int cleared = 0;
        for (int y : dockRows) {
            for (int x = 5; x < grid.getWidth() - 5; x++) {
                if (grid.getTile(x, y) == TileType.SHELF) {
                    grid.setTile(x, y, TileType.EMPTY);
                    cleared++;
                }
            }
        }
        if (cleared > 0) System.out.println("✅ BRAIN: Auto-corrected layout. Removed " + cleared + " blocking shelves to create access corridors.");

        inboundDocks.clear(); outboundDocks.clear(); chargers.clear(); parkingSpots.clear(); allShelfLocations.clear();
        for (int x = 0; x < grid.getWidth(); x++) {
            for (int y = 0; y < grid.getHeight(); y++) {
                TileType t = grid.getTile(x, y);
                Point p = new Point(x, y);
                if (t == TileType.INBOUND_DOCK) inboundDocks.add(p);
                else if (t == TileType.OUTBOUND_DOCK) outboundDocks.add(p);
                else if (t == TileType.SHELF) allShelfLocations.add(p);
                else if (t == TileType.CHARGING_STATION) chargers.add(p);
                else if (t == TileType.EMPTY && x > 5) parkingSpots.add(p);
            }
        }
        if (inboundDocks.isEmpty()) inboundDocks.add(new Point(0,5));
        dockDispatcher.clear();
        for (Point d : inboundDocks) dockDispatcher.registerDock(d, 3);
        for (Point d : outboundDocks) dockDispatcher.registerDock(d, 3);
        System.out.println("✅ BRAIN: Layout Mapped. " + allShelfLocations.size() + " shelves, " + inboundDocks.size() + " inbound docks, " + outboundDocks.size() + " outbound docks.");
    }

    public synchronized void tick() {
        tickCount++;
        
        warnedRobots.clear();
        reservationTable.keySet().removeIf(t -> t < tickCount - 5);
        
        if (tickCount % 10 == 0) {
            long active = robots.stream().filter(r -> !r.isIdle()).count();
            int queueSize = inboundQueue.size() + outboundQueue.size();
            System.out.println("--- TICK " + tickCount + " [Active: " + active + "/" + robots.size() + ", Queue: " + queueSize + "] ---");
        }

        try {
            for (Robot r : robots) {
                try {
                    r.tick(grid, robots);
                } catch (BatteryDepletedException bde) {
                    // Robot crashed due to zero battery, mark state and notify
                    r.setState(RobotState.CRASHED);
                }
            }

            simulationEngine.runUntil(tickCount);
            trafficManager.manageChargingRobots();
            dispatcher.processSmartDispatcher();
            trafficManager.resolveTraffic();
            stuckMonitor.update(this);

            support.firePropertyChange("modelUpdate", null, tickCount);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // --- Fulfillment Logic Chain ---
    public void receiveOrder(Order order) {
        if (order == null) return;
        metricsCollector.log(tickCount, MetricsCollector.EventType.ORDER_QUEUED, order, order.getLocation(), "SYSTEM");
        if (order.getType() == Order.Type.INBOUND) {
            inboundQueue.add(order);
        } else {
            outboundQueue.add(order);
        }
        simulationEngine.schedule(new OrderArrivalEvent(
            tickCount, 1, simulationEngine.nextSequenceId(), order, ord -> {}
        ));
    }

    public void stowPackage(Robot robot, Order order, Point shelf) {
        robot.startStowing(shelf);
        robotAssignments.put(robot.getId(), order);
        order.setLocation(shelf);
        reservedResources.add(shelf);
    }

    public void pickPackage(Robot robot, Order order, Point shelf) {
        robot.startPicking(shelf);
        robotAssignments.put(robot.getId(), order);
        order.setLocation(shelf);
        reservedResources.add(shelf);
    }

    public void shipPackage(Robot robot, Order order, Point dock) {
        robot.startShipping(dock);
        order.setFinalDestination(dock);
        reservedResources.add(dock);
    }

    public void sendRobotToCharge(Robot robot) {
        if (chargers.isEmpty()) return;
        chargers.stream()
            .filter(c -> !reservedResources.contains(c) && !isTileOccupied(c))
            .min(Comparator.comparingDouble(c -> c.distance(robot.getX(), robot.getY())))
            .ifPresent(charger -> {
                List<Point> path = highwayManager.computeHighwayPath(
                    new Point(robot.getX(), robot.getY()), charger, grid, Collections.emptySet(),
                    this::isReserved, this::getCongestionPenalty, tickCount
                );
                if (!path.isEmpty()) {
                    robot.setPath(path);
                    robot.setTarget(charger);
                    reservedResources.add(charger);
                    reservePath(path, tickCount, robot.getId());
                }
            });
    }

    public boolean isTileOccupied(Point p) {
        for (Robot r : robots) {
            if (r.getX() == p.x && r.getY() == p.y) {
                return true;
            }
        }
        return false;
    }

    public void spawnSmartFleet(int count) {
        robots.clear();
        Random rand = new Random(42);
        int spawned = 0;
        int attempts = 0;
        while (spawned < count && attempts++ < 3000) {
            int x = rand.nextInt(grid.getWidth());
            int y = rand.nextInt(grid.getHeight());
            Point p = new Point(x, y);
            if (grid.getTile(x, y) == TileType.EMPTY && !isTileOccupied(p)) {
                String type = (spawned % 4 == 0) ? "FAST" : "STANDARD";
                robots.add(AgentFactory.createRobot(type, "R" + (spawned + 1), x, y));
                spawned++;
            }
        }
    }

    public void setOrderProfile(String profile, int count) {
        inboundQueue.clear();
        outboundQueue.clear();
        shelfInventory.clear();
        itemLocations.clear();

        // 1. Pre-stock shelves with inventory for Outbound orders
        int preStockCount = Math.min(count / 2, Math.max(10, allShelfLocations.size() / 4));
        Random rand = new Random(123);
        List<Point> shuffledShelves = new ArrayList<>(allShelfLocations);
        Collections.shuffle(shuffledShelves, rand);

        for (int i = 0; i < preStockCount; i++) {
            Point shelf = shuffledShelves.get(i);
            double weight = 2.0 + (i % 20);
            Package.Priority priority = (i % 4 == 0) ? Package.Priority.HIGH : Package.Priority.NORMAL;
            Package pkg = new Package(weight, priority);
            String itemDesc = "STOCK-" + (i + 1);
            shelfInventory.put(shelf, pkg);
            itemLocations.put(itemDesc, shelf);

            Point outDock = dockDispatcher.selectBestDock(outboundDocks, shelf);
            if (outDock == null) outDock = outboundDocks.isEmpty() ? new Point(grid.getWidth() - 1, 5) : outboundDocks.get(i % outboundDocks.size());
            Order outOrder = new Order("OUT-" + (i + 1), "Customer", "Dock", itemDesc, pkg, Order.Type.OUTBOUND);
            outOrder.setLocation(shelf);
            outOrder.setFinalDestination(outDock);
            outboundQueue.add(outOrder);
        }

        // 2. Queue Inbound orders arriving at Inbound Docks
        int inboundCount = count - preStockCount;
        for (int i = 0; i < inboundCount; i++) {
            double weight = 2.0 + (i % 25);
            Package.Priority priority = Package.Priority.NORMAL;
            if ("HIGH".equalsIgnoreCase(profile)) {
                priority = Package.Priority.HIGH;
                weight = 1.0 + (i % 5);
            } else if ("HEAVY".equalsIgnoreCase(profile)) {
                weight = 25.0 + (i % 25);
            } else if ("MIXED".equalsIgnoreCase(profile)) {
                priority = (i % 4 == 0) ? Package.Priority.HIGH : Package.Priority.NORMAL;
            }
            Package pkg = new Package(weight, priority);
            Point inDock = inboundDocks.isEmpty() ? new Point(0, 5) : inboundDocks.get(i % inboundDocks.size());
            Order inOrder = new Order("IN-" + (i + 1), "Supplier", inDock.x + "," + inDock.y, "ITEM-IN-" + (i + 1), pkg, Order.Type.INBOUND);
            inboundQueue.add(inOrder);
        }
    }

    private void loadOrders() {
        if (inboundQueue.isEmpty() && outboundQueue.isEmpty()) {
            setOrderProfile("MIXED", 200);
        }
    }

    public Robot getRobotAt(int x, int y) {
        for (Robot r : robots) {
            if (r.getX() == x && r.getY() == y) return r;
        }
        return null;
    }

    public Order getOrderForRobot(String robotId) {
        return robotAssignments.get(robotId);
    }

    public boolean isShelfOccupied(int x, int y) { return shelfInventory.containsKey(new Point(x, y)); }
    public void addObserver(PropertyChangeListener l) { support.addPropertyChangeListener(l); }
    
    public List<Point> getInboundDocks() { return inboundDocks; }
    public List<Point> getOutboundDocks() { return outboundDocks; }
    public List<Point> getChargers() { return chargers; }
    public List<Point> getParkingSpots() { return parkingSpots; }
    public List<Point> getAllShelfLocations() { return allShelfLocations; }
    public Map<Point, Package> getShelfInventory() { return shelfInventory; }
    public Map<String, Point> getItemLocations() { return itemLocations; }
    public Set<Point> getReservedResources() { return reservedResources; }
    public PriorityQueue<Order> getInboundQueue() { return inboundQueue; }
    public PriorityQueue<Order> getOutboundQueue() { return outboundQueue; }
    public Map<String, Order> getRobotAssignments() { return robotAssignments; }
    public Set<String> getWarnedRobots() { return warnedRobots; }
    public void incrementOrdersCompleted() { ordersCompleted++; }
    public int getOrdersCompleted() { return ordersCompleted; }
    public TrafficManager getTrafficManager() {
        return trafficManager;
    }

    public HighwayStrategy getHighwayManager() { return highwayManager; }
    public MetricsCollector getMetricsCollector() { return metricsCollector; }
    public StuckMonitor getStuckMonitor() { return stuckMonitor; }
    public SimulationEngine getSimulationEngine() { return simulationEngine; }
    public DockDispatcher getDockDispatcher() { return dockDispatcher; }
    public long getTickCount() { return tickCount; }

    public synchronized List<Robot> getRobots() { 
        return new ArrayList<>(robots);
    }
    
    // --- Time-Space Reservation Table ---
    public boolean isReserved(Point p, long time) {
        Map<Point, String> map = reservationTable.get(time);
        return map != null && map.containsKey(p);
    }

    public boolean isReservedByOther(Point p, long time, String robotId) {
        Map<Point, String> map = reservationTable.get(time);
        if (map == null) return false;
        String owner = map.get(p);
        return owner != null && !owner.equals(robotId);
    }

    public void reservePath(List<Point> path, long startTime) {
        reservePath(path, startTime, "SYSTEM");
    }

    public void reservePath(List<Point> path, long startTime, String robotId) {
        for (int i = 0; i < path.size(); i++) {
            long t = startTime + 1 + i;
            reservationTable.computeIfAbsent(t, k -> new HashMap<>()).put(path.get(i), robotId);
        }
    }

    public int getCongestionPenalty(Point p, long time) {
        int penalty = 0;
        for (long t = time + 1; t <= time + 3; t++) {
            Map<Point, String> map = reservationTable.get(t);
            if (map != null && map.containsKey(p)) {
                penalty += 20;
            }
        }
        return penalty;
    }

    public Grid getGrid() { return grid; }

    public double getTotalEnergyConsumed() {
        return robots.stream()
            .mapToDouble(r -> 100.0 - r.getBatteryLevel())
            .sum();
    }
}