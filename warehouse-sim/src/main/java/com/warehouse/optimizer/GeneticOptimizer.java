package com.warehouse.optimizer;

import com.warehouse.model.Robot;
import com.warehouse.simulation.MetricsCollector;
import com.warehouse.simulation.WarehouseController;

import java.io.OutputStream;
import java.io.PrintStream;
import java.util.*;
import java.util.concurrent.*;

public class GeneticOptimizer {
    public static final int POPULATION_SIZE = 20;
    public static final int DEFAULT_GENERATIONS = 10;
    public static final int SIM_TICKS = 150;
    public static final int TOP_SELECTION = 5;

    // Fitness weights
    public static final double W1_DELIVERY = 100.0;
    public static final double W2_STORAGE = 10.0;
    public static final double W3_LATENCY = 1.0;
    public static final double W4_TRAFFIC_WAIT = 5.0;
    public static final double W5_ENERGY = 50.0; // Dead battery penalty

    private final ExecutorService pool;
    private double bestFitness = Double.NEGATIVE_INFINITY;
    private LayoutChromosome bestChromosome = null;

    public GeneticOptimizer() {
        this.pool = Executors.newFixedThreadPool(8);
    }

    public WarehouseController findBestConfiguration(int width, int height, int robotCount) {
        return findBestConfiguration(width, height, robotCount, DEFAULT_GENERATIONS);
    }

    public WarehouseController findBestConfiguration(int width, int height, int robotCount, int generations) {
        int numShelves = Math.max(20, Math.min(80, (width * height) / 50));
        int numChargers = Math.max(4, Math.min(20, (width * height) / 250));

        List<LayoutChromosome> population = initializePopulation(width, height, numShelves, numChargers);
        Random rand = new Random();

        for (int gen = 0; gen < generations; gen++) {
            System.out.println("Generation " + (gen + 1) + "/" + generations + " evaluating layouts...");

            evaluatePopulation(population, robotCount);
            Collections.sort(population);

            LayoutChromosome genBest = population.get(0);
            if (genBest.getFitness() > bestFitness) {
                bestFitness = genBest.getFitness();
                bestChromosome = genBest.copy();
            }

            System.out.printf("  > Best Score: %.2f [Deliveries: %d, Storage: %d, Wait: %d, Dead: %d]%n",
                    genBest.getFitness(), genBest.getDeliveries(), genBest.getStorage(),
                    genBest.getWaitTicks(), genBest.getDeadBatteries());

            if (gen < generations - 1) {
                population = breedNextGeneration(population, width, height, rand);
            }
        }

        if (bestChromosome == null && !population.isEmpty()) {
            bestChromosome = population.get(0);
            bestFitness = bestChromosome.getFitness();
        }

        return bestChromosome != null ? bestChromosome.buildController(robotCount) : null;
    }

    private List<LayoutChromosome> initializePopulation(int w, int h, int numShelves, int numChargers) {
        List<LayoutChromosome> pop = new ArrayList<>(POPULATION_SIZE);
        Random rand = new Random();
        for (int i = 0; i < POPULATION_SIZE; i++) {
            pop.add(LayoutChromosome.createRandom(w, h, numShelves, numChargers, rand));
        }
        return pop;
    }

    private void evaluatePopulation(List<LayoutChromosome> pop, int robotCount) {
        List<Callable<Void>> tasks = new ArrayList<>();
        PrintStream originalOut = System.out;
        PrintStream originalErr = System.err;
        PrintStream nullOut = new PrintStream(OutputStream.nullOutputStream());

        for (LayoutChromosome chromosome : pop) {
            tasks.add(() -> {
                evaluateChromosome(chromosome, robotCount);
                return null;
            });
        }

        try {
            System.setOut(nullOut);
            System.setErr(nullOut);
            pool.invokeAll(tasks);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            System.setOut(originalOut);
            System.setErr(originalErr);
        }
    }

    private void evaluateChromosome(LayoutChromosome chrom, int robotCount) {
        try {
            WarehouseController wc = chrom.buildController(robotCount);
            long totalWait = 0;

            for (int tick = 0; tick < SIM_TICKS; tick++) {
                wc.tick();
                for (Robot r : wc.getRobots()) {
                    if (r.getWaitTime() > 0) {
                        totalWait++;
                    }
                }
            }

            long deliveries = wc.getMetricsCollector().getHistory().stream()
                    .filter(e -> e.type() == MetricsCollector.EventType.OUTBOUND_DELIVERED)
                    .count();

            long storage = wc.getMetricsCollector().getHistory().stream()
                    .filter(e -> e.type() == MetricsCollector.EventType.INBOUND_STORED)
                    .count();

            long latency = wc.getTickCount();

            long deadBatteries = wc.getRobots().stream()
                    .filter(r -> r.getBatteryLevel() <= 0.001)
                    .count();

            double reward = (W1_DELIVERY * deliveries)
                    + (W2_STORAGE * storage)
                    - (W3_LATENCY * latency)
                    - (W4_TRAFFIC_WAIT * totalWait)
                    - (W5_ENERGY * deadBatteries);

            chrom.setFitness(reward);
            chrom.setDeliveries(deliveries);
            chrom.setStorage(storage);
            chrom.setLatency(latency);
            chrom.setWaitTicks(totalWait);
            chrom.setDeadBatteries(deadBatteries);
        } catch (Exception e) {
            chrom.setFitness(-999999.0);
        }
    }

    private List<LayoutChromosome> breedNextGeneration(List<LayoutChromosome> sortedPop, int w, int h, Random rand) {
        List<LayoutChromosome> survivors = sortedPop.subList(0, Math.min(TOP_SELECTION, sortedPop.size()));
        List<LayoutChromosome> nextGen = new ArrayList<>(POPULATION_SIZE);

        for (LayoutChromosome elite : survivors) {
            nextGen.add(elite.copy());
        }

        while (nextGen.size() < POPULATION_SIZE) {
            LayoutChromosome parent1 = survivors.get(rand.nextInt(survivors.size()));
            LayoutChromosome parent2 = survivors.get(rand.nextInt(survivors.size()));

            LayoutChromosome child = LayoutChromosome.crossover(parent1, parent2, rand);
            child.mutate(rand, 0.15);
            nextGen.add(child);
        }

        return nextGen;
    }

    public double getBestFitness() {
        return bestFitness;
    }

    public LayoutChromosome getBestChromosome() {
        return bestChromosome;
    }

    public void shutdown() {
        pool.shutdown();
        try {
            if (!pool.awaitTermination(3, TimeUnit.SECONDS)) {
                pool.shutdownNow();
            }
        } catch (InterruptedException e) {
            pool.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}