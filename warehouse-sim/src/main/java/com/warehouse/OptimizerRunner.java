package com.warehouse;

import com.warehouse.io.ScenarioWriter;
import com.warehouse.optimizer.GeneticOptimizer;
import com.warehouse.optimizer.LayoutChromosome;
import com.warehouse.simulation.WarehouseController;

import java.io.IOException;

public class OptimizerRunner {
    public static void main(String[] args) {
        int width = 50;
        int height = 50;
        int robotCount = 20;
        int generations = 10;
        String outputFile = "optimized_layout.json";

        // Parse arguments (flags or positional, ignoring optional --optimize prefix)
        int posIdx = 0;
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--optimize":
                    break;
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
                    if (!args[i].startsWith("-")) {
                        try {
                            if (posIdx == 0) width = Integer.parseInt(args[i]);
                            else if (posIdx == 1) height = Integer.parseInt(args[i]);
                            else if (posIdx == 2) robotCount = Integer.parseInt(args[i]);
                            else if (posIdx == 3) generations = Integer.parseInt(args[i]);
                            posIdx++;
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
            try {
                ScenarioWriter.saveScenario(bestController.getGrid(), bestController.getRobots(), outputFile);
                System.out.println("Optimized layout saved to: " + outputFile);
            } catch (IOException e) {
                System.err.println("Failed to save optimized layout: " + e.getMessage());
            }
        } else {
            System.err.println("Optimization failed to produce a valid layout.");
        }

        optimizer.shutdown();
    }
}