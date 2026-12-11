package com.warehouse;

import com.warehouse.model.Grid;
import com.warehouse.model.Robot;
import com.warehouse.model.RobotState;
import com.warehouse.model.TileType;
import com.warehouse.simulation.StuckMonitor;
import com.warehouse.simulation.WarehouseController;
import org.junit.Test;
import org.junit.jupiter.api.DisplayName;

import java.awt.Point;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for deadlock detection and evasive maneuvers using StuckMonitor.
 */
public class DeadlockRecoveryTest {

    @SuppressWarnings("unchecked")
    private void addRobot(WarehouseController controller, Robot robot) {
        try {
            java.lang.reflect.Field field = WarehouseController.class.getDeclaredField("robots");
            field.setAccessible(true);
            List<Robot> list = (List<Robot>) field.get(controller);
            list.add(robot);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    @org.junit.jupiter.api.Test
    @DisplayName("Verify StuckMonitor detects robot blocked > 5 ticks and triggers evasive maneuver")
    public void testStuckMonitorDetectsBlockedRobotAndEvades() {
        WarehouseController controller = new WarehouseController(20, 20);
        Grid grid = controller.getGrid();
        StuckMonitor monitor = new StuckMonitor();

        Robot robot = new Robot("R-Blocked", 5, 5);
        robot.setTarget(new Point(5, 10)); // Robot has intent
        robot.setPath(List.of(new Point(5, 6), new Point(5, 7)));

        addRobot(controller, robot);

        // Update initial position tracking
        monitor.update(controller);
        assertEquals(0, monitor.getBlockedTicks(robot.getId()));

        // Simulate blocking for 5 ticks (not yet exceeding threshold)
        for (int i = 1; i <= 5; i++) {
            robot.waitOneTick();
            monitor.update(controller);
            assertEquals(i, monitor.getBlockedTicks(robot.getId()), "Blocked tick counter should track consecutive stationary ticks");
            assertFalse(monitor.isStuck(robot.getId()), "Robot should not exceed threshold at <= 5 ticks");
        }

        // 6th tick: count reaches 6 > 5, triggers evasive maneuver
        robot.waitOneTick();
        monitor.update(controller);

        // Stuck threshold triggered evasive maneuver
        assertFalse(robot.getPath().isEmpty(), "Evasive path must be assigned to stuck robot");
        Point evasiveStep = robot.peekNextStep();
        assertNotNull(evasiveStep, "Evasive step must not be null");

        // Verify step is adjacent to (5,5)
        int dist = Math.abs(evasiveStep.x - 5) + Math.abs(evasiveStep.y - 5);
        assertEquals(1, dist, "Evasive step must be adjacent neighbor");
        assertNotEquals(TileType.SHELF, grid.getTile(evasiveStep.x, evasiveStep.y), "Evasive step cannot be a shelf");
    }

    @Test
    @org.junit.jupiter.api.Test
    @DisplayName("Verify manual computeEvasiveStep avoids obstacles and shelves")
    public void testComputeEvasiveStepAvoidsShelvesAndRobots() {
        WarehouseController controller = new WarehouseController(10, 10);
        Grid grid = controller.getGrid();
        StuckMonitor monitor = new StuckMonitor();

        Robot stuckRobot = new Robot("R-Target", 2, 2);
        addRobot(controller, stuckRobot);

        // Block North with SHELF
        grid.setTile(2, 1, TileType.SHELF);
        // Block South with SHELF
        grid.setTile(2, 3, TileType.SHELF);
        // Block West with another Robot
        Robot blocker = new Robot("R-Blocker", 1, 2);
        addRobot(controller, blocker);

        // Only East (3, 2) is free
        Point evasive = monitor.computeEvasiveStep(stuckRobot, grid, controller);
        assertNotNull(evasive, "Must find available unblocked tile");
        assertEquals(new Point(3, 2), evasive, "Evasive step must select only unblocked neighbor");

        boolean evaded = monitor.triggerEvasiveManeuver(stuckRobot, grid, controller);
        assertTrue(evaded, "Evasive maneuver trigger should return true");
        assertEquals(new Point(3, 2), stuckRobot.peekNextStep());
    }

    @Test
    @org.junit.jupiter.api.Test
    @DisplayName("Verify robot movement resets blocked tick counter")
    public void testRobotMovementResetsBlockedCounter() {
        WarehouseController controller = new WarehouseController(20, 20);
        StuckMonitor monitor = new StuckMonitor();

        Robot robot = new Robot("R-Moving", 4, 4);
        robot.setTarget(new Point(10, 10));
        addRobot(controller, robot);

        // Stationary for 5 ticks
        monitor.update(controller);
        for (int i = 0; i < 5; i++) {
            monitor.update(controller);
        }
        assertEquals(5, monitor.getBlockedTicks(robot.getId()));

        // Robot moves to (4, 5)
        robot.setPath(List.of(new Point(4, 5)));
        robot.move();
        assertEquals(4, robot.getX());
        assertEquals(5, robot.getY());

        monitor.update(controller);
        assertEquals(0, monitor.getBlockedTicks(robot.getId()), "Moving should reset blocked tick counter to 0");
    }
}
