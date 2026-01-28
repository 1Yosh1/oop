package com.amazonia.optimizer;

import com.amazonia.model.*;
import com.amazonia.simulation.*;
import java.util.*;
import java.util.concurrent.*;
import java.awt.Point;

public class GeneticOptimizer {
    private static final int POPULATION_SIZE = 20;
    private static final int GENERATIONS = 10;
    private static final int SIM_TICKS = 1000; // 1000 ticks per test

    private final ExecutorService pool;

    public GeneticOptimizer() {
        // Use 8 threads (or available cores) for parallel simulation [cite: 192]
        this.pool = Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors());
    }

    public WarehouseController findBestConfiguration(int width, int height, int robotCount) {
        List<WarehouseController> population = initializePopulation(width, height, robotCount);

        for (int gen = 0; gen < GENERATIONS; gen++) {
            System.out.println("Generation " + (gen + 1) + " Evolving...");
            
            // 1. Evaluate all layouts in parallel
            Map<WarehouseController, Double> scores = evaluatePopulation(population);
            
            // 2. Sort by Score (High to Low)
            List<WarehouseController> ranked = new ArrayList<>(scores.keySet());
            ranked.sort((a, b) -> Double.compare(scores.get(b), scores.get(a)));

            // Print best of generation
            System.out.println("  > Best Score: " + scores.get(ranked.get(0)));

            // 3. Selection: Keep top 5 (Elitism) [cite: 181]
            List<WarehouseController> survivors = ranked.subList(0, Math.min(5, ranked.size()));

            // 4. Crossover & Mutation (Refill population)
            if (gen < GENERATIONS - 1) {
                population = breedNextGeneration(survivors, width, height, robotCount);
            } else {
                return ranked.get(0); // Return the winner
            }
        }
        return population.get(0);
    }

    private List<WarehouseController> initializePopulation(int w, int h, int r) {
        List<WarehouseController> pop = new ArrayList<>();
        for (int i = 0; i < POPULATION_SIZE; i++) {
            pop.add(createRandomLayout(w, h, r));
        }
        return pop;
    }

    private WarehouseController createRandomLayout(int w, int h, int r) {
        WarehouseController wc = new WarehouseController(w, h, r);
        Grid g = wc.getGrid();
        Random rand = new Random();

        // Randomly place 20 shelves
        for (int i = 0; i < 20; i++) {
            g.setTile(rand.nextInt(w), rand.nextInt(h), TileType.SHELF);
        }
        return wc;
    }

    private Map<WarehouseController, Double> evaluatePopulation(List<WarehouseController> pop) {
        Map<WarehouseController, Double> results = new ConcurrentHashMap<>();
        List<Callable<Void>> tasks = new ArrayList<>();

        for (WarehouseController wc : pop) {
            tasks.add(() -> {
                // Headless Simulation Loop
                for (int i = 0; i < SIM_TICKS; i++) {
                    wc.tick();
                }
                // Calculate Score: Energy Efficiency (Minimize Energy)
                // In a real app, we'd use (PackagesDelivered / Energy)
                // For now, let's just minimize Energy usage as a proxy
                double energy = wc.getTotalEnergyConsumed();
                double score = 1000.0 / (energy + 1.0); // Higher is better
                results.put(wc, score);
                return null;
            });
        }

        try {
            pool.invokeAll(tasks);
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
        return results;
    }

    private List<WarehouseController> breedNextGeneration(List<WarehouseController> parents, int w, int h, int r) {
        List<WarehouseController> nextGen = new ArrayList<>(parents);
        Random rand = new Random();

        // Fill remaining slots with mutated children
        while (nextGen.size() < POPULATION_SIZE) {
            WarehouseController parent = parents.get(rand.nextInt(parents.size()));
            WarehouseController child = createRandomLayout(w, h, r); 
            // Real GA would mix coordinates here. 
            // For simplicity, we add a new random variant.
            nextGen.add(child);
        }
        return nextGen;
    }
    
    public void shutdown() {
        pool.shutdown();
    }
}