package com.warehouse;

import com.warehouse.io.InvalidScenarioException;
import com.warehouse.io.ScenarioLoader;
import com.warehouse.model.*;
import com.warehouse.model.Package;
import com.warehouse.simulation.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.Point;
import java.io.File;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Academic verification suite proving OOP design patterns, peer-to-peer interactions,
 * polymorphic station delegation, and real boundary exception handling.
 */
public class DesignPatternsVerificationTest {

    @Test
    @DisplayName("Factory Pattern: AgentFactory creates polymorphic robot specializations")
    public void testAgentFactory() {
        Robot standard = AgentFactory.createRobot("STANDARD", "R-STD", 2, 2);
        Robot fast = AgentFactory.createRobot("FAST", "R-FAST", 4, 4);
        Robot heavy = AgentFactory.createRobot("HEAVY", "R-HVY", 6, 6);

        assertInstanceOf(StandardRobot.class, standard);
        assertInstanceOf(FastRobot.class, fast);
        assertInstanceOf(HeavyCarrierRobot.class, heavy);
        assertEquals("STANDARD", standard.getTypeLabel());
        assertEquals("FAST", fast.getTypeLabel());
        assertEquals("HEAVY", heavy.getTypeLabel());
    }

    @Test
    @DisplayName("Observer Pattern: WarehouseController notifies observers on state change")
    public void testObserverPattern() {
        WarehouseController controller = new WarehouseController(30, 30);
        AtomicBoolean notified = new AtomicBoolean(false);

        controller.addObserver(evt -> {
            if ("modelUpdate".equals(evt.getPropertyName())) {
                notified.set(true);
            }
        });

        controller.tick();
        assertTrue(notified.get(), "Observer must receive property change event upon tick");
    }

    @Test
    @DisplayName("Strategy Pattern: All 3 AbstractGridPathfinder subclasses respect physical obstacles")
    public void testStrategyPattern() {
        Grid grid = new Grid(12, 12);
        // Place vertical shelf wall with a gap at y=10
        for (int y = 0; y < 10; y++) {
            grid.setTile(5, y, TileType.SHELF);
        }
        Point start = new Point(2, 2);
        Point end = new Point(8, 2);

        List<PathfindingStrategy> strategies = List.of(
                new AStarStrategy(),
                new GreedyPathStrategy(),
                new HighwayStrategy()
        );

        for (PathfindingStrategy strategy : strategies) {
            List<Point> path = strategy.computePath(start, end, grid);
            assertFalse(path.isEmpty(), strategy.getClass().getSimpleName() + " must route around shelf wall");
            assertEquals(end, path.get(path.size() - 1));
            for (Point step : path) {
                assertNotEquals(TileType.SHELF, grid.getTile(step.x, step.y),
                        strategy.getClass().getSimpleName() + " must never cut through shelf walls");
            }
        }
    }

    @Test
    @DisplayName("Command Pattern: TaskCommand encapsulates warehouse work requests")
    public void testCommandPattern() {
        WarehouseController controller = new WarehouseController(30, 30);
        Robot robot = AgentFactory.createRobot("STANDARD", "R-CMD", 1, 1);
        Package pkg = new Package(5.0, Package.Priority.HIGH);
        Order order = new Order("ORD-CMD", "Customer", "Dock", "ITEM", pkg, Order.Type.INBOUND);
        Point dock = new Point(0, 5);
        Point shelf = new Point(10, 10);

        TaskCommand stowCmd = new StowTaskCommand(controller, robot, order, dock, shelf);
        assertEquals(dock, stowCmd.getOrigin());
        assertEquals(shelf, stowCmd.getDestination());
        assertEquals(Package.Priority.HIGH, stowCmd.getPriority());

        stowCmd.execute();
        assertEquals(shelf, robot.getTarget(), "Executing command must configure robot target");
        assertEquals(RobotState.STOWING, robot.getState(), "Executing command must transition robot state");
    }

    @Test
    @DisplayName("Custom Exceptions: Real boundary triggers for unchecked WarehouseException & checked InvalidScenarioException")
    public void testCustomExceptions() {
        // 1. BatteryDepletedException (unchecked domain exception extending WarehouseException)
        Robot r = new StandardRobot("R-FAIL", 0, 0);
        BatteryDepletedException bde = assertThrows(BatteryDepletedException.class, () -> r.setBatteryLevel(0.0));
        assertInstanceOf(WarehouseException.class, bde);

        // 2. GridCollisionException thrown by real Grid.validateMoveTarget boundary
        Grid grid = new Grid(10, 10);
        grid.setTile(4, 4, TileType.SHELF);
        GridCollisionException gce = assertThrows(GridCollisionException.class,
                () -> grid.validateMoveTarget(new Position(4, 4), new Position(9, 9), false));
        assertInstanceOf(WarehouseException.class, gce);

        // 3. InvalidScenarioException (true checked Exception) thrown by real ScenarioLoader boundary
        assertFalse(RuntimeException.class.isAssignableFrom(InvalidScenarioException.class),
                "InvalidScenarioException must be a true checked exception");
        assertThrows(InvalidScenarioException.class,
                () -> ScenarioLoader.loadFromFile(new File("nonexistent_scenario_xyz.json"), grid));
    }

    @Test
    @DisplayName("P2P Interaction: Robot directly negotiates yield and interacts polymorphically with Station")
    public void testPeerToPeerYieldAndStationPolymorphism() {
        Grid grid = new Grid(10, 10);
        Robot approaching = new FastRobot("R-FAST", 4, 5);
        Robot blocker = new StandardRobot("R-BLOCK", 5, 5);

        boolean yielded = blocker.tryYieldTo(approaching, grid, p -> p.equals(new Point(4, 5)));
        assertTrue(yielded, "Blocker robot must sidestep directly for approaching peer");
        assertNotEquals(new Position(5, 5), blocker.getPosition());
        assertNotEquals(new Position(4, 5), blocker.getPosition());

        Station shelf = new ShelfStation("SHF-1", new Position(2, 2));
        Station dock = new DockStation("IN-1", new Position(0, 2), DockStation.Direction.INBOUND, 2);
        Package pkg = new Package(15.0, Package.Priority.NORMAL);

        assertTrue(shelf.acceptStow("BOX-1", pkg));
        assertTrue(shelf.hasStoredItem());
        assertEquals(pkg, shelf.dispensePick());
        assertFalse(shelf.hasStoredItem());
        assertFalse(dock.acceptStow("BOX-1", pkg), "DockStation must reject shelf stow polymorphically");
    }

    @Test
    public void testMultiTypingAdHocAndParametricPolymorphism() {
        FastRobot fast = new FastRobot("F-1", 1, 1);
        HeavyCarrierRobot heavy = new HeavyCarrierRobot("H-1", 2, 2);

        // Multi-typing via interfaces: Robot acts as both Movable and Rechargeable
        Movable movableUnit = fast;
        Rechargeable rechargeableUnit = fast;

        // Ad-hoc polymorphism (method overloading): moveTo(Position) vs moveTo(int, int)
        movableUnit.moveTo(new Position(4, 5));
        assertEquals(new Position(4, 5), movableUnit.getPosition());
        movableUnit.moveTo(6, 7);
        assertEquals(6, movableUnit.getX());
        assertEquals(7, movableUnit.getY());

        // Ad-hoc polymorphism (method overloading): recharge() vs recharge(double)
        fast.setBatteryLevel(50.0);
        assertTrue(rechargeableUnit.needsRecharge(55.0));
        rechargeableUnit.recharge(10.0);
        assertEquals(60.0, rechargeableUnit.getBatteryLevel(), 1e-6);
        rechargeableUnit.recharge();
        assertEquals(60.0 + fast.getChargeRatePerTick(), rechargeableUnit.getBatteryLevel(), 1e-6);

        // Interface subtyping in ChargingStation
        ChargingStation charger = new ChargingStation("CHG-1", new Position(0, 0));
        assertTrue(charger.estimateRechargeTicks(rechargeableUnit) > 0.0);

        // Parametric polymorphism: custom bounded generic EntityRegistry<Robot>
        EntityRegistry<Robot> registry = new EntityRegistry<>();
        registry.register(fast);
        registry.register(heavy);
        assertEquals(2, registry.size());
        assertTrue(registry.findById("F-1").isPresent());
        assertEquals(1, registry.findByType(FastRobot.class).size());
        assertEquals(1, registry.findByType(HeavyCarrierRobot.class).size());
        assertEquals(1, registry.findAll(r -> r.getBatteryLevel() < 90.0).size());
    }
}
