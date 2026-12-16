package com.warehouse.simulation;

import com.warehouse.des.DockDispatcher;
import com.warehouse.des.SimContext;
import com.warehouse.des.SimulationEngine;
import com.warehouse.des.events.ChargingCompletedEvent;
import com.warehouse.des.events.MoveEvent;
import com.warehouse.des.events.OrderArrivalEvent;
import com.warehouse.des.events.TaskCompleteEvent;
import com.warehouse.io.InvalidScenarioException;
import com.warehouse.io.ScenarioLoader;
import com.warehouse.model.*;
import com.warehouse.model.Package;

import java.awt.Point;
import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.*;

/**
 * Encapsulated Discrete Event Simulation (DES) warehouse coordinator.
 * Manages immutable {@link Position} stations ({@link DockStation}, {@link ChargingStation}, {@link ShelfStation}),
 * per-robot asynchronous {@link MoveEvent} chains at irregular timestamps, and strict unmodifiable collection views.
 */
public class WarehouseController {
    private Grid grid;
    private final List<Robot> robots;
    private final EntityRegistry<Robot> robotRegistry = new EntityRegistry<>();
    private final PropertyChangeSupport support;
    private final SimulationConfig config;

    // Pluggable Pathfinding Strategies
    private final HighwayStrategy highwayManager;
    private final AStarStrategy aStarStrategy;
    private final GreedyPathStrategy greedyStrategy;

    // Pluggable Task Assignment Strategies
    private final BatteryAwareAssigner batteryAwareAssigner;
    private final NearestRobotAssigner nearestRobotAssigner;
    private final RoundRobinAssigner roundRobinAssigner;

    private final Dispatcher dispatcher;
    private final TrafficManager trafficManager;
    private final MetricsCollector metricsCollector;
    private final StuckMonitor stuckMonitor;
    private final SimulationEngine simulationEngine;
    private final DockDispatcher dockDispatcher;

    // Polymorphic Station Registry indexed by immutable Position
    private final Map<Position, Station> stations = new HashMap<>();

    private final List<Point> inboundDocks = new ArrayList<>();
    private final List<Point> outboundDocks = new ArrayList<>();
    private final List<Point> chargers = new ArrayList<>();
    private final List<Point> parkingSpots = new ArrayList<>();
    private final List<Point> allShelfLocations = new ArrayList<>();

    private final Map<Point, Package> shelfInventory = new HashMap<>();
    private final Map<String, Point> itemLocations = new HashMap<>();
    private final Set<Point> reservedResources = new HashSet<>();
    private final Map<String, Point> activeInboundDockAllocations = new HashMap<>();
    private PriorityQueue<Order> inboundQueue;
    private PriorityQueue<Order> outboundQueue;
    private final Map<String, Order> robotAssignments = new HashMap<>();

    // Per-robot asynchronous DES scheduling tracker
    private final Set<String> scheduledRobots = new HashSet<>();

    private int ordersCompleted = 0;
    private double totalCompletionLatencyTicks = 0.0;
    private long tickCount = 0;
    private int dynamicOrderSeq = 1000;
    private int nextRobotSeq = 1;
    private double cumulativeEnergyConsumed = 0.0;
    private long collisionBoundariesHandled = 0;
    private final Set<String> warnedRobots = new HashSet<>();

    // Time-Space Reservation: Tick -> (Point -> RobotId)
    private final Map<Long, Map<Point, String>> reservationTable = new HashMap<>();

    public WarehouseController(int width, int height) {
        this.config = new SimulationConfig();
        this.config.setGridWidth(width);
        this.config.setGridHeight(height);
        this.grid = new Grid(width, height);
        this.robots = new ArrayList<>();
        this.support = new PropertyChangeSupport(this);

        this.highwayManager = new HighwayStrategy();
        this.aStarStrategy = new AStarStrategy();
        this.greedyStrategy = new GreedyPathStrategy();

        this.batteryAwareAssigner = new BatteryAwareAssigner();
        this.nearestRobotAssigner = new NearestRobotAssigner();
        this.roundRobinAssigner = new RoundRobinAssigner();

        Comparator<Order> cmp = config.buildOrderComparator();
        this.inboundQueue = new PriorityQueue<>(11, cmp);
        this.outboundQueue = new PriorityQueue<>(11, cmp);

        this.dispatcher = new Dispatcher(this);
        this.trafficManager = new TrafficManager(this);
        this.metricsCollector = new MetricsCollector();
        this.stuckMonitor = new StuckMonitor();
        this.simulationEngine = new SimulationEngine();
        this.dockDispatcher = new DockDispatcher();
    }

    public SimulationConfig getConfig() { return config; }

    public PathfindingStrategy getActivePathfinder() {
        return switch (config.getPathfindingMode()) {
            case PURE_ASTAR -> aStarStrategy;
            case GREEDY_BEST_FIRST -> greedyStrategy;
            case HIGHWAY_ASTAR -> highwayManager;
        };
    }

    public TaskAssignmentStrategy getActiveAssigner() {
        return switch (config.getAssignmentMode()) {
            case NEAREST_GREEDY -> nearestRobotAssigner;
            case ROUND_ROBIN -> roundRobinAssigner;
            case BATTERY_SPECIALIST -> batteryAwareAssigner;
        };
    }

    public List<Point> computePath(Point start, Point end, Set<Point> obstacles) {
        return getActivePathfinder().computeAwarePath(
                start, end, grid, obstacles,
                this::isReserved, this::getCongestionPenalty, tickCount
        );
    }

    public synchronized void applyRuntimePolicies() {
        for (Robot r : robots) {
            r.setDrainMultiplier(config.getBatteryDrainMultiplier());
        }
        Comparator<Order> cmp = config.buildOrderComparator();
        List<Order> inCopy = new ArrayList<>(inboundQueue);
        List<Order> outCopy = new ArrayList<>(outboundQueue);
        inboundQueue = new PriorityQueue<>(Math.max(11, inCopy.size()), cmp);
        outboundQueue = new PriorityQueue<>(Math.max(11, outCopy.size()), cmp);
        inboundQueue.addAll(inCopy);
        outboundQueue.addAll(outCopy);
    }

    public synchronized void resetSimulation(int robotCount) {
        config.setFleetSize(robotCount);
        applyConfigurationAndReset();
    }

    public synchronized void applyConfigurationAndReset() {
        robots.clear();
        scheduledRobots.clear();
        Comparator<Order> cmp = config.buildOrderComparator();
        inboundQueue = new PriorityQueue<>(11, cmp);
        outboundQueue = new PriorityQueue<>(11, cmp);
        shelfInventory.clear();
        itemLocations.clear();
        reservedResources.clear();
        activeInboundDockAllocations.clear();
        robotAssignments.clear();
        stations.clear();
        ordersCompleted = 0;
        totalCompletionLatencyTicks = 0.0;
        tickCount = 0;
        cumulativeEnergyConsumed = 0.0;
        collisionBoundariesHandled = 0;
        metricsCollector.clear();
        reservationTable.clear();
        stuckMonitor.clear();
        simulationEngine.clear();
        dockDispatcher.clear();

        startSimulation(config.getFleetSize());
    }

    public synchronized void startSimulation(int robotCount) {
        config.setFleetSize(robotCount);

        int targetW = config.getGridWidth();
        int targetH = config.getGridHeight();
        if (config.getScenarioSource() == SimulationConfig.ScenarioSource.MEGA_WAREHOUSE) {
            int[] dims = ScenarioLoader.peekResourceDimensions("/scenarios/mega_warehouse.json", 70, 60);
            targetW = dims[0];
            targetH = dims[1];
        } else if (config.getScenarioSource() == SimulationConfig.ScenarioSource.BASIC_LAYOUT) {
            int[] dims = ScenarioLoader.peekResourceDimensions("/scenarios/basic_layout1.json", 90, 60);
            targetW = dims[0];
            targetH = dims[1];
        } else if (config.getScenarioSource() == SimulationConfig.ScenarioSource.CUSTOM_FILE
                && config.getCustomScenarioFile() != null) {
            try {
                int[] dims = ScenarioLoader.peekDimensions(config.getCustomScenarioFile());
                targetW = dims[0];
                targetH = dims[1];
                config.setGridWidth(targetW);
                config.setGridHeight(targetH);
            } catch (InvalidScenarioException e) {
                System.err.println("⚠️ Custom scenario dimension check failed: " + e.getMessage());
            }
        }

        if (grid.getWidth() != targetW || grid.getHeight() != targetH) {
            this.grid = new Grid(targetW, targetH);
        } else {
            this.grid.clear();
        }

        List<Robot> scenarioRobots = null;
        switch (config.getScenarioSource()) {
            case BASIC_LAYOUT -> {
                scenarioRobots = ScenarioLoader.loadGridAndRobots("/scenarios/basic_layout1.json", this.grid);
                ensureEssentialFacilities();
            }
            case PROCEDURAL -> ProceduralLayoutGenerator.generate(this.grid, config);
            case CUSTOM_FILE -> {
                if (config.getCustomScenarioFile() != null) {
                    try {
                        scenarioRobots = ScenarioLoader.loadFromFile(config.getCustomScenarioFile(), this.grid);
                    } catch (InvalidScenarioException e) {
                        System.err.println("⚠️ Failed loading custom file, falling back to procedural: " + e.getMessage());
                        ProceduralLayoutGenerator.generate(this.grid, config);
                    }
                } else {
                    ProceduralLayoutGenerator.generate(this.grid, config);
                }
            }
            case MEGA_WAREHOUSE -> scenarioRobots = ScenarioLoader.loadGridAndRobots("/scenarios/mega_warehouse.json", this.grid);
        }

        this.robots.clear();
        this.robotRegistry.clear();
        this.scheduledRobots.clear();
        scanForLocations();
        highwayManager.analyzeMap(grid);

        int targetFleet = robotCount > 0 ? robotCount
                : (scenarioRobots != null && !scenarioRobots.isEmpty() ? scenarioRobots.size() : 10);

        if (config.getScenarioSource() == SimulationConfig.ScenarioSource.CUSTOM_FILE
                && scenarioRobots != null && !scenarioRobots.isEmpty() && robotCount == scenarioRobots.size()) {
            for (Robot sr : scenarioRobots) {
                if (grid.isValid(sr.getPosition()) && grid.getTile(sr.getPosition()) != TileType.SHELF) {
                    sr.setDrainMultiplier(config.getBatteryDrainMultiplier());
                    robots.add(sr);
                    robotRegistry.register(sr);
                }
            }
            nextRobotSeq = robots.size() + 1;
        } else {
            spawnSmartFleet(targetFleet);
        }

        loadOrders();
        System.out.println("✅ DES ENGINE ONLINE [" + grid.getWidth() + "x" + grid.getHeight() + "]. Fleet: "
                + robots.size() + " | Stations: " + stations.size()
                + " | Staging Bays: " + parkingSpots.size()
                + " | Pathfinder: " + config.getPathfindingMode());
    }

    private void ensureEssentialFacilities() {
        boolean hasIn = false, hasOut = false, hasCharger = false;
        for (int x = 0; x < grid.getWidth(); x++) {
            for (int y = 0; y < grid.getHeight(); y++) {
                TileType t = grid.getTile(x, y);
                if (t == TileType.INBOUND_DOCK) hasIn = true;
                else if (t == TileType.OUTBOUND_DOCK) hasOut = true;
                else if (t == TileType.CHARGING_STATION) hasCharger = true;
            }
        }
        if (!hasIn) grid.setTile(0, grid.getHeight() / 2, TileType.INBOUND_DOCK);
        if (!hasOut) grid.setTile(grid.getWidth() - 1, grid.getHeight() / 2, TileType.OUTBOUND_DOCK);
        if (!hasCharger) {
            for (int x = 3; x < Math.min(grid.getWidth() - 2, 13); x += 2) {
                if (grid.getTile(x, 0) == TileType.EMPTY) {
                    grid.setTile(x, 0, TileType.CHARGING_STATION);
                }
            }
        }
    }

    /**
     * Clean public initializer for custom/evolved layouts without reflection hacks.
     */
    public synchronized void initializeCustomLayout(int robotCount) {
        scanForLocations();
        highwayManager.analyzeMap(grid);
        spawnSmartFleet(robotCount);
        loadOrders();
    }

    /**
     * Replaces the active robot fleet safely (used by tests and custom scenario setups without reflection).
     */
    public synchronized void replaceRobots(List<Robot> customRobots) {
        this.robots.clear();
        this.robotRegistry.clear();
        this.scheduledRobots.clear();
        if (customRobots != null) {
            this.robots.addAll(customRobots);
            this.robotRegistry.registerAll(customRobots);
        }
    }

    public EntityRegistry<Robot> getRobotRegistry() {
        return robotRegistry;
    }

    public Optional<Robot> findRobotById(String id) {
        return robotRegistry.findById(id);
    }

    public synchronized void scanForLocations() {
        List<Integer> dockRows = new ArrayList<>();
        for (int y = 0; y < grid.getHeight(); y++) {
            if (grid.getTile(0, y) == TileType.INBOUND_DOCK
                    || grid.getTile(grid.getWidth() - 1, y) == TileType.OUTBOUND_DOCK) {
                dockRows.add(y);
            }
        }

        int cleared = 0;
        for (int y : dockRows) {
            for (int x = 1; x < grid.getWidth() - 1; x++) {
                if (grid.getTile(x, y) == TileType.SHELF) {
                    grid.setTile(x, y, TileType.EMPTY);
                    cleared++;
                }
            }
        }
        if (cleared > 0) {
            System.out.println("✅ BRAIN: Auto-cleared " + cleared + " blocking shelves on dock corridors.");
        }

        indexFacilitiesFromGrid(dockRows, true);
    }

    private void indexFacilitiesFromGrid(List<Integer> dockRows, boolean ensureFallbackDocks) {
        inboundDocks.clear();
        outboundDocks.clear();
        chargers.clear();
        parkingSpots.clear();
        allShelfLocations.clear();
        stations.clear();

        int w = grid.getWidth();
        int h = grid.getHeight();
        int cap = config.getDockCapacity();

        List<Point> primaryStaging = new ArrayList<>();
        List<Point> fallbackStaging = new ArrayList<>();
        List<DockStation> discoveredDocks = new ArrayList<>();

        for (int x = 0; x < w; x++) {
            for (int y = 0; y < h; y++) {
                TileType t = grid.getTile(x, y);
                Point p = new Point(x, y);
                Position pos = new Position(x, y);
                if (t == TileType.INBOUND_DOCK) {
                    inboundDocks.add(p);
                    DockStation ds = new DockStation("IN-" + pos, pos, DockStation.Direction.INBOUND, cap);
                    stations.put(pos, ds);
                    discoveredDocks.add(ds);
                } else if (t == TileType.OUTBOUND_DOCK) {
                    outboundDocks.add(p);
                    DockStation ds = new DockStation("OUT-" + pos, pos, DockStation.Direction.OUTBOUND, cap);
                    stations.put(pos, ds);
                    discoveredDocks.add(ds);
                } else if (t == TileType.SHELF) {
                    allShelfLocations.add(p);
                    ShelfStation shf = new ShelfStation("SHF-" + pos, pos);
                    Package existing = shelfInventory.get(p);
                    if (existing != null) {
                        shf.acceptStow("STOCK", existing);
                    }
                    stations.put(pos, shf);
                } else if (t == TileType.CHARGING_STATION) {
                    chargers.add(p);
                    stations.put(pos, new ChargingStation("CHG-" + pos, pos));
                } else if (t == TileType.EMPTY) {
                    boolean safeFromDocks = (x >= 7 && x <= w - 8);
                    boolean inStagingBand = (y >= 2 && y <= 4) || (y >= h - 4 && y <= h - 2);
                    if (safeFromDocks && inStagingBand && !dockRows.contains(y)) {
                        primaryStaging.add(p);
                    } else if (x >= 5 && x <= w - 6 && y >= 2 && y <= h - 2) {
                        fallbackStaging.add(p);
                    }
                }
            }
        }

        if (!primaryStaging.isEmpty()) {
            parkingSpots.addAll(primaryStaging);
        } else {
            parkingSpots.addAll(fallbackStaging);
        }

        if (ensureFallbackDocks) {
            if (inboundDocks.isEmpty()) {
                Point fallbackIn = new Point(0, Math.min(5, h - 1));
                inboundDocks.add(fallbackIn);
                Position pos = Position.from(fallbackIn);
                DockStation ds = new DockStation("IN-" + pos, pos, DockStation.Direction.INBOUND, cap);
                stations.put(pos, ds);
                discoveredDocks.add(ds);
            }
            if (outboundDocks.isEmpty()) {
                Point fallbackOut = new Point(w - 1, Math.min(5, h - 1));
                outboundDocks.add(fallbackOut);
                Position pos = Position.from(fallbackOut);
                DockStation ds = new DockStation("OUT-" + pos, pos, DockStation.Direction.OUTBOUND, cap);
                stations.put(pos, ds);
                discoveredDocks.add(ds);
            }
        }

        dockDispatcher.clear();
        activeInboundDockAllocations.clear();
        for (DockStation dockStation : discoveredDocks) {
            dockDispatcher.registerStation(dockStation);
        }
    }

    /**
     * Advances the Discrete Event Simulation (DES) calendar by 1.0 simulated time unit.
     * Every active robot runs its own asynchronous {@link MoveEvent} chain at its polymorphic
     * {@link Robot#getStepDuration()} interval (e.g. 0.50 for FastRobot, 1.0 for StandardRobot, 1.15 for loaded HeavyCarrier).
     */
    public synchronized void tick() {
        tickCount++;
        double targetTime = (double) tickCount;

        warnedRobots.clear();
        reservationTable.keySet().removeIf(t -> t < tickCount - 5);

        // 1. Schedule Continuous Closed-Loop DES OrderArrivalEvent if enabled
        int rate = config.getContinuousOrdersPer100Ticks();
        if (rate > 0) {
            int interval = Math.max(2, 100 / rate);
            if (tickCount % interval == 0) {
                Order nextOrder = buildClosedLoopOrder(config.getOrderProfile());
                if (nextOrder != null) {
                    simulationEngine.schedule(new OrderArrivalEvent(
                            targetTime - 0.8, 1, simulationEngine.nextSequenceId(),
                            nextOrder, this::enqueueOrderFromDesEvent
                    ));
                }
            }
        }

        // 2. Schedule DES Dispatch & Charger Management Event
        simulationEngine.schedule(new MoveEvent(
                targetTime - 0.6, 1, simulationEngine.nextSequenceId(),
                ctx -> {
                    executeChargingTicks(ctx);
                    dispatcher.processSmartDispatcher();
                    ensureAllActiveRobotsScheduled(ctx);
                }
        ));

        // 3. Schedule DES Deadlock Supervision Event at end of frame
        simulationEngine.schedule(new MoveEvent(
                targetTime, 4, simulationEngine.nextSequenceId(),
                ctx -> stuckMonitor.update(this)
        ));

        try {
            simulationEngine.runUntil(targetTime);

            if (tickCount % 25 == 0) {
                long active = robots.stream().filter(r -> !r.isIdle() || robotAssignments.containsKey(r.getId())).count();
                int queueSize = inboundQueue.size() + outboundQueue.size();
                System.out.printf("--- DES t=%.1f [Events=%d | Active=%d/%d | Queued=%d | Done=%d | ShelfFill=%.0f%%] ---%n",
                        simulationEngine.getCurrentTime(), simulationEngine.getProcessedEventCount(),
                        active, robots.size(), queueSize, ordersCompleted, getShelfOccupancyPercent());
            }

            support.firePropertyChange("modelUpdate", null, tickCount);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void executeChargingTicks(SimContext ctx) {
        for (Robot r : robots) {
            if (r.isCharging()) {
                r.tick(grid, robots);
                if (!r.isCharging() && r.getBatteryLevel() >= 99.9) {
                    simulationEngine.schedule(new ChargingCompletedEvent(
                            ctx.getCurrentTime(), 1, simulationEngine.nextSequenceId(), r,
                            chargedRobot -> trafficManager.onDesChargingCompleted(chargedRobot)
                    ));
                }
            }
        }
        trafficManager.manageChargingRobots();
    }

    /**
     * Ensures every active/non-charging robot has an asynchronous per-agent {@link MoveEvent} on the DES calendar.
     */
    public void ensureRobotScheduled(Robot r) {
        ensureRobotScheduled(r, simulationEngine);
    }

    private void ensureAllActiveRobotsScheduled(SimContext ctx) {
        for (Robot r : robots) {
            if (r.getState() == RobotState.CRASHED || r.isCharging()) continue;
            boolean needsStep = !r.getPath().isEmpty()
                    || r.getTarget() != null
                    || robotAssignments.containsKey(r.getId())
                    || isOnDockOrStationApron(r);
            if (needsStep) {
                ensureRobotScheduled(r, ctx);
            }
        }
    }

    private boolean isOnDockOrStationApron(Robot r) {
        return r.getX() <= 6 || r.getX() >= grid.getWidth() - 7
                || r.getY() <= 1 || grid.getTile(r.getPosition()) != TileType.EMPTY;
    }

    private void ensureRobotScheduled(Robot r, SimContext ctx) {
        if (r == null || r.getState() == RobotState.CRASHED || r.isCharging()) return;
        if (!scheduledRobots.add(r.getId())) return;

        // Slight deterministic micro-jitter by robot ID breaks artificial lockstep while preserving determinism
        double stepDt = Math.max(0.25, r.getStepDuration());
        double nextTime = ctx.getCurrentTime() + Math.min(0.45, stepDt * 0.45);
        schedulePerRobotMove(r, nextTime, ctx);
    }

    private void schedulePerRobotMove(Robot r, double eventTime, SimContext ctx) {
        int priority = 5 - Math.min(4, trafficManager.getRobotPriority(r)); // Higher robot priority -> lower DES priority int
        ctx.schedule(new MoveEvent(eventTime, priority, ctx.nextSequenceId(), simCtx -> {
            scheduledRobots.remove(r.getId());
            if (!robots.contains(r) || r.getState() == RobotState.CRASHED || r.isCharging()) {
                return;
            }
            double beforeBatt = r.getBatteryLevel();
            boolean shouldContinue = trafficManager.executeAsynchronousRobotStep(r, simCtx);
            double afterBatt = r.getBatteryLevel();
            if (afterBatt < beforeBatt) {
                cumulativeEnergyConsumed += (beforeBatt - afterBatt);
            }
            if (shouldContinue && r.getState() != RobotState.CRASHED && !r.isCharging()) {
                double nextDt = Math.max(0.25, r.getStepDuration());
                if (scheduledRobots.add(r.getId())) {
                    schedulePerRobotMove(r, simCtx.getCurrentTime() + nextDt, simCtx);
                }
            }
        }));
    }

    private void enqueueOrderFromDesEvent(Order order) {
        if (order == null) return;
        order.setArrivalSimTime(simulationEngine.getCurrentTime());
        metricsCollector.log(tickCount, MetricsCollector.EventType.ORDER_QUEUED, order, order.getLocation(), "DES-ARRIVAL");
        if (order.getType() == Order.Type.INBOUND) {
            inboundQueue.add(order);
        } else {
            outboundQueue.add(order);
        }
    }

    private Order buildClosedLoopOrder(String profile) {
        int seq = ++dynamicOrderSeq;
        Random rand = new Random(tickCount * 31 + seq);

        Set<Point> claimedShelves = new HashSet<>(reservedResources);
        for (Order o : outboundQueue) {
            if (o.getLocation() != null) claimedShelves.add(o.getLocation());
        }
        for (Order o : robotAssignments.values()) {
            if (o.getLocation() != null) claimedShelves.add(o.getLocation());
        }

        List<Map.Entry<String, Point>> availableStock = new ArrayList<>();
        for (Map.Entry<String, Point> entry : itemLocations.entrySet()) {
            Point p = entry.getValue();
            if (shelfInventory.containsKey(p) && !claimedShelves.contains(p)) {
                availableStock.add(entry);
            }
        }

        int totalShelves = Math.max(1, allShelfLocations.size());
        double fillRatio = (double) shelfInventory.size() / totalShelves;
        int freeShelves = totalShelves - shelfInventory.size() - inboundQueue.size();

        boolean makeOutbound;
        if (availableStock.isEmpty()) {
            makeOutbound = false;
        } else if (freeShelves <= 5 || fillRatio > 0.60) {
            makeOutbound = true;
        } else if (fillRatio < 0.30) {
            makeOutbound = (rand.nextInt(4) == 0);
        } else {
            makeOutbound = (seq % 2 == 0);
        }

        if (makeOutbound && !availableStock.isEmpty()) {
            Map.Entry<String, Point> stock = availableStock.get(rand.nextInt(availableStock.size()));
            Point shelf = stock.getValue();
            Package pkg = shelfInventory.getOrDefault(shelf, buildPackageForProfile(profile, seq));
            Order outOrder = new Order("OUT-D" + seq, "LiveCustomer", "Outbound", stock.getKey(), pkg, Order.Type.OUTBOUND);
            outOrder.setLocation(shelf);
            return outOrder;
        } else if (freeShelves > 0) {
            Package pkg = buildPackageForProfile(profile, seq);
            Point inDock = inboundDocks.get(seq % inboundDocks.size());
            Order inOrder = new Order("IN-D" + seq, "LiveSupplier", inDock.x + "," + inDock.y,
                    "ITEM-D" + seq, pkg, Order.Type.INBOUND);
            inOrder.setLocation(inDock);
            return inOrder;
        }
        return null;
    }

    public synchronized int injectLiveOrders(int count, String profile) {
        int injected = 0;
        double baseTime = simulationEngine.getCurrentTime();
        for (int i = 0; i < count; i++) {
            Order ord = buildClosedLoopOrder(profile);
            if (ord == null) {
                int seq = ++dynamicOrderSeq;
                Package pkg = buildPackageForProfile(profile, seq);
                Point inDock = inboundDocks.get(seq % inboundDocks.size());
                ord = new Order("IN-D" + seq, "LiveSupplier", inDock.x + "," + inDock.y,
                        "ITEM-D" + seq, pkg, Order.Type.INBOUND);
                ord.setLocation(inDock);
            }
            receiveOrder(ord);
            ord.setArrivalSimTime(baseTime);
            injected++;
        }
        return injected;
    }

    private Package buildPackageForProfile(String profile, int index) {
        double weight = 2.0 + (index % 25);
        Package.Priority priority = Package.Priority.NORMAL;
        if ("HIGH".equalsIgnoreCase(profile) || "HIGH_PRIORITY".equalsIgnoreCase(profile)) {
            priority = Package.Priority.HIGH;
            weight = 1.0 + (index % 6);
        } else if ("HEAVY".equalsIgnoreCase(profile)) {
            weight = 25.0 + (index % 25);
            priority = (index % 5 == 0) ? Package.Priority.HIGH : Package.Priority.NORMAL;
        } else {
            priority = (index % 4 == 0) ? Package.Priority.HIGH
                    : ((index % 7 == 0) ? Package.Priority.LOW : Package.Priority.NORMAL);
        }
        return new Package(weight, priority);
    }

    // --- Live Fleet & Floor Editing ---
    public synchronized Robot addLiveRobot(String type) {
        for (Point spot : parkingSpots) {
            if (grid.getTile(spot.x, spot.y) == TileType.EMPTY && !isTileOccupied(spot)) {
                return spawnSingleRobot(type, spot.x, spot.y);
            }
        }
        Random rand = new Random(System.nanoTime());
        for (int attempts = 0; attempts < 1000; attempts++) {
            int x = rand.nextInt(grid.getWidth());
            int y = rand.nextInt(grid.getHeight());
            if (grid.getTile(x, y) == TileType.EMPTY && !isTileOccupied(new Point(x, y))) {
                return spawnSingleRobot(type, x, y);
            }
        }
        return null;
    }

    public synchronized Robot spawnSingleRobot(String type, int x, int y) {
        if (!grid.isValid(x, y) || grid.getTile(x, y) == TileType.SHELF || isTileOccupied(new Point(x, y))) {
            return null;
        }
        String id = "R" + (nextRobotSeq++);
        Robot r = AgentFactory.createRobot(type, id, x, y);
        r.setDrainMultiplier(config.getBatteryDrainMultiplier());
        robots.add(r);
        robotRegistry.register(r);
        config.setFleetSize(robots.size());
        support.firePropertyChange("modelUpdate", null, tickCount);
        return r;
    }

    public synchronized boolean removeOneIdleRobot() {
        for (int i = robots.size() - 1; i >= 0; i--) {
            Robot r = robots.get(i);
            if (!robotAssignments.containsKey(r.getId()) && !r.hasLoad()) {
                releaseNonOrderTarget(r);
                if (r.isCharging()) {
                    reservedResources.remove(new Point(r.getX(), r.getY()));
                }
                scheduledRobots.remove(r.getId());
                robots.remove(i);
                robotRegistry.unregister(r.getId());
                config.setFleetSize(robots.size());
                support.firePropertyChange("modelUpdate", null, tickCount);
                return true;
            }
        }
        return false;
    }

    public synchronized boolean editTileLive(int x, int y, TileType newType) {
        if (!grid.isValid(x, y)) return false;
        Point pt = new Point(x, y);
        if (isTileOccupied(pt) || reservedResources.contains(pt)) return false;
        TileType oldType = grid.getTile(x, y);
        if (oldType == newType) return false;
        if (oldType == TileType.SHELF && shelfInventory.containsKey(pt)) return false;

        grid.setTile(x, y, newType);
        rebuildFacilityListsAfterEdit();
        highwayManager.analyzeMap(grid);
        support.firePropertyChange("modelUpdate", null, tickCount);
        return true;
    }

    private void rebuildFacilityListsAfterEdit() {
        indexFacilitiesFromGrid(Collections.emptyList(), false);
    }

    // --- Encapsulated Domain State Mutations (Information Hiding) ---
    public synchronized void registerFacility(Point p, TileType type) {
        if (p == null) return;
        Position pos = Position.from(p);
        int cap = config.getDockCapacity();
        switch (type) {
            case INBOUND_DOCK -> {
                if (!inboundDocks.contains(p)) inboundDocks.add(new Point(p));
                DockStation dock = new DockStation("IN-" + pos, pos, DockStation.Direction.INBOUND, cap);
                stations.put(pos, dock);
                dockDispatcher.registerStation(dock);
            }
            case OUTBOUND_DOCK -> {
                if (!outboundDocks.contains(p)) outboundDocks.add(new Point(p));
                DockStation dock = new DockStation("OUT-" + pos, pos, DockStation.Direction.OUTBOUND, cap);
                stations.put(pos, dock);
                dockDispatcher.registerStation(dock);
            }
            case SHELF -> {
                if (!allShelfLocations.contains(p)) allShelfLocations.add(new Point(p));
                stations.put(pos, new ShelfStation("SHF-" + pos, pos));
            }
            case CHARGING_STATION -> {
                if (!chargers.contains(p)) chargers.add(new Point(p));
                stations.put(pos, new ChargingStation("CHG-" + pos, pos));
            }
            default -> {}
        }
    }

    public synchronized void clearOrderQueues() {
        inboundQueue.clear();
        outboundQueue.clear();
    }

    public synchronized Order peekInboundOrder() { return inboundQueue.peek(); }
    public synchronized Order peekOutboundOrder() { return outboundQueue.peek(); }
    public synchronized Order pollInboundOrder() { return inboundQueue.poll(); }
    public synchronized Order pollOutboundOrder() { return outboundQueue.poll(); }

    public synchronized void requeueOrder(Order order) {
        if (order == null) return;
        if (order.getType() == Order.Type.INBOUND) inboundQueue.add(order);
        else outboundQueue.add(order);
    }

    public synchronized boolean reserveResource(Point p) { return p != null && reservedResources.add(new Point(p)); }
    public synchronized boolean releaseResource(Point p) { return p != null && reservedResources.remove(p); }
    public synchronized boolean isResourceReserved(Point p) { return p != null && reservedResources.contains(p); }

    public synchronized void assignOrderToRobot(String robotId, Order order) {
        if (robotId != null && order != null) robotAssignments.put(robotId, order);
    }

    public synchronized Order clearRobotAssignment(String robotId) {
        return robotId != null ? robotAssignments.remove(robotId) : null;
    }

    public synchronized boolean hasActiveAssignment(String robotId) {
        return robotId != null && robotAssignments.containsKey(robotId);
    }

    public synchronized void storeItemOnShelf(Point shelf, String itemDesc, Package pkg) {
        if (shelf == null || pkg == null) return;
        shelfInventory.put(new Point(shelf), pkg);
        if (itemDesc != null) itemLocations.put(itemDesc, new Point(shelf));
        Station st = stations.get(Position.from(shelf));
        if (st != null) {
            st.acceptStow(itemDesc, pkg);
        }
    }

    public synchronized Package pickItemFromShelf(Point shelf, String itemDesc) {
        if (shelf == null) return null;
        Package pkg = shelfInventory.remove(shelf);
        if (itemDesc != null) itemLocations.remove(itemDesc);
        Station st = stations.get(Position.from(shelf));
        if (st != null) {
            Package stationPkg = st.dispensePick();
            if (pkg == null) pkg = stationPkg;
        }
        return pkg;
    }

    public synchronized Point locateItem(String itemDesc) {
        Point p = itemDesc != null ? itemLocations.get(itemDesc) : null;
        return p != null ? new Point(p) : null;
    }

    public synchronized void markRobotWarned(String robotId) {
        if (robotId != null) warnedRobots.add(robotId);
    }

    public void recordCollisionBoundaryHandled() {
        collisionBoundariesHandled++;
    }

    public long getCollisionBoundariesHandled() {
        return collisionBoundariesHandled;
    }

    public void recordInboundDockAllocation(String robotId, Point dock) {
        if (robotId != null && dock != null) activeInboundDockAllocations.put(robotId, dock);
    }

    public void releaseInboundDockAllocation(String robotId) {
        Point dock = activeInboundDockAllocations.remove(robotId);
        if (dock != null) dockDispatcher.completeDockUsage(dock, simulationEngine);
    }

    // --- Fulfillment Logic Chain ---
    public synchronized void receiveOrder(Order order) {
        if (order == null) return;
        order.setArrivalSimTime(simulationEngine.getCurrentTime());
        metricsCollector.log(tickCount, MetricsCollector.EventType.ORDER_QUEUED, order, order.getLocation(), "SYSTEM");
        if (order.getType() == Order.Type.INBOUND) {
            inboundQueue.add(order);
        } else {
            outboundQueue.add(order);
        }
        simulationEngine.schedule(new OrderArrivalEvent(
                simulationEngine.getCurrentTime(), 1, simulationEngine.nextSequenceId(), order, ord -> {}
        ));
    }

    public void scheduleDesTaskCompletion(Robot robot, Order order, Runnable completionEffect) {
        simulationEngine.schedule(new TaskCompleteEvent(
                simulationEngine.getCurrentTime(), 1, simulationEngine.nextSequenceId(),
                robot, order,
                (r, o) -> {
                    if (completionEffect != null) completionEffect.run();
                    double latency = Math.max(1.0, simulationEngine.getCurrentTime() - o.getArrivalSimTime());
                    totalCompletionLatencyTicks += latency;
                }
        ));
    }

    public void stowPackage(Robot robot, Order order, Point shelf) {
        robot.startStowing(shelf);
        assignOrderToRobot(robot.getId(), order);
        order.setLocation(shelf);
        reserveResource(shelf);
    }

    public void pickPackage(Robot robot, Order order, Point shelf) {
        robot.startPicking(shelf);
        assignOrderToRobot(robot.getId(), order);
        order.setLocation(shelf);
        reserveResource(shelf);
    }

    public void shipPackage(Robot robot, Order order, Point dock) {
        robot.startShipping(dock);
        order.setFinalDestination(dock);
        reserveResource(dock);
    }

    public void releaseNonOrderTarget(Robot r) {
        if (r.getTarget() != null && !robotAssignments.containsKey(r.getId())) {
            reservedResources.remove(r.getTarget());
            r.setTarget(null);
        }
    }

    public boolean isHeadingToCharger(Robot r) {
        Point t = r.getTarget();
        return t != null && grid.isValid(t.x, t.y) && grid.getTile(t.x, t.y) == TileType.CHARGING_STATION;
    }

    public void sendRobotToCharge(Robot robot) {
        if (chargers.isEmpty()) return;
        releaseNonOrderTarget(robot);

        Point here = new Point(robot.getX(), robot.getY());
        if (grid.getTile(here.x, here.y) == TileType.CHARGING_STATION && !reservedResources.contains(here)) {
            reservedResources.add(here);
            robot.setTarget(here);
            robot.startCharging();
            return;
        }

        chargers.stream()
                .filter(c -> !reservedResources.contains(c) && !isTileOccupied(c))
                .min(Comparator.comparingDouble(c -> c.distance(robot.getX(), robot.getY())))
                .ifPresent(charger -> {
                    List<Point> path = computePath(new Point(robot.getX(), robot.getY()), charger, Collections.emptySet());
                    if (!path.isEmpty()) {
                        robot.setPath(path);
                        robot.setTarget(charger);
                        reservedResources.add(charger);
                        reservePath(path, tickCount, robot.getId());
                        ensureRobotScheduled(robot);
                    }
                });
    }

    public boolean isTileOccupied(Point p) {
        for (Robot r : robots) {
            if (r.getX() == p.x && r.getY() == p.y) return true;
        }
        return false;
    }

    public void spawnSmartFleet(int count) {
        robots.clear();
        robotRegistry.clear();
        scheduledRobots.clear();
        Random rand = new Random(42);
        int fastCount = (count * config.getFastRobotPercent()) / 100;
        int heavyCount = (count * config.getHeavyRobotPercent()) / 100;

        List<Point> spawnCandidates = new ArrayList<>(parkingSpots);
        Collections.shuffle(spawnCandidates, rand);

        int spawned = 0;
        for (Point p : spawnCandidates) {
            if (spawned >= count) break;
            if (grid.getTile(p.x, p.y) == TileType.EMPTY && !isTileOccupied(p)) {
                Robot spawnedRobot = createConfiguredFleetRobot(spawned, fastCount, heavyCount, p.x, p.y);
                robots.add(spawnedRobot);
                robotRegistry.register(spawnedRobot);
                spawned++;
            }
        }

        int attempts = 0;
        while (spawned < count && attempts++ < 8000) {
            int x = rand.nextInt(grid.getWidth());
            int y = rand.nextInt(grid.getHeight());
            Point p = new Point(x, y);
            if (grid.getTile(x, y) == TileType.EMPTY && !isTileOccupied(p)) {
                Robot spawnedRobot = createConfiguredFleetRobot(spawned, fastCount, heavyCount, x, y);
                robots.add(spawnedRobot);
                robotRegistry.register(spawnedRobot);
                spawned++;
            }
        }
        nextRobotSeq = spawned + 1;
    }

    private Robot createConfiguredFleetRobot(int index, int fastCount, int heavyCount, int x, int y) {
        String type;
        if (index < fastCount) type = "FAST";
        else if (index < fastCount + heavyCount) type = "HEAVY";
        else type = "STANDARD";
        Robot r = AgentFactory.createRobot(type, "R" + (index + 1), x, y);
        r.setDrainMultiplier(config.getBatteryDrainMultiplier());
        if (config.isStaggerInitialBattery()) {
            double staggered = 52.0 + ((index * 17) % 49);
            r.setBatteryLevel(Math.min(100.0, staggered));
        }
        return r;
    }

    public void setOrderProfile(String profile, int count) {
        config.setOrderProfile(profile);
        config.setInitialOrderCount(count);

        Comparator<Order> cmp = config.buildOrderComparator();
        inboundQueue = new PriorityQueue<>(Math.max(11, count), cmp);
        outboundQueue = new PriorityQueue<>(Math.max(11, count), cmp);
        shelfInventory.clear();
        itemLocations.clear();

        if (count <= 0) return;

        int maxOut = allShelfLocations.isEmpty() ? 0 : Math.min(count / 2, Math.max(1, allShelfLocations.size() / 2));
        int preStockCount = Math.min(count / 2, maxOut);

        Random rand = new Random(123);
        List<Point> shuffledShelves = new ArrayList<>(allShelfLocations);
        Collections.shuffle(shuffledShelves, rand);

        int extraStockTarget = Math.min(shuffledShelves.size(), Math.max(preStockCount, (shuffledShelves.size() * 45) / 100));
        for (int i = 0; i < extraStockTarget; i++) {
            Point shelf = shuffledShelves.get(i);
            Package pkg = buildPackageForProfile(profile, i);
            String itemDesc = "STOCK-" + (i + 1);
            storeItemOnShelf(shelf, itemDesc, pkg);

            if (i < preStockCount) {
                Order outOrder = new Order("OUT-" + (i + 1), "Customer", "Outbound", itemDesc, pkg, Order.Type.OUTBOUND);
                outOrder.setLocation(shelf);
                outOrder.setArrivalSimTime(0.0);
                outboundQueue.add(outOrder);
            }
        }

        int inboundCount = count - preStockCount;
        for (int i = 0; i < inboundCount; i++) {
            Package pkg = buildPackageForProfile(profile, i);
            Point inDock = inboundDocks.isEmpty()
                    ? new Point(0, Math.min(5, grid.getHeight() - 1))
                    : inboundDocks.get(i % inboundDocks.size());
            Order inOrder = new Order("IN-" + (i + 1), "Supplier", inDock.x + "," + inDock.y,
                    "ITEM-IN-" + (i + 1), pkg, Order.Type.INBOUND);
            inOrder.setArrivalSimTime(0.0);
            inboundQueue.add(inOrder);
        }
    }

    private void loadOrders() {
        if (inboundQueue.isEmpty() && outboundQueue.isEmpty()) {
            setOrderProfile(config.getOrderProfile(), config.getInitialOrderCount());
        }
    }

    public Robot getRobotAt(int x, int y) {
        for (Robot r : robots) {
            if (r.getX() == x && r.getY() == y) return r;
        }
        return null;
    }

    public synchronized Order getOrderForRobot(String robotId) { return robotAssignments.get(robotId); }
    public synchronized boolean isShelfOccupied(int x, int y) {
        Station st = stations.get(new Position(x, y));
        return (st != null && st.hasStoredItem()) || shelfInventory.containsKey(new Point(x, y));
    }
    public synchronized Station getStationAt(Position pos) { return stations.get(pos); }
    public synchronized Map<Position, Station> getStations() { return Collections.unmodifiableMap(new HashMap<>(stations)); }

    public void addObserver(PropertyChangeListener l) {
        support.removePropertyChangeListener(l);
        support.addPropertyChangeListener(l);
    }
    public void removeObserver(PropertyChangeListener l) { support.removePropertyChangeListener(l); }

    // --- Strictly Unmodifiable Thread-Safe Snapshot Read Views (Information Hiding Enforced) ---
    public synchronized List<Point> getInboundDocks() { return Collections.unmodifiableList(copyPoints(inboundDocks)); }
    public synchronized List<Point> getOutboundDocks() { return Collections.unmodifiableList(copyPoints(outboundDocks)); }
    public synchronized List<Point> getChargers() { return Collections.unmodifiableList(copyPoints(chargers)); }
    public synchronized List<Point> getParkingSpots() { return Collections.unmodifiableList(copyPoints(parkingSpots)); }
    public synchronized List<Point> getAllShelfLocations() { return Collections.unmodifiableList(copyPoints(allShelfLocations)); }
    public synchronized Map<Point, Package> getShelfInventory() { return Collections.unmodifiableMap(new HashMap<>(shelfInventory)); }
    public synchronized Map<String, Point> getItemLocations() { return Collections.unmodifiableMap(new HashMap<>(itemLocations)); }
    public synchronized Set<Point> getReservedResources() { return Collections.unmodifiableSet(new HashSet<>(copyPoints(reservedResources))); }
    public synchronized Collection<Order> getInboundQueue() { return Collections.unmodifiableList(new ArrayList<>(inboundQueue)); }
    public synchronized Collection<Order> getOutboundQueue() { return Collections.unmodifiableList(new ArrayList<>(outboundQueue)); }
    public synchronized Map<String, Order> getRobotAssignments() { return Collections.unmodifiableMap(new HashMap<>(robotAssignments)); }
    public synchronized Set<String> getWarnedRobots() { return Collections.unmodifiableSet(new HashSet<>(warnedRobots)); }

    private static List<Point> copyPoints(Collection<Point> src) {
        List<Point> copy = new ArrayList<>(src.size());
        for (Point p : src) {
            copy.add(new Point(p));
        }
        return copy;
    }

    public synchronized void incrementOrdersCompleted() { ordersCompleted++; }
    public synchronized int getOrdersCompleted() { return ordersCompleted; }
    public synchronized double getAverageTaskCompletionTicks() {
        return ordersCompleted > 0 ? (totalCompletionLatencyTicks / ordersCompleted) : 0.0;
    }
    public synchronized double getShelfOccupancyPercent() {
        return allShelfLocations.isEmpty() ? 0.0 : (100.0 * shelfInventory.size() / allShelfLocations.size());
    }
    public long getDesEventsProcessed() { return simulationEngine.getProcessedEventCount(); }
    public TrafficManager getTrafficManager() { return trafficManager; }
    public Dispatcher getDispatcher() { return dispatcher; }

    public HighwayStrategy getHighwayManager() { return highwayManager; }
    public MetricsCollector getMetricsCollector() { return metricsCollector; }
    public StuckMonitor getStuckMonitor() { return stuckMonitor; }
    public SimulationEngine getSimulationEngine() { return simulationEngine; }
    public DockDispatcher getDockDispatcher() { return dockDispatcher; }
    public synchronized long getTickCount() { return tickCount; }

    public synchronized List<Robot> getRobots() { return new ArrayList<>(robots); }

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

    public void reservePath(List<Point> path, long startTime) { reservePath(path, startTime, "SYSTEM"); }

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
            if (map != null && map.containsKey(p)) penalty += 20;
        }
        return penalty;
    }

    public Grid getGrid() { return grid; }

    public double getTotalEnergyConsumed() {
        double currentDeficit = robots.stream().mapToDouble(r -> 100.0 - r.getBatteryLevel()).sum();
        return Math.max(cumulativeEnergyConsumed, currentDeficit);
    }
}
