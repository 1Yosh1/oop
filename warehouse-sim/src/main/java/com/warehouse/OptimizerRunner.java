package com.warehouse;

import com.warehouse.io.ScenarioWriter;
import com.warehouse.optimizer.GeneticOptimizer;
import com.warehouse.optimizer.LayoutChromosome;
import com.warehouse.simulation.WarehouseController;

public class OptimizerRunner {
    public static void main(String[] args) {
        int width = 50;
        int height = 50;
        int robotCount = 20;
        int generations = 10;
        String outputFile = "optimized_layout.json";

        // Parse arguments (flags or positional)
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--width":
                case "-w":
                    if (i + 1 < args.length) width = Integer.parseInt(args[++i]);
                    break;
                case "--height":
                case "-h":
                    if (i + 1 < args.length) height = Integer.parseInt(args[++i]);
                    break;
                case "--robots":
                case "-r":
                    if (i + 1 < args.length) robotCount = Integer.parseInt(args[++i]);
                    break;
                case "--generations":
                case "-g":
                    if (i + 1 < args.length) generations = Integer.parseInt(args[++i]);
                    break;
                case "--out":
                case "-o":
                    if (i + 1 < args.length) outputFile = args[++i];
                    break;
                default:
                    // Positional fallbacks
                    if (!args[i].startsWith("-")) {
                        try {
                            if (i == 0) width = Integer.parseInt(args[i]);
                            else if (i == 1) height = Integer.parseInt(args[i]);
                            else if (i == 2) robotCount = Integer.parseInt(args[i]);
                            else if (i == 3) generations = Integer.parseInt(args[i]);
                        } catch (NumberFormatException ignored) {
                        }
                    }
                    break;
            }
        }

        System.out.println("=== Autonomous Warehouse Genetic Layout Optimizer ===");
        System.out.printf("Configuration: Grid=%dx%d, Robots=%d, Generations=%d%n", width, height, robotCount, generations);

        GeneticOptimizer optimizer = new GeneticOptimizer();
        long startTime = System.currentTimeMillis();

        WarehouseController bestController = optimizer.findBestConfiguration(width, height, robotCount, generations);

        long duration = System.currentTimeMillis() - startTime;
        double bestScore = optimizer.getBestFitness();
        LayoutChromosome bestChrom = optimizer.getBestChromosome();

        System.out.println("=== Optimization Complete ===");
        System.out.printf("Execution Time: %d ms%n", duration);
        System.out.printf("Final Best Score: %.2f%n", bestScore);

        if (bestChrom != null) {
            System.out.printf("Details: Deliveries=%d, Storage=%d, Latency=%d, WaitTicks=%d, DeadBatteries=%d%n",
                    bestChrom.getDeliveries(), bestChrom.getStorage(), bestChrom.getLatency(),
                    bestChrom.getWaitTicks(), bestChrom.getDeadBatteries());
        }

        if (bestController != null) {
            ScenarioWriter.saveScenario(bestController, outputFile);
            System.out.println("Optimized layout saved to: " + outputFile);
        } else {
            System.err.println("Optimization failed to produce a valid layout.");
        }

        optimizer.shutdown();
    }
}