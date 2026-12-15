package com.warehouse;

import com.warehouse.model.BatteryDepletedException;
import com.warehouse.model.Grid;
import com.warehouse.model.Package;
import com.warehouse.model.Robot;
import com.warehouse.model.RobotState;
import com.warehouse.model.StandardRobot;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.Point;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for robot physics, battery scaling, charging states, and depletion handling.
 */
public class PhysicsAndBatteryTest {

    @Test
    @DisplayName("Verify battery drain scales with package weight")
    public void testBatteryDrainScalesWithPackageWeight() {
        Grid grid = new Grid(20, 20);
        List<Robot> others = Collections.emptyList();

        Robot emptyRobot = new StandardRobot("R-Empty", 1, 1);
        Robot lightRobot = new StandardRobot("R-Light", 2, 2);
        Robot heavyRobot = new StandardRobot("R-Heavy", 3, 3);

        Package lightPkg = new Package(10.0, Package.Priority.NORMAL);
        Package heavyPkg = new Package(50.0, Package.Priority.NORMAL);

        lightRobot.pickup(lightPkg);
        heavyRobot.pickup(heavyPkg);

        int ticks = 20;
        for (int i = 0; i < ticks; i++) {
            emptyRobot.tick(grid, others);
            lightRobot.tick(grid, others);
            heavyRobot.tick(grid, others);
        }

        double emptyBattery = emptyRobot.getBatteryLevel();
        double lightBattery = lightRobot.getBatteryLevel();
        double heavyBattery = heavyRobot.getBatteryLevel();

        assertTrue(emptyBattery > lightBattery, "Empty robot should preserve more battery than light load");
        assertTrue(lightBattery > heavyBattery, "Light robot should preserve more battery than heavy load");

        double emptyDrain = 100.0 - emptyBattery;
        double lightDrain = 100.0 - lightBattery;
        double heavyDrain = 100.0 - heavyBattery;

        assertTrue(heavyDrain > lightDrain, "Heavy package drain must exceed light package drain");
        assertTrue(lightDrain > emptyDrain, "Package drain must exceed empty robot drain");
    }

    @Test
    @DisplayName("Verify robot transitions to charging state and recharges")
    public void testRobotTransitionsToChargingState() {
        Robot robot = new StandardRobot("R-Charge", 5, 5);
        robot.setBatteryLevel(25.0);
        assertEquals(25.0, robot.getBatteryLevel(), 0.001);

        robot.startCharging();
        assertEquals(RobotState.CHARGING, robot.getState());
        assertTrue(robot.isCharging());
        assertTrue(robot.getPath().isEmpty(), "Charging robot path must be cleared");

        robot.move();
        assertEquals(5, robot.getX());
        assertEquals(5, robot.getY());

        Grid grid = new Grid(20, 20);
        robot.tick(grid, Collections.emptyList());
        assertEquals(27.5, robot.getBatteryLevel(), 0.001);
        assertEquals(RobotState.CHARGING, robot.getState());

        while (robot.getState() == RobotState.CHARGING) {
            robot.tick(grid, Collections.emptyList());
        }
        assertEquals(RobotState.IDLE, robot.getState());
        assertEquals(100.0, robot.getBatteryLevel(), 0.001);
    }

    @Test
    @DisplayName("Verify battery depletion triggers exception and crashed state")
    public void testBatteryDepletionHandling() {
        Robot robot = new StandardRobot("R-Drain", 2, 2);

        assertThrows(BatteryDepletedException.class, () -> robot.drainBattery(105.0));

        assertEquals(0.0, robot.getBatteryLevel(), 0.001);
        assertEquals(RobotState.CRASHED, robot.getState());

        robot.setPath(List.of(new Point(2, 3)));
        robot.move();
        assertEquals(2, robot.getX());
        assertEquals(2, robot.getY());
    }

    @Test
    @DisplayName("Verify setBatteryLevel to zero triggers BatteryDepletedException")
    public void testSetBatteryLevelZeroHandling() {
        Robot robot = new StandardRobot("R-Zero", 3, 3);
        assertThrows(BatteryDepletedException.class, () -> robot.setBatteryLevel(0.0));
        assertEquals(RobotState.CRASHED, robot.getState());
        assertEquals(0.0, robot.getBatteryLevel(), 0.001);
    }
}
