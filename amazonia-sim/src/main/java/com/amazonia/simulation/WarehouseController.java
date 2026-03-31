package com.amazonia.simulation;

import com.amazonia.model.*;
import com.amazonia.model.Package; 
import com.amazonia.io.ScenarioLoader;
import com.amazonia.io.OrderLoader;
import java.awt.Point;
import java.util.*;
import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;

public class WarehouseController {
    private final Grid grid;
    private final List<Robot> robots;
    private final PropertyChangeSupport support;
    
    // Use the NEW Highway Strategy
    private final HighwayStrategy highwayManager;
    private final Dispatcher dispatcher;
    private final TrafficManager trafficManager;
    private final MetricsCollector metricsCollector;
    
    private final List<Point> inboundDocks = new ArrayList<>();
    private final List<Point> outboundDocks = new ArrayList<>();
    private final List<Point> chargers = new ArrayList<>();
    private final List<Point> parkingSpots = new ArrayList<>();
    private final List<Point> allShelfLocations = new ArrayList<>();
    
    private final Map<Point, Package> shelfInventory = new HashMap<>();
    private final Map<String, Point> itemLocations = new HashMap<>();
    private final Set<Point> reservedResources = new HashSet<>();
    // Separate Priority Queues for Inbound and Outbound flows
    private final PriorityQueue<Order> inboundQueue = new PriorityQueue<>();
    private final PriorityQueue<Order> outboundQueue = new PriorityQueue<>();
    private final Map<String, Order> robotAssignments = new HashMap<>();
    
    private int ordersCompleted = 0;
    private long tickCount = 0;
    private final Set<String> warnedRobots = new HashSet<>();
    
    // Time-Space Reservation: Tick -> Set of Reserved Points
    private final Map<Long, Set<Point>> reservationTable = new HashMap<>();

    public WarehouseController(int width, int height) {
        this.grid = new Grid(width, height);
        this.robots = new ArrayList<>();
        this.support = new PropertyChangeSupport(this);
        this.highwayManager = new HighwayStrategy(); // LOAD THE NEW BRAIN
        this.dispatcher = new Dispatcher(this);
        this.trafficManager = new TrafficManager(this);
        this.metricsCollector = new MetricsCollector();
    }
    
    /**
     * Resets the entire simulation state. Can be called by the UI "Regenerate" button.
     * This method clears all robots, orders, and inventory, then re-initializes
     * the simulation. It assumes the Grid has already been reloaded with a new
     * scenario by the caller (e.g., the MainWindow).
     * @param robotCount The number of robots to spawn in the new simulation.
     */
    public synchronized void resetSimulation(int robotCount) {
        // Auto-dump metrics before clearing
        metricsCollector.dumpToCSV("warehouse_metrics.csv");
        
        // Clear all dynamic state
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

        // Re-initialize the simulation with the current grid state
        startSimulation(robotCount);
    }

    public synchronized void startSimulation(int robotCount) {
        // The grid is created empty by the constructor. For the UI simulation,
        // we must load a scenario from a file to populate it.
        // The loader returns the list of robots defined in the scenario.
        List<Robot> scenarioRobots = ScenarioLoader.loadGridAndRobots("/scenarios/mega_warehouse.json", this.grid);

        this.robots.clear();
        if (scenarioRobots != null && !scenarioRobots.isEmpty()) {
            this.robots.addAll(scenarioRobots);
        } else {
            // Fallback to old behavior if loading fails or scenario has no robots.
            spawnSmartFleet(robotCount);
        }
        scanForLocations();
        highwayManager.analyzeMap(grid); // Build the traffic graph based on the new layout
        loadOrders();
        System.out.println("✅ SCENARIO LOADED. KIVA OS v2.0 ONLINE. Highway Rules Active.");
    }

    private void scanForLocations() {
        // 1. Initial Scan for Docks to determine corridors
        List<Integer> dockRows = new ArrayList<>();
        for (int y = 0; y < grid.getHeight(); y++) {
            if (grid.getTile(0, y) == TileType.INBOUND_DOCK || grid.getTile(grid.getWidth()-1, y) == TileType.OUTBOUND_DOCK) {
                dockRows.add(y);
            }
        }

        // 2. Enforce Access Corridors (Sanitize Grid)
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

        // 3. Full Scan to populate lists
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
        if(inboundDocks.isEmpty()) inboundDocks.add(new Point(0,5));
        System.out.println("✅ BRAIN: Layout Mapped. " + allShelfLocations.size() + " shelves, " + inboundDocks.size() + " inbound docks, " + outboundDocks.size() + " outbound docks.");
    }

    public synchronized void tick() {
        tickCount++;
        warnedRobots.clear(); // Reset warnings for this tick
        
        // Cleanup old reservations to free memory
        reservationTable.keySet().removeIf(t -> t < tickCount);
        
        if(tickCount % 10 == 0) { // Print more frequently for debugging
            long active = robots.stream().filter(r -> !r.isIdle()).count();
            int queueSize = inboundQueue.size() + outboundQueue.size();
            System.out.println("--- TICK " + tickCount + " [Active: " + active + "/" + robots.size() + ", Queue: " + queueSize + "] ---");
        }

        try {
            for (Robot r : robots) r.tick(grid, robots);

            trafficManager.manageChargingRobots();
            dispatcher.processSmartDispatcher();
            trafficManager.resolveTraffic();

            support.firePropertyChange("modelUpdate", ordersCompleted, inboundQueue.size() + outboundQueue.size());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public boolean isTileOccupied(Point p) {
        for (Robot r : robots) {
            if (r.getX() == p.x && r.getY() == p.y) {
                return true;
            }
        }
        return false;
    }

    private void spawnSmartFleet(int count) {
        Random rand = new Random();
        for (int i = 0; i < count; i++) {
            // Spawn in the "Access Zone" (x=1 to 4) to ensure they are connected but not blocking docks
            int x = 1 + rand.nextInt(4);
            int y = rand.nextInt(grid.getHeight());
            robots.add(new Robot("R" + i, x, y));
        }
    }

    private void loadOrders() {
        List<Order> loadedOrders = OrderLoader.loadOrders("/orders.json");
        if (loadedOrders != null && !loadedOrders.isEmpty()) {
            for (Order o : loadedOrders) {
                if (o.getType() == Order.Type.INBOUND) inboundQueue.add(o);
                else outboundQueue.add(o);
            }
        } else {
            // Fallback to generate dummy orders if loading fails
            for (int i = 0; i < 100; i++) {
                inboundQueue.add(new Order("SIM-" + i, "Sim", "N/A", "I", new Package(5.0, Package.Priority.NORMAL), Order.Type.INBOUND));
            }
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
    public HighwayStrategy getHighwayManager() { return highwayManager; }
    public MetricsCollector getMetricsCollector() { return metricsCollector; }
    public long getTickCount() { return tickCount; }

    public synchronized List<Robot> getRobots() { 
        return new ArrayList<>(robots); // Return a snapshot to prevent ConcurrentModificationException in UI
    }
    
    public boolean isReserved(Point p, long time) {
        return reservationTable.getOrDefault(time, Collections.emptySet()).contains(p);
    }

    public void reservePath(List<Point> path, long startTime) {
        for (int i = 0; i < path.size(); i++) {
            // path.get(0) is the first step, reached at startTime + 1
            long t = startTime + 1 + i;
            reservationTable.computeIfAbsent(t, k -> new HashSet<>()).add(path.get(i));
        }
    }

    public int getCongestionPenalty(Point p, long time) {
        int penalty = 0;
        // Look ahead window (e.g., 3 ticks) to penalize potential conflicts
        for (long t = time + 1; t <= time + 3; t++) {
            if (reservationTable.getOrDefault(t, Collections.emptySet()).contains(p)) {
                penalty += 20; // Significant penalty to discourage cutting it close
            }
        }
        return penalty;
    }
    public Grid getGrid() { return grid; }

    /**
     * Calculates the total energy consumed by all robots in the simulation.
     * Assumes robots start at 100% battery.
     * @return The sum of energy consumed.
     */
    public double getTotalEnergyConsumed() {
        return robots.stream()
            .mapToDouble(r -> 100.0 - r.getBatteryLevel())
            .sum();
    }
}