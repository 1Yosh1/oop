package com.warehouse;

import com.warehouse.model.Grid;
import com.warehouse.model.TileType;
import com.warehouse.optimizer.GeneticOptimizer;
import com.warehouse.optimizer.LayoutChromosome;
import com.warehouse.simulation.WarehouseController;
import org.junit.Test;
import org.junit.jupiter.api.DisplayName;

import java.awt.Point;
import java.util.Collections;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for genetic algorithm headless execution, chromosome crossover, mutation, and layout validity.
 */
public class GeneticOptimizerTest {

    @Test
    @org.junit.jupiter.api.Test
    @DisplayName("Verify LayoutChromosome creates valid non-overlapping coordinates")
    public void testLayoutChromosomeNonOverlappingCoordinates() {
        Random rand = new Random(42);
        int width = 30;
        int height = 25;
        int numShelves = 20;
        int numChargers = 5;

        LayoutChromosome chrom = LayoutChromosome.createRandom(width, height, numShelves, numChargers, rand);

        Set<Point> shelves = chrom.getShelves();
        Set<Point> chargers = chrom.getChargers();

        assertEquals(numShelves, shelves.size(), "Chromosome must contain exact number of requested shelves");
        assertEquals(numChargers, chargers.size(), "Chromosome must contain exact number of requested chargers");

        // Shelves and chargers must be disjoint
        assertTrue(Collections.disjoint(shelves, chargers), "Shelves and chargers must never overlap");

        // Verify bounds
        for (Point s : shelves) {
            assertTrue(s.x >= 0 && s.x < width, "Shelf X must be within grid width");
            assertTrue(s.y >= 0 && s.y < height, "Shelf Y must be within grid height");
        }
        for (Point c : chargers) {
            assertTrue(c.x >= 0 && c.x < width, "Charger X must be within grid width");
            assertTrue(c.y >= 0 && c.y < height, "Charger Y must be within grid height");
        }
    }

    @Test
    @org.junit.jupiter.api.Test
    @DisplayName("Verify crossover and mutation preserve non-overlapping layout constraint")
    public void testCrossoverAndMutationPreserveConstraints() {
        Random rand = new Random(101);
        int width = 25;
        int height = 20;

        LayoutChromosome p1 = LayoutChromosome.createRandom(width, height, 15, 4, rand);
        LayoutChromosome p2 = LayoutChromosome.createRandom(width, height, 15, 4, rand);

        // Crossover
        LayoutChromosome child = LayoutChromosome.crossover(p1, p2, rand);
        assertNotNull(child);
        assertTrue(Collections.disjoint(child.getShelves(), child.getChargers()), "Child shelves and chargers must not overlap after crossover");

        // Mutation
        child.mutate(rand, 0.5); // High mutation rate to test coordinate replacement
        assertTrue(Collections.disjoint(child.getShelves(), child.getChargers()), "Shelves and chargers must remain non-overlapping after mutation");
    }

    @Test
    @org.junit.jupiter.api.Test
    @DisplayName("Verify GeneticOptimizer runs headless and produces valid WarehouseController")
    public void testGeneticOptimizerHeadlessRun() {
        GeneticOptimizer optimizer = new GeneticOptimizer();
        try {
            int width = 25;
            int height = 20;
            int robotCount = 4;

            // Run 1 generation headless test
            WarehouseController result = optimizer.findBestConfiguration(width, height, robotCount, 1);

            assertNotNull(result, "Optimizer must return a valid WarehouseController");
            Grid grid = result.getGrid();
            assertNotNull(grid, "Resulting controller must have a grid");

            // Verify shelves and chargers are placed in grid without overlap
            int shelfCount = 0;
            int chargerCount = 0;
            for (int x = 0; x < width; x++) {
                for (int y = 0; y < height; y++) {
                    TileType tile = grid.getTile(x, y);
                    if (tile == TileType.SHELF) {
                        shelfCount++;
                    } else if (tile == TileType.CHARGING_STATION) {
                        chargerCount++;
                    }
                }
            }

            assertTrue(shelfCount > 0, "Warehouse layout must have shelf tiles placed");
            assertTrue(chargerCount > 0, "Warehouse layout must have charging station tiles placed");
            assertTrue(optimizer.getBestFitness() > Double.NEGATIVE_INFINITY, "Best fitness score must be calculated");
        } finally {
            optimizer.shutdown();
        }
    }
}
