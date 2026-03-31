package com.amazonia;

import com.amazonia.optimizer.GeneticOptimizer;
import com.amazonia.simulation.WarehouseController;
import com.amazonia.io.ScenarioWriter;

public class OptimizerRunner {
    public static void main(String[] args) {
        System.out.println("=== Starting Genetic Optimizer Engine ===");
        System.out.println("Goal: Find best layout for 50x50 grid with 10 robots.");
        
        GeneticOptimizer optimizer = new GeneticOptimizer();
        
        long startTime = System.currentTimeMillis();
        
        // Run Optimization
        WarehouseController bestController = optimizer.findBestConfiguration(50, 50, 10);
        
        long endTime = System.currentTimeMillis();
        
        System.out.println("=== Optimization Complete ===");
        System.out.println("Time taken: " + (endTime - startTime) + "ms");
        
        if (bestController != null) {
            System.out.println("Best Layout Found: Energy Used = " + bestController.getTotalEnergyConsumed());
            ScenarioWriter.saveScenario(bestController, "optimized_layout.json");
        } else {
            System.err.println("Optimization failed to produce a result.");
        }
        
        optimizer.shutdown();
    }
}