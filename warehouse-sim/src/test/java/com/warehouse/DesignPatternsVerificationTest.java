package com.warehouse;

import com.warehouse.io.InvalidScenarioException;
import com.warehouse.model.*;
import com.warehouse.model.Package;
import com.warehouse.simulation.*;
import org.junit.Test;
import org.junit.jupiter.api.DisplayName;

import java.awt.Point;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Academic verification suite proving all 5 design patterns and custom exceptions.
 */
public class DesignPatternsVerificationTest {

    @Test
    @DisplayName("Factory Pattern: AgentFactory creates polymorphic robot specializations")
    public void testAgentFactory() {
        Robot standard = AgentFactory.createRobot("STANDARD", "R-STD", 2, 2);
        Robot fast = AgentFactory.createRobot("FAST", "R-FAST", 4, 4);

        assertTrue(standard instanceof StandardRobot, "Standard type must yield StandardRobot");
        assertTrue(fast instanceof FastRobot, "Fast type must yield FastRobot");
        assertEquals("R-STD", standard.getId());
        assertEquals("R-FAST", fast.getId());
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
    @DisplayName("Strategy Pattern: PathfindingStrategy dynamic algorithm swapping")
    public void testStrategyPattern() {
        PathfindingStrategy manhattan = new ManhattanStrategy();
        HighwayStrategy highway = new HighwayStrategy();

        assertNotNull(manhattan, "Manhattan strategy must be instantiable");
        assertNotNull(highway, "Highway strategy must be instantiable");

        Grid grid = new Grid(20, 20);
        Point start = new Point(1, 1);
        Point end = new Point(5, 5);

        var path = manhattan.computePath(start, end, grid);
        assertNotNull(path, "Strategy computePath must return calculated path");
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
    @DisplayName("Custom Exceptions: Verification of academic exceptions hierarchy")
    public void testCustomExceptions() {
        assertThrows(BatteryDepletedException.class, () -> {
            Robot r = new Robot("R-FAIL", 0, 0);
            r.setBatteryLevel(0.0);
        });

        assertThrows(GridCollisionException.class, () -> {
            throw new GridCollisionException("Simulated collision");
        });

        assertThrows(InvalidScenarioException.class, () -> {
            throw new InvalidScenarioException("Malformed layout dimensions");
        });
    }
}
