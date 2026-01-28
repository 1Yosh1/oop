package com.amazonia;

import com.amazonia.optimizer.GeneticOptimizer;
import com.amazonia.simulation.WarehouseController;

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
        System.out.println("Best Layout Found: Energy Used = " + bestController.getTotalEnergyConsumed());
        
        optimizer.shutdown();
    }
}