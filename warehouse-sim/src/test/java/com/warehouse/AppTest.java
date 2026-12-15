package com.warehouse;

import com.warehouse.model.AgentFactory;
import com.warehouse.model.Robot;
import com.warehouse.simulation.WarehouseController;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class AppTest {

    @Test
    @DisplayName("Bootstrap: Controller initializes Mega Warehouse with polymorphic fleet and stations")
    public void testApplicationBootstrap() {
        WarehouseController controller = new WarehouseController(70, 60);
        controller.startSimulation(10);

        assertEquals(70, controller.getGrid().getWidth());
        assertEquals(60, controller.getGrid().getHeight());
        assertEquals(10, controller.getRobots().size());
        assertFalse(controller.getStations().isEmpty(), "Stations registry must be populated on bootstrap");

        Robot created = AgentFactory.createRobot("FAST", "R-BOOT", 1, 1);
        assertEquals("FAST", created.getTypeLabel());
    }
}
