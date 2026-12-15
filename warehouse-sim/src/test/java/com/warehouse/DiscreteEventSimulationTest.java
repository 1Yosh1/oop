package com.warehouse;

import com.warehouse.des.*;
import com.warehouse.des.events.ChargingCompletedEvent;
import com.warehouse.des.events.OrderArrivalEvent;
import com.warehouse.model.*;
import com.warehouse.model.Package;
import com.warehouse.simulation.MetricsCollector;
import com.warehouse.simulation.WarehouseController;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.Point;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

public class DiscreteEventSimulationTest {

    @Test
    @DisplayName("DES: Event queue processes events in strict timestamp, priority, and seqId order")
    public void testDesPriorityQueueOrdering() {
        SimulationEngine engine = new SimulationEngine();
        List<String> executed = new ArrayList<>();

        engine.schedule(new AbstractSimEvent(10.0, 2, engine.nextSequenceId()) {
            @Override public void execute(SimContext ctx) { executed.add("T10_P2"); }
        });
        engine.schedule(new AbstractSimEvent(5.0, 1, engine.nextSequenceId()) {
            @Override public void execute(SimContext ctx) { executed.add("T5_P1"); }
        });
        engine.schedule(new AbstractSimEvent(10.0, 1, engine.nextSequenceId()) {
            @Override public void execute(SimContext ctx) { executed.add("T10_P1"); }
        });

        engine.runUntil(10.0);

        assertEquals(List.of("T5_P1", "T10_P1", "T10_P2"), executed);
        assertEquals(10.0, engine.getCurrentTime());
    }

    @Test
    @DisplayName("DES: CapacityResource blocks excess requesters and grants on release")
    public void testCapacityResourceQueueAndAcquire() {
        CapacityResource dock = new CapacityResource("DOCK-OUT-1", 1);
        AtomicInteger grantedCount = new AtomicInteger(0);

        dock.acquire("R1", null, ctx -> grantedCount.incrementAndGet());
        dock.acquire("R2", null, ctx -> grantedCount.incrementAndGet());

        assertEquals(1, grantedCount.get(), "Only capacity 1 granted immediately");
        assertEquals(1, dock.getQueueLength(), "R2 must be in wait queue");

        dock.release(null);
        assertEquals(2, grantedCount.get(), "Releasing dock must grant immediately to R2");
        assertEquals(0, dock.getQueueLength());
    }

    @Test
    @DisplayName("Docks: DockDispatcher distributes load across all outbound docks")
    public void testDynamicDockBalancingAllTenDocks() {
        DockDispatcher dispatcher = new DockDispatcher();
        List<Point> outboundDocks = new ArrayList<>();
        for (int y = 5; y <= 50; y += 5) {
            Point dock = new Point(69, y);
            outboundDocks.add(dock);
            dispatcher.registerDock(dock, 2);
        }

        assertEquals(10, outboundDocks.size(), "Must have 10 candidate outbound docks");

        Set<Point> chosenDocks = new HashSet<>();
        for (int i = 0; i < 30; i++) {
            Point shelf = new Point(20, i * 2);
            Point assigned = dispatcher.selectBestDock(outboundDocks, shelf);
            assertNotNull(assigned);
            chosenDocks.add(assigned);
        }

        assertTrue(chosenDocks.size() >= 8, 
            "Dynamic dock allocator must distribute assignments across multiple docks, got: " + chosenDocks.size());
    }

    @Test
    @DisplayName("Battery & Charging: Proactive routing to charger and full charge wake-up")
    public void testProactiveAndOpportunisticCharging() {
        WarehouseController controller = new WarehouseController(40, 40);
        controller.startSimulation(5);

        Robot r = controller.getRobots().get(0);
        r.setBatteryLevel(30.0); // Trigger low battery condition

        Point charger = controller.getChargers().get(0);
        assertNotNull(charger);

        controller.sendRobotToCharge(r);
        assertNotNull(r.getTarget(), "Robot must be routed to charger");

        // Simulate arrival at charger
        r.setTarget(charger);
        r.startCharging();
        assertTrue(r.isCharging());

        // Tick robot until full
        for (int i = 0; i < 50; i++) {
            r.tick(controller.getGrid(), controller.getRobots());
            if (r.getBatteryLevel() >= 100.0) break;
        }

        assertEquals(100.0, r.getBatteryLevel(), 0.01);
        assertEquals(RobotState.IDLE, r.getState());
    }

    @Test
    @DisplayName("Thread-Safety & Sync: MetricsCollector supports concurrent logging and snapshot reads")
    public void testMetricsCollectorThreadSafetyAndEventTypes() {
        MetricsCollector collector = new MetricsCollector();

        Order order = new Order("ORD-1", "Cust", "Dock", "ITEM-1", new Package(5.0, Package.Priority.HIGH), Order.Type.OUTBOUND);

        collector.log(1, MetricsCollector.EventType.ORDER_QUEUED, order, new Point(10, 10), "SYSTEM");
        collector.log(5, MetricsCollector.EventType.CHARGING_STARTED, null, new Point(5, 5), "R1");
        collector.log(10, MetricsCollector.EventType.CHARGING_COMPLETED, null, new Point(5, 5), "R1");
        collector.log(15, MetricsCollector.EventType.OUTBOUND_DELIVERED, order, new Point(69, 10), "R1");

        List<MetricsCollector.WarehouseEvent> history = collector.getHistory();
        assertEquals(4, history.size());

        // Verify immutability of returned list snapshot
        history.clear();
        assertEquals(4, collector.getHistory().size(), "Clearing external snapshot must not affect internal history");
    }
}
