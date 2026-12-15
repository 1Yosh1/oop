package com.warehouse;

import com.warehouse.model.Grid;
import com.warehouse.model.Robot;
import com.warehouse.model.StandardRobot;
import com.warehouse.model.TileType;
import com.warehouse.simulation.StuckMonitor;
import com.warehouse.simulation.WarehouseController;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.Point;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for deadlock detection and evasive maneuvers using StuckMonitor (zero reflection).
 */
public class DeadlockRecoveryTest {

    @Test
    @DisplayName("Verify StuckMonitor detects robot blocked > 5 ticks and triggers evasive maneuver")
    public void testStuckMonitorDetectsBlockedRobotAndEvades() {
        WarehouseController controller = new WarehouseController(20, 20);
        Grid grid = controller.getGrid();
        StuckMonitor monitor = new StuckMonitor();

        Robot robot = new StandardRobot("R-Blocked", 5, 5);
        robot.setTarget(new Point(5, 10));
        robot.setPath(List.of(new Point(5, 6), new Point(5, 7)));

        controller.replaceRobots(List.of(robot));

        monitor.update(controller);
        assertEquals(0, monitor.getBlockedTicks(robot.getId()));

        for (int i = 1; i <= 5; i++) {
            robot.waitOneTick();
            monitor.update(controller);
            assertEquals(i, monitor.getBlockedTicks(robot.getId()));
            assertFalse(monitor.isStuck(robot.getId()));
        }

        robot.waitOneTick();
        monitor.update(controller);

        assertFalse(robot.getPath().isEmpty(), "Evasive path must be assigned to stuck robot");
        Point evasiveStep = robot.peekNextStep();
        assertNotNull(evasiveStep, "Evasive step must not be null");

        int dist = Math.abs(evasiveStep.x - 5) + Math.abs(evasiveStep.y - 5);
        assertEquals(1, dist, "Evasive step must be adjacent neighbor");
        assertNotEquals(TileType.SHELF, grid.getTile(evasiveStep.x, evasiveStep.y));
    }

    @Test
    @DisplayName("Verify manual computeEvasiveStep avoids obstacles and shelves")
    public void testComputeEvasiveStepAvoidsShelvesAndRobots() {
        WarehouseController controller = new WarehouseController(10, 10);
        Grid grid = controller.getGrid();
        StuckMonitor monitor = new StuckMonitor();

        Robot stuckRobot = new StandardRobot("R-Target", 2, 2);
        Robot blocker = new StandardRobot("R-Blocker", 1, 2);
        controller.replaceRobots(List.of(stuckRobot, blocker));

        grid.setTile(2, 1, TileType.SHELF);
        grid.setTile(2, 3, TileType.SHELF);

        Point evasive = monitor.computeEvasiveStep(stuckRobot, grid, controller);
        assertNotNull(evasive, "Must find available unblocked tile");
        assertEquals(new Point(3, 2), evasive);

        boolean evaded = monitor.triggerEvasiveManeuver(stuckRobot, grid, controller);
        assertTrue(evaded);
        assertEquals(new Point(3, 2), stuckRobot.peekNextStep());
    }

    @Test
    @DisplayName("Verify robot movement resets blocked tick counter")
    public void testRobotMovementResetsBlockedCounter() {
        WarehouseController controller = new WarehouseController(20, 20);
        StuckMonitor monitor = new StuckMonitor();

        Robot robot = new StandardRobot("R-Moving", 4, 4);
        robot.setTarget(new Point(10, 10));
        controller.replaceRobots(List.of(robot));

        monitor.update(controller);
        for (int i = 0; i < 5; i++) {
            monitor.update(controller);
        }
        assertEquals(5, monitor.getBlockedTicks(robot.getId()));

        robot.setPath(List.of(new Point(4, 5)));
        robot.move();
        assertEquals(4, robot.getX());
        assertEquals(5, robot.getY());

        monitor.update(controller);
        assertEquals(0, monitor.getBlockedTicks(robot.getId()));
    }
}
