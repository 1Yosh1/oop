package com.warehouse;

import com.warehouse.model.BatteryDepletedException;
import com.warehouse.model.Grid;
import com.warehouse.model.Package;
import com.warehouse.model.Robot;
import com.warehouse.model.RobotState;
import com.warehouse.model.TileType;
import com.warehouse.simulation.WarehouseController;
import org.junit.Test;
import org.junit.jupiter.api.DisplayName;

import java.awt.Point;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for robot physics, battery scaling, charging states, and depletion handling.
 */
public class PhysicsAndBatteryTest {

    @Test
    @org.junit.jupiter.api.Test
    @DisplayName("Verify battery drain scales with package weight")
    public void testBatteryDrainScalesWithPackageWeight() {
        Grid grid = new Grid(20, 20);
        List<Robot> others = Collections.emptyList();

        Robot emptyRobot = new Robot("R-Empty", 1, 1);
        Robot lightRobot = new Robot("R-Light", 2, 2);
        Robot heavyRobot = new Robot("R-Heavy", 3, 3);

        Package lightPkg = new Package(10.0, Package.Priority.NORMAL);
        Package heavyPkg = new Package(50.0, Package.Priority.NORMAL);

        lightRobot.pickup(lightPkg);
        heavyRobot.pickup(heavyPkg);

        // Run 20 ticks
        int ticks = 20;
        for (int i = 0; i < ticks; i++) {
            emptyRobot.tick(grid, others);
            lightRobot.tick(grid, others);
            heavyRobot.tick(grid, others);
        }

        double emptyBattery = emptyRobot.getBatteryLevel();
        double lightBattery = lightRobot.getBatteryLevel();
        double heavyBattery = heavyRobot.getBatteryLevel();

        // Empty drain: 0.02/tick * 20 = 0.40 -> 99.60
        // Light drain: (0.02 + 10 * 0.005)/tick = 0.07 * 20 = 1.40 -> 98.60
        // Heavy drain: (0.02 + 50 * 0.005)/tick = 0.27 * 20 = 5.40 -> 94.60
        assertTrue(emptyBattery > lightBattery, "Empty robot should preserve more battery than light load");
        assertTrue(lightBattery > heavyBattery, "Light robot should preserve more battery than heavy load");

        double emptyDrain = 100.0 - emptyBattery;
        double lightDrain = 100.0 - lightBattery;
        double heavyDrain = 100.0 - heavyBattery;

        assertTrue(heavyDrain > lightDrain, "Heavy package drain must exceed light package drain");
        assertTrue(lightDrain > emptyDrain, "Package drain must exceed empty robot drain");
    }

    @Test
    @org.junit.jupiter.api.Test
    @DisplayName("Verify robot transitions to charging state and recharges")
    public void testRobotTransitionsToChargingState() {
        Robot robot = new Robot("R-Charge", 5, 5);
        robot.setBatteryLevel(25.0);
        assertEquals(25.0, robot.getBatteryLevel(), 0.001);

        // Transition robot to charging
        robot.startCharging();
        assertEquals(RobotState.CHARGING, robot.getState());
        assertTrue(robot.isCharging());
        assertTrue(robot.getPath().isEmpty(), "Charging robot path must be cleared");

        // Move should be blocked while charging
        robot.move();
        assertEquals(5, robot.getX());
        assertEquals(5, robot.getY());

        // Tick robot while charging: battery should increase 2.5 per tick
        Grid grid = new Grid(20, 20);
        robot.tick(grid, Collections.emptyList());
        assertEquals(27.5, robot.getBatteryLevel(), 0.001);
        assertEquals(RobotState.CHARGING, robot.getState());

        // Charge until full (100.0) -> transitions to IDLE
        while (robot.getState() == RobotState.CHARGING) {
            robot.tick(grid, Collections.emptyList());
        }
        assertEquals(RobotState.IDLE, robot.getState());
        assertEquals(100.0, robot.getBatteryLevel(), 0.001);
    }

    @Test
    @org.junit.jupiter.api.Test
    @DisplayName("Verify battery depletion triggers exception and crashed state")
    public void testBatteryDepletionHandling() {
        Robot robot = new Robot("R-Drain", 2, 2);

        // Drain beyond 0 should throw BatteryDepletedException
        assertThrows(BatteryDepletedException.class, () -> {
            robot.drainBattery(105.0);
        });

        assertEquals(0.0, robot.getBatteryLevel(), 0.001);
        assertEquals(RobotState.CRASHED, robot.getState());

        // Robot should not move when crashed
        robot.setPath(List.of(new Point(2, 3)));
        robot.move();
        assertEquals(2, robot.getX());
        assertEquals(2, robot.getY());
    }

    @Test
    @org.junit.jupiter.api.Test
    @DisplayName("Verify setBatteryLevel to zero triggers BatteryDepletedException")
    public void testSetBatteryLevelZeroHandling() {
        Robot robot = new Robot("R-Zero", 3, 3);
        assertThrows(BatteryDepletedException.class, () -> {
            robot.setBatteryLevel(0.0);
        });
        assertEquals(RobotState.CRASHED, robot.getState());
        assertEquals(0.0, robot.getBatteryLevel(), 0.001);
    }
}
