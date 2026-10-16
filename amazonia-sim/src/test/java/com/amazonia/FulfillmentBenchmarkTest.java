package com.amazonia;

import com.amazonia.model.Order;
import com.amazonia.model.Package;
import com.amazonia.model.Robot;
import com.amazonia.model.RobotState;
import com.amazonia.model.TileType;
import com.amazonia.simulation.WarehouseController;
import org.junit.Test;
import org.junit.jupiter.api.DisplayName;

import java.awt.Point;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 500-order throughput benchmark test running headless simulation under high order volume.
 */
public class FulfillmentBenchmarkTest {

    @Test
    @org.junit.jupiter.api.Test
    @DisplayName("500-order throughput and energy efficiency benchmark")
    public void testFiveHundredOrderThroughputBenchmark() {
        WarehouseController controller = new WarehouseController(70, 60);
        int robotCount = 20;
        controller.startSimulation(robotCount);

        // Make shelf pickup/stow target tiles accessible for HighwayStrategy pathfinding
        for (Point p : controller.getAllShelfLocations()) {
            controller.getGrid().setTile(p.x, p.y, TileType.EMPTY);
        }
        controller.getHighwayManager().analyzeMap(controller.getGrid());

        // Inject 500 high-volume orders
        int totalOrders = 500;
        controller.getInboundQueue().clear();
        controller.getOutboundQueue().clear();

        for (int i = 0; i < totalOrders; i++) {
            double weight = 2.0 + (i % 25);
            Package.Priority priority = (i % 5 == 0) ? Package.Priority.HIGH : Package.Priority.NORMAL;
            Package pkg = new Package(weight, priority);

            Order order = new Order(
                "ORD-" + i,
                "ITEM-" + (i % 40),
                "IN-DOCK",
                "SHELF-ZONE",
                pkg,
                Order.Type.INBOUND
            );
            controller.getInboundQueue().add(order);
        }

        assertEquals(totalOrders, controller.getInboundQueue().size(), "Inbound queue must contain 500 orders");

        long startNs = System.nanoTime();
        int maxTicks = 1200;

        for (int tick = 0; tick < maxTicks; tick++) {
            controller.tick();

            int remaining = controller.getInboundQueue().size() + controller.getOutboundQueue().size();
            if (remaining == 0 && controller.getRobotAssignments().isEmpty()) {
                break;
            }
        }

        long durationNs = System.nanoTime() - startNs;
        double elapsedSeconds = durationNs / 1_000_000_000.0;

        long ticksExecuted = controller.getTickCount();
        long completedEvents = controller.getMetricsCollector().getHistory().size();
        double totalEnergyConsumed = controller.getTotalEnergyConsumed();
        double avgEnergyPerEvent = totalEnergyConsumed / Math.max(1, completedEvents);
        double throughputEventsPerSec = completedEvents / Math.max(0.001, elapsedSeconds);
        double throughputPerTick = (double) completedEvents / Math.max(1, ticksExecuted);

        System.out.println("=================================================");
        System.out.println("   AMAZONIA 500-ORDER FULFILLMENT BENCHMARK     ");
        System.out.println("=================================================");
        System.out.printf("Ticks Executed      : %d%n", ticksExecuted);
        System.out.printf("Simulation Time     : %.3f s%n", elapsedSeconds);
        System.out.printf("Fulfillment Events  : %d%n", completedEvents);
        System.out.printf("Throughput          : %.2f events/sec (%.3f events/tick)%n", throughputEventsPerSec, throughputPerTick);
        System.out.printf("Total Energy Used   : %.2f units%n", totalEnergyConsumed);
        System.out.printf("Avg Energy / Event  : %.2f units/event%n", avgEnergyPerEvent);
        System.out.println("=================================================");

        // Verifications
        assertTrue(ticksExecuted > 0, "Simulation must execute ticks");
        assertTrue(completedEvents > 0, "Warehouse must process fulfillment events");
        assertTrue(throughputEventsPerSec > 0.0, "Throughput must be positive");
        assertTrue(totalEnergyConsumed >= 0.0, "Total energy must be non-negative");

        // Verify robot fleet integrity (no deadlocked unrecoverable crashes)
        List<Robot> robots = controller.getRobots();
        long crashedCount = robots.stream().filter(r -> r.getState() == RobotState.CRASHED).count();
        assertEquals(0, crashedCount, "No robots should crash during normal benchmark run");
    }
}
