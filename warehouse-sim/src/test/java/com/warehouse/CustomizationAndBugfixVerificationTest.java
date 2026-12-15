package com.warehouse;

import com.warehouse.io.InvalidScenarioException;
import com.warehouse.io.ScenarioLoader;
import com.warehouse.io.ScenarioWriter;
import com.warehouse.model.*;
import com.warehouse.model.Package;
import com.warehouse.simulation.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.Point;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies all customization features (polymorphic robots, pluggable pathfinding & assignment strategies,
 * procedural layout generation, live floor editing, scenario save/load) and regression-tests live order integrity.
 */
public class CustomizationAndBugfixVerificationTest {

    @Test
    @DisplayName("Live Sim Integrity: 200 orders on unmodified mega_warehouse complete 100% with 0 lost orders and 0 leaked locks")
    public void testFullOrderCompletionNoLossesOrResourceLeaks() {
        WarehouseController controller = new WarehouseController(70, 60);
        controller.startSimulation(25);

        int initialTotal = controller.getInboundQueue().size() + controller.getOutboundQueue().size();
        assertEquals(200, initialTotal, "Must queue 200 initial orders");

        int maxTicks = 1200;
        for (int t = 0; t < maxTicks; t++) {
            controller.tick();
            if (controller.getInboundQueue().isEmpty()
                    && controller.getOutboundQueue().isEmpty()
                    && controller.getRobotAssignments().isEmpty()) {
                // Run 25 cooldown ticks for parking/charging settlement
                for (int c = 0; c < 25; c++) controller.tick();
                break;
            }
        }

        assertEquals(200, controller.getOrdersCompleted(), "All 200 orders must complete without any overwritten/lost orders");
        assertEquals(0, controller.getInboundQueue().size(), "Inbound queue must be empty");
        assertEquals(0, controller.getOutboundQueue().size(), "Outbound queue must be empty");
        assertEquals(0, controller.getRobotAssignments().size(), "No stranded robot assignments");

        long crashed = controller.getRobots().stream().filter(r -> r.getState() == RobotState.CRASHED).count();
        assertEquals(0, crashed, "Zero crashed robots");

        // Any remaining reservedResources must strictly belong to robots actively charging or moving to a parking spot
        long activeTargets = controller.getRobots().stream().filter(r -> r.getTarget() != null || r.isCharging()).count();
        assertTrue(controller.getReservedResources().size() <= activeTargets,
                "No leaked shelf/parking reservations (reserved=" + controller.getReservedResources().size()
                        + ", activeTargets=" + activeTargets + ")");
    }

    @Test
    @DisplayName("Polymorphism & Specialist Auction: HeavyCarrierRobot wins heavy order, FastRobot sprints 2 tiles/tick unloaded")
    public void testPolymorphicSpecializationsAndAuctions() {
        Robot std = AgentFactory.createRobot("STANDARD", "R-STD", 10, 10);
        Robot fast = AgentFactory.createRobot("FAST", "R-FAST", 10, 10);
        Robot heavy = AgentFactory.createRobot("HEAVY", "R-HVY", 10, 10);

        assertTrue(std instanceof StandardRobot);
        assertTrue(fast instanceof FastRobot);
        assertTrue(heavy instanceof HeavyCarrierRobot);

        // FastRobot sprints 2 steps/tick unloaded, 1 step/tick loaded
        assertEquals(2, fast.getMaxStepsPerTick());
        fast.pickup(new Package(5.0, Package.Priority.HIGH));
        assertEquals(1, fast.getMaxStepsPerTick());
        fast.drop();

        // HeavyCarrierRobot drains significantly less battery under 40kg load than StandardRobot
        Package heavyLoad = new Package(40.0, Package.Priority.NORMAL);
        std.pickup(heavyLoad);
        heavy.pickup(heavyLoad);
        assertTrue(heavy.getCurrentDrainPerTick() < std.getCurrentDrainPerTick(),
                "HeavyCarrierRobot must drain less battery on 40kg payload");
        std.drop();
        heavy.drop();

        // BatteryAwareAssigner favors HeavyCarrierRobot for heavy order at equal distance
        SimulationConfig cfg = new SimulationConfig();
        BatteryAwareAssigner assigner = new BatteryAwareAssigner();
        Order heavyOrder = new Order("H-1", "C", "D", "STEEL", heavyLoad, Order.Type.OUTBOUND);
        Robot heavyWinner = assigner.selectRobot(List.of(std, fast, heavy), new Point(20, 20), heavyOrder, cfg);
        assertEquals("R-HVY", heavyWinner.getId(), "HeavyCarrierRobot must win heavy payload auction");

        // BatteryAwareAssigner favors FastRobot for high-priority light order at equal distance
        Order urgentLight = new Order("U-1", "C", "D", "CHIP", new Package(2.0, Package.Priority.HIGH), Order.Type.OUTBOUND);
        Robot fastWinner = assigner.selectRobot(List.of(std, fast, heavy), new Point(20, 20), urgentLight, cfg);
        assertEquals("R-FAST", fastWinner.getId(), "FastRobot must win urgent light payload auction");
    }

    @Test
    @DisplayName("Customization: Procedural layout, hot-swapped pathfinders/assigners, live edits, and JSON/CSV save/reload")
    public void testProceduralLayoutStrategyHotSwapAndSaveLoad() throws InvalidScenarioException, IOException {
        WarehouseController controller = new WarehouseController(45, 35);
        SimulationConfig cfg = controller.getConfig();
        cfg.setScenarioSource(SimulationConfig.ScenarioSource.PROCEDURAL);
        cfg.setGridWidth(45);
        cfg.setGridHeight(35);
        cfg.setShelfDensityPercent(40);
        cfg.setInboundDockCount(4);
        cfg.setOutboundDockCount(4);
        cfg.setChargerCount(8);
        cfg.setFleetSize(12);
        cfg.setFastRobotPercent(35);
        cfg.setHeavyRobotPercent(25);
        cfg.setInitialOrderCount(40);
        cfg.setContinuousOrdersPer100Ticks(5);

        controller.applyConfigurationAndReset();

        assertEquals(45, controller.getGrid().getWidth());
        assertEquals(35, controller.getGrid().getHeight());
        assertEquals(12, controller.getRobots().size());
        assertFalse(controller.getAllShelfLocations().isEmpty(), "Procedural layout must generate shelves");

        // Run 40 ticks with Highway A* + Battery Specialist
        for (int i = 0; i < 40; i++) controller.tick();

        // Hot-swap live to Bidirectional A* + Nearest Greedy + Heaviest First
        cfg.setPathfindingMode(SimulationConfig.PathfindingMode.PURE_ASTAR);
        cfg.setAssignmentMode(SimulationConfig.AssignmentMode.NEAREST_GREEDY);
        cfg.setOrderPriorityMode(SimulationConfig.OrderPriorityMode.HEAVIEST_FIRST);
        controller.applyRuntimePolicies();
        for (int i = 0; i < 40; i++) controller.tick();

        // Hot-swap live to Greedy Best-First + Round Robin + Live Fleet & Order Injection
        cfg.setPathfindingMode(SimulationConfig.PathfindingMode.GREEDY_BEST_FIRST);
        cfg.setAssignmentMode(SimulationConfig.AssignmentMode.ROUND_ROBIN);
        controller.applyRuntimePolicies();
        assertNotNull(controller.addLiveRobot("FAST"));
        assertEquals(13, controller.getRobots().size());
        controller.injectLiveOrders(10, "MIXED");

        for (int i = 0; i < 60; i++) controller.tick();
        assertTrue(controller.getOrdersCompleted() > 0, "Custom procedural simulation must complete orders across strategy swaps");

        // Save scenario snapshot and reload into fresh Grid
        File tempJson = new File("target/test_custom_scenario_snapshot.json");
        ScenarioWriter.saveScenario(controller.getGrid(), controller.getRobots(), tempJson.getAbsolutePath());
        assertTrue(tempJson.exists());

        // Verify Locale.US CSV export produces valid 7-column rows (no European decimal commas)
        File tempCsv = new File("target/test_metrics_export.csv");
        controller.getMetricsCollector().dumpToCSV(tempCsv.getAbsolutePath());
        List<String> csvLines = Files.readAllLines(tempCsv.toPath());
        assertTrue(csvLines.size() > 1, "CSV export must contain header and events");
        assertEquals(7, csvLines.get(1).split(",").length, "CSV row must strictly have 7 columns under any JVM locale");
        tempCsv.delete();

        int[] dims = ScenarioLoader.peekDimensions(tempJson);
        assertEquals(45, dims[0]);
        assertEquals(35, dims[1]);

        Grid reloadedGrid = new Grid(dims[0], dims[1]);
        List<Robot> reloadedRobots = ScenarioLoader.loadFromFile(tempJson, reloadedGrid);
        assertEquals(controller.getRobots().size(), reloadedRobots.size());
        assertTrue(reloadedRobots.stream().anyMatch(r -> r instanceof FastRobot), "Reloaded JSON must preserve FastRobot subtype");
        tempJson.delete();
    }

    @Test
    @DisplayName("Dock Anti-Jam & Authentic DES: 60-robot stress run never parks at docks, interleaves In/Out, and executes DES calendar")
    public void testZeroDockClumpingAndAuthenticDesExecution() {
        WarehouseController controller = new WarehouseController(70, 60);
        controller.getConfig().setStaggerInitialBattery(true);
        controller.startSimulation(60);

        // 1. Verify interleaved fair dispatch: within first 60 ticks BOTH inbound and outbound queues must drain simultaneously
        int initialIn = controller.getInboundQueue().size();
        int initialOut = controller.getOutboundQueue().size();
        for (int t = 0; t < 60; t++) {
            controller.tick();
        }
        assertTrue(controller.getInboundQueue().size() < initialIn, "Inbound orders must be dispatched immediately");
        assertTrue(controller.getOutboundQueue().size() < initialOut, "Outbound orders must ALSO be dispatched immediately (no Inbound monopoly)");

        // 2. Finish batch + cooldown and verify ZERO robots clump/park in front of West (x<=6) or East (x>=63) docks
        for (int t = 60; t < 900; t++) {
            controller.tick();
            if (controller.getInboundQueue().isEmpty()
                    && controller.getOutboundQueue().isEmpty()
                    && controller.getRobotAssignments().isEmpty()) {
                for (int c = 0; c < 40; c++) controller.tick();
                break;
            }
        }

        assertEquals(200, controller.getOrdersCompleted(), "All 200 orders must complete cleanly with 60 robots");
        assertTrue(controller.getDesEventsProcessed() > 1000,
                "DES calendar must execute real movement, service, arrival, and completion events, got: " + controller.getDesEventsProcessed());
        assertTrue(controller.getAverageTaskCompletionTicks() > 0.0, "DES must record positive average task completion time");

        long loiteringAtWestDocks = controller.getRobots().stream()
                .filter(r -> r.isIdle() && r.getTarget() == null && r.getX() <= 6)
                .count();
        long loiteringAtEastDocks = controller.getRobots().stream()
                .filter(r -> r.isIdle() && r.getTarget() == null && r.getX() >= 63)
                .count();
        assertEquals(0, loiteringAtWestDocks, "Zero idle robots may park on West Inbound Dock apron");
        assertEquals(0, loiteringAtEastDocks, "Zero idle robots may park on East Outbound Dock apron");
    }

    @Test
    @DisplayName("OOP Encapsulation & Domain Integrity: Unmodifiable views, Position, Station hierarchy, and GridCollisionException")
    public void testEncapsulationPositionStationsAndCollisionBoundary() {
        WarehouseController controller = new WarehouseController(70, 60);
        controller.startSimulation(10);

        // 1. Strict Information Hiding: all collection getters must reject external mutation
        assertThrows(UnsupportedOperationException.class, () -> controller.getReservedResources().clear());
        assertThrows(UnsupportedOperationException.class, () -> controller.getShelfInventory().clear());
        assertThrows(UnsupportedOperationException.class, () -> controller.getRobotAssignments().clear());
        assertThrows(UnsupportedOperationException.class, () -> controller.getInboundQueue().clear());
        assertThrows(UnsupportedOperationException.class, () -> controller.getInboundDocks().clear());

        // 2. Immutable Position & Polymorphic Station Registry
        Position inDockPos = Position.from(controller.getInboundDocks().get(0));
        Position chargerPos = Position.from(controller.getChargers().get(0));
        Position shelfPos = Position.from(controller.getAllShelfLocations().get(0));

        assertTrue(controller.getStationAt(inDockPos) instanceof DockStation);
        assertTrue(controller.getStationAt(chargerPos) instanceof ChargingStation);
        assertTrue(controller.getStationAt(shelfPos) instanceof ShelfStation);

        // 3. GridCollisionException thrown by real Grid validation boundary
        Grid g = controller.getGrid();
        assertThrows(GridCollisionException.class, () -> g.validateMoveTarget(new Position(-1, 0), new Position(5, 5), false));
        assertThrows(GridCollisionException.class, () -> g.validateMoveTarget(new Position(10, 10), new Position(5, 5), true));
        assertThrows(GridCollisionException.class, () -> g.validateMoveTarget(shelfPos, new Position(0, 5), false));
    }
}
