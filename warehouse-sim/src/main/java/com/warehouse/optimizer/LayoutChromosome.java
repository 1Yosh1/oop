package com.warehouse.optimizer;

import com.warehouse.model.Grid;
import com.warehouse.model.TileType;
import com.warehouse.simulation.WarehouseController;

import java.awt.Point;
import java.lang.reflect.Method;
import java.util.*;

public class LayoutChromosome implements Comparable<LayoutChromosome> {
    private final int width;
    private final int height;
    private final Set<Point> shelves;
    private final Set<Point> chargers;
    private double fitness = Double.NEGATIVE_INFINITY;

    private long deliveries = 0;
    private long storage = 0;
    private long latency = 0;
    private long waitTicks = 0;
    private long deadBatteries = 0;

    private static Method scanMethod;
    private static Method spawnFleetMethod;
    private static Method loadOrdersMethod;

    static {
        try {
            scanMethod = WarehouseController.class.getDeclaredMethod("scanForLocations");
            scanMethod.setAccessible(true);
            spawnFleetMethod = WarehouseController.class.getDeclaredMethod("spawnSmartFleet", int.class);
            spawnFleetMethod.setAccessible(true);
            loadOrdersMethod = WarehouseController.class.getDeclaredMethod("loadOrders");
            loadOrdersMethod.setAccessible(true);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public LayoutChromosome(int width, int height, Set<Point> shelves, Set<Point> chargers) {
        this.width = width;
        this.height = height;
        this.shelves = new HashSet<>(shelves);
        this.chargers = new HashSet<>(chargers);
    }

    public static LayoutChromosome createRandom(int width, int height, int numShelves, int numChargers, Random rand) {
        Set<Point> shelves = new HashSet<>();
        Set<Point> chargers = new HashSet<>();

        int minX = Math.min(5, Math.max(1, width / 10));
        int maxX = Math.max(minX + 1, width - 2);
        int minY = 1;
        int maxY = Math.max(2, height - 2);

        while (shelves.size() < numShelves) {
            int x = minX + rand.nextInt(maxX - minX + 1);
            int y = minY + rand.nextInt(maxY - minY + 1);
            shelves.add(new Point(x, y));
        }

        while (chargers.size() < numChargers) {
            int x = minX + rand.nextInt(maxX - minX + 1);
            int y = minY + rand.nextInt(maxY - minY + 1);
            Point p = new Point(x, y);
            if (!shelves.contains(p)) {
                chargers.add(p);
            }
        }

        return new LayoutChromosome(width, height, shelves, chargers);
    }

    public WarehouseController buildController(int robotCount) {
        WarehouseController wc = new WarehouseController(width, height);
        Grid grid = wc.getGrid();

        int numDocks = Math.max(2, height / 10);
        int dockSpacing = height / (numDocks + 1);
        for (int i = 0; i < numDocks; i++) {
            int y = dockSpacing * (i + 1);
            if (y >= 0 && y < height) {
                grid.setTile(0, y, TileType.INBOUND_DOCK);
                grid.setTile(width - 1, y, TileType.OUTBOUND_DOCK);
            }
        }

        for (Point p : shelves) {
            if (p.x >= 0 && p.x < width && p.y >= 0 && p.y < height) {
                if (grid.getTile(p.x, p.y) == TileType.EMPTY) {
                    grid.setTile(p.x, p.y, TileType.SHELF);
                }
            }
        }

        for (Point p : chargers) {
            if (p.x >= 0 && p.x < width && p.y >= 0 && p.y < height) {
                if (grid.getTile(p.x, p.y) == TileType.EMPTY) {
                    grid.setTile(p.x, p.y, TileType.CHARGING_STATION);
                }
            }
        }

        try {
            if (scanMethod != null) scanMethod.invoke(wc);
            wc.getHighwayManager().analyzeMap(grid);
            if (spawnFleetMethod != null) spawnFleetMethod.invoke(wc, robotCount);
            if (loadOrdersMethod != null) loadOrdersMethod.invoke(wc);
        } catch (Exception e) {
            e.printStackTrace();
        }

        return wc;
    }

    public static LayoutChromosome crossover(LayoutChromosome parent1, LayoutChromosome parent2, Random rand) {
        int width = parent1.width;
        int height = parent1.height;
        int targetShelves = parent1.shelves.size();
        int targetChargers = parent1.chargers.size();

        List<Point> allShelves = new ArrayList<>(parent1.shelves);
        for (Point p : parent2.shelves) {
            if (!allShelves.contains(p)) allShelves.add(p);
        }
        Collections.shuffle(allShelves, rand);
        Set<Point> childShelves = new HashSet<>();
        for (int i = 0; i < Math.min(targetShelves, allShelves.size()); i++) {
            childShelves.add(allShelves.get(i));
        }

        List<Point> allChargers = new ArrayList<>(parent1.chargers);
        for (Point p : parent2.chargers) {
            if (!allChargers.contains(p)) allChargers.add(p);
        }
        Collections.shuffle(allChargers, rand);
        Set<Point> childChargers = new HashSet<>();
        for (Point p : allChargers) {
            if (childChargers.size() >= targetChargers) break;
            if (!childShelves.contains(p)) {
                childChargers.add(p);
            }
        }

        return new LayoutChromosome(width, height, childShelves, childChargers);
    }

    public void mutate(Random rand, double mutationRate) {
        int minX = Math.min(5, Math.max(1, width / 10));
        int maxX = Math.max(minX + 1, width - 2);
        int minY = 1;
        int maxY = Math.max(2, height - 2);

        List<Point> currentShelves = new ArrayList<>(shelves);
        for (Point p : currentShelves) {
            if (rand.nextDouble() < mutationRate) {
                shelves.remove(p);
                for (int attempts = 0; attempts < 10; attempts++) {
                    int nx = minX + rand.nextInt(maxX - minX + 1);
                    int ny = minY + rand.nextInt(maxY - minY + 1);
                    Point np = new Point(nx, ny);
                    if (!shelves.contains(np) && !chargers.contains(np)) {
                        shelves.add(np);
                        break;
                    }
                }
            }
        }

        List<Point> currentChargers = new ArrayList<>(chargers);
        for (Point p : currentChargers) {
            if (rand.nextDouble() < mutationRate) {
                chargers.remove(p);
                for (int attempts = 0; attempts < 10; attempts++) {
                    int nx = minX + rand.nextInt(maxX - minX + 1);
                    int ny = minY + rand.nextInt(maxY - minY + 1);
                    Point np = new Point(nx, ny);
                    if (!shelves.contains(np) && !chargers.contains(np)) {
                        chargers.add(np);
                        break;
                    }
                }
            }
        }
    }

    public LayoutChromosome copy() {
        LayoutChromosome c = new LayoutChromosome(width, height, shelves, chargers);
        c.fitness = this.fitness;
        c.deliveries = this.deliveries;
        c.storage = this.storage;
        c.latency = this.latency;
        c.waitTicks = this.waitTicks;
        c.deadBatteries = this.deadBatteries;
        return c;
    }

    @Override
    public int compareTo(LayoutChromosome other) {
        return Double.compare(other.fitness, this.fitness);
    }

    public double getFitness() { return fitness; }
    public void setFitness(double fitness) { this.fitness = fitness; }
    public Set<Point> getShelves() { return Collections.unmodifiableSet(shelves); }
    public Set<Point> getChargers() { return Collections.unmodifiableSet(chargers); }
    public int getWidth() { return width; }
    public int getHeight() { return height; }
    public long getDeliveries() { return deliveries; }
    public void setDeliveries(long deliveries) { this.deliveries = deliveries; }
    public long getStorage() { return storage; }
    public void setStorage(long storage) { this.storage = storage; }
    public long getLatency() { return latency; }
    public void setLatency(long latency) { this.latency = latency; }
    public long getWaitTicks() { return waitTicks; }
    public void setWaitTicks(long waitTicks) { this.waitTicks = waitTicks; }
    public long getDeadBatteries() { return deadBatteries; }
    public void setDeadBatteries(long deadBatteries) { this.deadBatteries = deadBatteries; }
}
