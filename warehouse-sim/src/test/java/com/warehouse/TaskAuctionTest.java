package com.warehouse;

import com.warehouse.model.Grid;
import com.warehouse.model.Package;
import com.warehouse.model.Robot;
import com.warehouse.model.TileType;
import com.warehouse.simulation.Dispatcher;
import com.warehouse.simulation.WarehouseController;
import org.junit.Test;
import org.junit.jupiter.api.DisplayName;

import java.awt.Point;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for Dispatcher task auction bidding and priority package routing.
 */
public class TaskAuctionTest {

    @Test
    @org.junit.jupiter.api.Test
    @DisplayName("Verify dispatcher bidding prefers closer robots")
    public void testBiddingPrefersCloserRobots() {
        WarehouseController controller = new WarehouseController(30, 30);
        Dispatcher dispatcher = new Dispatcher(controller);

        Point target = new Point(10, 10);

        Robot closeRobot = new Robot("R-Close", 10, 8); // Manhattan dist = 2
        Robot farRobot = new Robot("R-Far", 10, 0);     // Manhattan dist = 10

        closeRobot.setBatteryLevel(100.0);
        farRobot.setBatteryLevel(100.0);

        double bidClose = dispatcher.calculateBid(closeRobot, target);
        double bidFar = dispatcher.calculateBid(farRobot, target);

        assertTrue(bidClose < bidFar, "Close robot must produce lower bid than far robot");

        Robot winner = dispatcher.conductAuction(Arrays.asList(farRobot, closeRobot), target);
        assertEquals(closeRobot.getId(), winner.getId(), "Close robot should win task auction");
    }

    @Test
    @org.junit.jupiter.api.Test
    @DisplayName("Verify dispatcher bidding prefers higher battery robots")
    public void testBiddingPrefersHigherBatteryRobots() {
        WarehouseController controller = new WarehouseController(30, 30);
        Dispatcher dispatcher = new Dispatcher(controller);

        Point target = new Point(15, 15);

        // Same distance, different battery
        Robot fullRobot = new Robot("R-Full", 15, 10);
        Robot lowRobot = new Robot("R-Low", 15, 10);

        fullRobot.setBatteryLevel(95.0);
        lowRobot.setBatteryLevel(20.0); // Below 25% incurs steep penalty

        double bidFull = dispatcher.calculateBid(fullRobot, target);
        double bidLow = dispatcher.calculateBid(lowRobot, target);

        assertTrue(bidFull < bidLow, "High battery robot must bid lower than low battery robot");

        Robot winner = dispatcher.conductAuction(Arrays.asList(lowRobot, fullRobot), target);
        assertEquals(fullRobot.getId(), winner.getId(), "High battery robot should win task auction");
    }

    @Test
    @org.junit.jupiter.api.Test
    @DisplayName("Verify priority package routing to hot zones near outbound docks")
    public void testPriorityPackageRoutingToHotZone() {
        WarehouseController controller = new WarehouseController(40, 20);
        Grid grid = controller.getGrid();

        // Docks
        Point inboundDock = new Point(0, 10);
        Point outboundDock = new Point(39, 10);
        grid.setTile(0, 10, TileType.INBOUND_DOCK);
        grid.setTile(39, 10, TileType.OUTBOUND_DOCK);

        // Shelves: Cold shelf near inbound dock vs Hot shelf near outbound dock
        Point coldShelf = new Point(5, 10);
        Point hotShelf = new Point(35, 10);
        // Leave tiles as EMPTY so HighwayStrategy can navigate onto them

        // Populate controller facilities via encapsulated domain API
        controller.registerFacility(inboundDock, TileType.INBOUND_DOCK);
        controller.registerFacility(outboundDock, TileType.OUTBOUND_DOCK);
        controller.registerFacility(coldShelf, TileType.SHELF);
        controller.registerFacility(hotShelf, TileType.SHELF);
        controller.getHighwayManager().analyzeMap(grid);

        Dispatcher dispatcher = new Dispatcher(controller);

        // Verify HotZone classification
        assertTrue(dispatcher.isHotZone(hotShelf), "Shelf near outbound dock must be in hot zone");
        assertFalse(dispatcher.isHotZone(coldShelf), "Shelf near inbound dock must not be in hot zone");

        // HIGH priority package should route to hot zone shelf
        Package highPriPkg = new Package(5.0, Package.Priority.HIGH);
        Point assignedShelf = dispatcher.findReachableShelf(highPriPkg, inboundDock);

        assertNotNull(assignedShelf, "Dispatcher must find a reachable shelf");
        assertEquals(hotShelf, assignedShelf, "High priority package must route to hot zone shelf near outbound dock");
    }
}
