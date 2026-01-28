package com.amazonia.simulation;

import com.amazonia.model.*;
import com.amazonia.model.Package; 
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
    
    private final List<Point> inboundDocks = new ArrayList<>();
    private final List<Point> outboundDocks = new ArrayList<>();
    private final List<Point> chargers = new ArrayList<>();
    private final List<Point> parkingSpots = new ArrayList<>();
    
    private final Map<Point, Package> shelfInventory = new HashMap<>();
    private final Set<Point> reservedResources = new HashSet<>();
    private final Queue<Order> backlog = new LinkedList<>(); 
    private final Map<String, Order> robotAssignments = new HashMap<>();
    
    private int ordersCompleted = 0;
    private long tickCount = 0;

    public WarehouseController(int width, int height) {
        this.grid = new Grid(width, height);
        this.robots = new ArrayList<>();
        this.support = new PropertyChangeSupport(this);
        this.highwayManager = new HighwayStrategy(); // LOAD THE NEW BRAIN
    }
    
    public void startSimulation(int robotCount) {
        scanForLocations();
        spawnSmartFleet(robotCount);
        loadOrders();
        System.out.println("✅ KIVA OS v2.0 ONLINE. Highway Rules Active.");
    }

    private void scanForLocations() {
        inboundDocks.clear(); chargers.clear(); parkingSpots.clear();
        for (int x = 0; x < grid.getWidth(); x++) {
            for (int y = 0; y < grid.getHeight(); y++) {
                TileType t = grid.getTile(x, y);
                Point p = new Point(x, y);
                if (t == TileType.INBOUND_DOCK) inboundDocks.add(p);
                else if (t == TileType.CHARGING_STATION) chargers.add(p);
                else if (t == TileType.EMPTY && x > 5) parkingSpots.add(p);
            }
        }
        if(inboundDocks.isEmpty()) inboundDocks.add(new Point(0,5));
    }

    public void tick() {
        tickCount++;
        if(tickCount % 50 == 0) System.out.println("--- TICK " + tickCount + " ---");

        for (Robot r : robots) r.tick(grid, robots);

        processSmartDispatcher();
        resolveTraffic();

        support.firePropertyChange("modelUpdate", ordersCompleted, backlog.size());
    }

    /**
     * THE DISPATCHER
     * Assigns tasks ONLY if a Dock is physically open and we have a path.
     */
    private void processSmartDispatcher() {
        if (backlog.isEmpty()) return;

        // 1. Find Idle Workers
        List<Robot> workers = new ArrayList<>();
        for (Robot r : robots) {
            if (r.isIdle() && !r.hasLoad() && r.getBatteryLevel() > 30) workers.add(r);
        }

        if (workers.isEmpty()) return;

        // 2. Iterate Docks (Resource-Centric Dispatching)
        for (Point dock : inboundDocks) {
            if (backlog.isEmpty() || workers.isEmpty()) break;

            // STRICT CHECK: Is the dock Reserved OR Occupied?
            if (!reservedResources.contains(dock) && !isTileOccupied(dock)) {
                
                Order order = backlog.peek();
                Robot worker = findClosestRobot(workers, dock);
                
                if (worker != null) {
                    Point shelf = findOptimalShelf();
                    if (shelf != null) {
                        // Calculate Highway Path
                        List<Point> path = highwayManager.computeHighwayPath(
                            new Point(worker.getX(), worker.getY()), dock, grid, Collections.emptySet()
                        );
                        
                        if (!path.isEmpty()) {
                            // SUCCESS
                            backlog.poll();
                            reservedResources.add(dock); // Lock the dock
                            worker.setPath(path);
                            worker.setTarget(dock);
                            robotAssignments.put(worker.getId(), order);
                            order.setLocation(shelf);
                            
                            workers.remove(worker);
                            System.out.println("🟢 DISPATCH: " + worker.getId() + " -> Dock " + dock.y);
                        }
                    }
                }
            }
        }
    }

    /**
     * TRAFFIC COP
     * Moves robots along their pre-calculated Highway Paths.
     */
    private void resolveTraffic() {
        // Shuffle to prevent bias
        Collections.shuffle(robots);
        Set<Point> nextPos = new HashSet<>();

        for (Robot r : robots) {
            if (r.isCharging()) {
                nextPos.add(new Point(r.getX(), r.getY()));
                continue;
            }

            // Idle robots MUST park or they block the highway
            if (r.isIdle()) {
                if (r.getX() < 5) sendToParking(r);
                nextPos.add(new Point(r.getX(), r.getY()));
                continue;
            }

            Point nextStep = r.peekNextStep();
            
            // Arrival Logic
            if (nextStep == null) {
                handleArrival(r);
                nextPos.add(new Point(r.getX(), r.getY()));
                continue;
            }

            // Move Logic
            boolean occupied = isTileOccupied(nextStep);
            boolean claimed = nextPos.contains(nextStep);

            if (!claimed && !occupied) {
                r.move();
                nextPos.add(nextStep);
            } else {
                r.waitOneTick();
                nextPos.add(new Point(r.getX(), r.getY()));
                
                // If waiting too long on the highway, re-calc path (Dynamic Re-routing)
                if (r.getWaitTime() > 5) {
                    Set<Point> obs = new HashSet<>();
                    obs.add(nextStep);
                    List<Point> newPath = highwayManager.computeHighwayPath(
                        new Point(r.getX(), r.getY()), r.getTarget(), grid, obs
                    );
                    if (!newPath.isEmpty()) r.setPath(newPath);
                }
            }
        }
    }

    private void handleArrival(Robot r) {
        Point loc = r.getTarget();
        if (loc != null) reservedResources.remove(loc); // Free the resource!
        
        Order o = robotAssignments.get(r.getId());

        if (o != null && !r.hasLoad()) {
            // PICKUP
            r.pickup(o.getPackage());
            
            // Path to Shelf using Highways
            Point shelfInteract = findInteractionPoint(o.getLocation());
            List<Point> path = highwayManager.computeHighwayPath(
                new Point(r.getX(), r.getY()), shelfInteract, grid, Collections.emptySet()
            );
            
            if (!path.isEmpty()) {
                r.setPath(path); r.setTarget(o.getLocation());
                System.out.println("📦 LOADED: " + r.getId() + " -> Shelf");
            } else {
                // Emergency Drop
                r.drop(); robotAssignments.remove(r.getId()); sendToParking(r);
            }
        } 
        else if (r.hasLoad()) {
            // DROP
            r.drop(); robotAssignments.remove(r.getId()); r.setTarget(null);
            shelfInventory.put(o.getLocation(), o.getPackage());
            ordersCompleted++;
            System.out.println("✅ COMPLETED: " + r.getId());
            sendToParking(r);
        }
    }

    private void sendToParking(Robot r) {
        if(parkingSpots.isEmpty()) return;
        Point p = parkingSpots.get(new Random().nextInt(parkingSpots.size()));
        List<Point> path = highwayManager.computeHighwayPath(new Point(r.getX(), r.getY()), p, grid, Collections.emptySet());
        if (!path.isEmpty()) { r.setPath(path); r.setTarget(p); }
    }
    
    // Helpers...
    private Point findOptimalShelf() {
        List<Point> av = new ArrayList<>();
        for(int x=0;x<grid.getWidth();x++) for(int y=0;y<grid.getHeight();y++) {
            Point p=new Point(x,y);
            if(grid.getTile(x,y)==TileType.SHELF && !shelfInventory.containsKey(p)) av.add(p);
        }
        if(av.isEmpty()) return null;
        return av.get(new Random().nextInt(av.size()));
    }
    
    private Point findInteractionPoint(Point t) {
        int[][] dirs={{0,1},{0,-1},{1,0},{-1,0}};
        for(int[] d:dirs) { int nx=t.x+d[0], ny=t.y+d[1]; if(grid.isValid(nx,ny) && grid.getTile(nx,ny)!=TileType.SHELF) return new Point(nx,ny); }
        return t;
    }
    
    private boolean isTileOccupied(Point p) { for(Robot r:robots) if(r.getX()==p.x && r.getY()==p.y) return true; return false; }
    private Robot findClosestRobot(List<Robot> c, Point t) { Robot b=null; double m=Double.MAX_VALUE; for(Robot r:c) { double d=Math.abs(r.getX()-t.x)+Math.abs(r.getY()-t.y); if(d<m){m=d;b=r;}} return b; }
    private void spawnSmartFleet(int c) { int n=0; Random r=new Random(); while(n<c){ Point p=parkingSpots.get(r.nextInt(parkingSpots.size())); robots.add(new Robot("R"+n,p.x,p.y)); n++; }}
    private void loadOrders() { List<Order> l=OrderLoader.loadOrders("/orders.json"); if(l!=null) backlog.addAll(l); else for(int i=0;i<100;i++) backlog.add(new Order("A"+i,"Sim","N/A","I",new Package(5.0, Package.Priority.NORMAL),Order.Type.INBOUND)); }
    public boolean isShelfOccupied(int x, int y) { return shelfInventory.containsKey(new Point(x, y)); }
    public void addObserver(PropertyChangeListener l) { support.addPropertyChangeListener(l); }
    public List<Robot> getRobots() { return robots; }
    public Grid getGrid() { return grid; }
}