package com.warehouse;

import com.warehouse.model.Grid;
import com.warehouse.model.Package;
import com.warehouse.model.Robot;
import com.warehouse.model.StandardRobot;
import com.warehouse.model.TileType;
import com.warehouse.simulation.Dispatcher;
import com.warehouse.simulation.WarehouseController;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.Point;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for Dispatcher task auction bidding and priority package routing.
 */
public class TaskAuctionTest {

    @Test
    @DisplayName("Verify dispatcher bidding prefers closer robots")
    public void testBiddingPrefersCloserRobots() {
        WarehouseController controller = new WarehouseController(30, 30);
        Dispatcher dispatcher = new Dispatcher(controller);

        Point target = new Point(10, 10);

        Robot closeRobot = new StandardRobot("R-Close", 10, 8);
        Robot farRobot = new StandardRobot("R-Far", 10, 0);

        closeRobot.setBatteryLevel(100.0);
        farRobot.setBatteryLevel(100.0);

        double bidClose = dispatcher.calculateBid(closeRobot, target);
        double bidFar = dispatcher.calculateBid(farRobot, target);

        assertTrue(bidClose < bidFar, "Close robot must produce lower bid than far robot");

        Robot winner = dispatcher.conductAuction(Arrays.asList(farRobot, closeRobot), target);
        assertEquals(closeRobot.getId(), winner.getId(), "Close robot should win task auction");
    }

    @Test
    @DisplayName("Verify dispatcher bidding prefers higher battery robots")
    public void testBiddingPrefersHigherBatteryRobots() {
        WarehouseController controller = new WarehouseController(30, 30);
        Dispatcher dispatcher = new Dispatcher(controller);

        Point target = new Point(15, 15);

        Robot fullRobot = new StandardRobot("R-Full", 15, 10);
        Robot lowRobot = new StandardRobot("R-Low", 15, 10);

        fullRobot.setBatteryLevel(95.0);
        lowRobot.setBatteryLevel(20.0);

        double bidFull = dispatcher.calculateBid(fullRobot, target);
        double bidLow = dispatcher.calculateBid(lowRobot, target);

        assertTrue(bidFull < bidLow, "High battery robot must bid lower than low battery robot");

        Robot winner = dispatcher.conductAuction(Arrays.asList(lowRobot, fullRobot), target);
        assertEquals(fullRobot.getId(), winner.getId(), "High battery robot should win task auction");
    }

    @Test
    @DisplayName("Verify priority package routing to hot zones near outbound docks")
    public void testPriorityPackageRoutingToHotZone() {
        WarehouseController controller = new WarehouseController(40, 20);
        Grid grid = controller.getGrid();

        Point inboundDock = new Point(0, 10);
        Point outboundDock = new Point(39, 10);
        grid.setTile(0, 10, TileType.INBOUND_DOCK);
        grid.setTile(39, 10, TileType.OUTBOUND_DOCK);

        Point coldShelf = new Point(5, 10);
        Point hotShelf = new Point(35, 10);

        controller.registerFacility(inboundDock, TileType.INBOUND_DOCK);
        controller.registerFacility(outboundDock, TileType.OUTBOUND_DOCK);
        controller.registerFacility(coldShelf, TileType.SHELF);
        controller.registerFacility(hotShelf, TileType.SHELF);
        controller.getHighwayManager().analyzeMap(grid);

        Dispatcher dispatcher = new Dispatcher(controller);

        assertTrue(dispatcher.isHotZone(hotShelf), "Shelf near outbound dock must be in hot zone");
        assertFalse(dispatcher.isHotZone(coldShelf), "Shelf near inbound dock must not be in hot zone");

        Package highPriPkg = new Package(5.0, Package.Priority.HIGH);
        Point assignedShelf = dispatcher.findReachableShelf(highPriPkg, inboundDock);

        assertNotNull(assignedShelf, "Dispatcher must find a reachable shelf");
        assertEquals(hotShelf, assignedShelf, "High priority package must route to hot zone shelf near outbound dock");
    }
}
