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
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

public class FleetMatrixBenchmarkTest {

    public static class RunMetrics {
        public final int robotCount;
        public final int orderCount;
        public final String orderProfile;
        public final long ticks;
        public final double wallSeconds;
        public final long completedEvents;
        public final double throughputPerSec;
        public final double throughputPerTick;
        public final double totalEnergy;
        public final double avgEnergyPerEvent;
        public final long stuckCount;

        public RunMetrics(int robotCount, int orderCount, String orderProfile, long ticks, double wallSeconds,
                          long completedEvents, double throughputPerSec, double throughputPerTick,
                          double totalEnergy, double avgEnergyPerEvent, long stuckCount) {
            this.robotCount = robotCount;
            this.orderCount = orderCount;
            this.orderProfile = orderProfile;
            this.ticks = ticks;
            this.wallSeconds = wallSeconds;
            this.completedEvents = completedEvents;
            this.throughputPerSec = throughputPerSec;
            this.throughputPerTick = throughputPerTick;
            this.totalEnergy = totalEnergy;
            this.avgEnergyPerEvent = avgEnergyPerEvent;
            this.stuckCount = stuckCount;
        }
    }

    private RunMetrics runScenario(int robotCount, int orderCount, String profile, int maxTicks) {
        WarehouseController controller = new WarehouseController(70, 60);
        controller.startSimulation(robotCount);

        for (Point p : controller.getAllShelfLocations()) {
            controller.getGrid().setTile(p.x, p.y, TileType.EMPTY);
        }
        controller.getHighwayManager().analyzeMap(controller.getGrid());

        controller.getInboundQueue().clear();
        controller.getOutboundQueue().clear();

        for (int i = 0; i < orderCount; i++) {
            double weight;
            Package.Priority priority;
            if ("HEAVY".equals(profile)) {
                weight = 30.0 + (i % 20); // 30-49 kg
                priority = Package.Priority.NORMAL;
            } else if ("HIGH_PRIORITY".equals(profile)) {
                weight = 1.0 + (i % 5); // 1-5 kg
                priority = Package.Priority.HIGH;
            } else { // MIXED
                weight = 2.0 + (i % 25); // 2-26 kg
                priority = (i % 4 == 0) ? Package.Priority.HIGH : Package.Priority.NORMAL;
            }
            Package pkg = new Package(weight, priority);

            Order order = new Order(
                "ORD-" + i,
                "ITEM-" + (i % 30),
                "IN-DOCK",
                "SHELF-ZONE",
                pkg,
                Order.Type.INBOUND
            );
            controller.getInboundQueue().add(order);
        }

        long startNs = System.nanoTime();
        for (int tick = 0; tick < maxTicks; tick++) {
            controller.tick();
            int remaining = controller.getInboundQueue().size() + controller.getOutboundQueue().size();
            if (remaining == 0 && controller.getRobotAssignments().isEmpty()) {
                break;
            }
        }
        long durationNs = System.nanoTime() - startNs;
        double wallSeconds = durationNs / 1_000_000_000.0;

        long ticks = controller.getTickCount();
        long completed = controller.getMetricsCollector().getHistory().size();
        double totalEnergy = controller.getTotalEnergyConsumed();
        double avgEnergy = totalEnergy / Math.max(1, completed);
        double throughputSec = completed / Math.max(0.001, wallSeconds);
        double throughputTick = (double) completed / Math.max(1, ticks);
        long stuckCount = controller.getRobots().stream().filter(Robot::isStuck).count();

        return new RunMetrics(robotCount, orderCount, profile, ticks, wallSeconds, completed,
                throughputSec, throughputTick, totalEnergy, avgEnergy, stuckCount);
    }

    @Test
    @DisplayName("Evaluate multi-variable matrix: scaling robots and orders")
    public void testFleetAndOrderMatrix() {
        List<RunMetrics> results = new ArrayList<>();

        // 1. Robot Scaling (Fixed 200 orders, MIXED)
        int[] robotFleetSizes = {5, 15, 30, 60};
        for (int fleet : robotFleetSizes) {
            results.add(runScenario(fleet, 200, "MIXED", 600));
        }

        // 2. Order Scaling (Fixed 25 robots, MIXED)
        int[] orderLoads = {50, 150, 300, 600};
        for (int load : orderLoads) {
            results.add(runScenario(25, load, "MIXED", 600));
        }

        // 3. Weight / Priority Profile Comparison (Fixed 25 robots, 200 orders)
        results.add(runScenario(25, 200, "HIGH_PRIORITY", 600));
        results.add(runScenario(25, 200, "HEAVY", 600));

        System.out.println("\n==========================================================================================================");
        System.out.println("                      AMAZONIA MULTI-VARIABLE FLEET & ORDER BENCHMARK MATRIX                              ");
        System.out.println("==========================================================================================================");
        System.out.printf("%-8s | %-7s | %-13s | %-6s | %-8s | %-9s | %-12s | %-10s | %-11s | %-6s%n",
                "Robots", "Orders", "Profile", "Ticks", "Wall(s)", "Completed", "Throughput/s", "TotalEnergy", "AvgEnergy/Ev", "Stuck");
        System.out.println("----------------------------------------------------------------------------------------------------------");

        for (RunMetrics m : results) {
            System.out.printf("%-8d | %-7d | %-13s | %-6d | %-8.3f | %-9d | %-12.2f | %-10.2f | %-11.2f | %-6d%n",
                    m.robotCount, m.orderCount, m.orderProfile, m.ticks, m.wallSeconds,
                    m.completedEvents, m.throughputPerSec, m.totalEnergy, m.avgEnergyPerEvent, m.stuckCount);
            assertTrue(m.completedEvents > 0, "Scenario must process orders");
            assertTrue(m.throughputPerSec > 0, "Throughput must be positive");
        }
        System.out.println("==========================================================================================================\n");
    }
}
