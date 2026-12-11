package com.warehouse.simulation;

import com.warehouse.model.Order;
import java.awt.Point;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;

public class MetricsCollector {
    public enum EventType {
        INBOUND_STORED,     // Package placed on shelf
        OUTBOUND_PICKED,    // Package removed from shelf
        OUTBOUND_DELIVERED, // Package delivered to dock
        CHARGING_STARTED,   // Robot entered charger
        CHARGING_COMPLETED, // Robot fully charged
        DOCK_ASSIGNED,      // Dock dynamically allocated
        ORDER_QUEUED,       // Order arrived in system
        ROBOT_DISPATCHED,   // Robot assigned to mission
        DEADLOCK_RESOLVED   // Traffic unstuck
    }

    public record WarehouseEvent(long tick, EventType type, String orderId, String itemDesc, double weight, Point location, String robotId) {
        public String toCSV() {
            int lx = location != null ? location.x : -1;
            int ly = location != null ? location.y : -1;
            return String.format("%d,%s,%s,%s,%.2f,%d:%d,%s", 
                tick, type, 
                orderId != null ? orderId : "N/A", 
                itemDesc != null ? itemDesc : "N/A", 
                weight, lx, ly, 
                robotId != null ? robotId : "SYSTEM");
        }
    }

    private final List<WarehouseEvent> history = new ArrayList<>();

    public synchronized void log(long tick, EventType type, Order order, Point location, String robotId) {
        history.add(new WarehouseEvent(
            tick, 
            type, 
            order != null ? order.getId() : "N/A", 
            order != null ? order.getItemDescription() : "N/A", 
            (order != null && order.getPackage() != null) ? order.getPackage().getWeight() : 0.0, 
            location != null ? new Point(location) : new Point(0, 0), 
            robotId != null ? robotId : "SYSTEM"
        ));
    }

    public synchronized void logSystem(long tick, EventType type, String desc, Point location, String robotId) {
        history.add(new WarehouseEvent(
            tick,
            type,
            "SYS",
            desc,
            0.0,
            location != null ? new Point(location) : new Point(0, 0),
            robotId != null ? robotId : "SYSTEM"
        ));
    }

    public synchronized void dumpToCSV(String filename) {
        try (PrintWriter pw = new PrintWriter(new FileWriter(filename))) {
            pw.println("Tick,Type,OrderID,Item,Weight,Location,RobotID");
            for (WarehouseEvent e : history) {
                pw.println(e.toCSV());
            }
            System.out.println("📄 METRICS: Data dumped to " + filename + " (" + history.size() + " events)");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
    
    public synchronized void clear() { history.clear(); }
    public synchronized List<WarehouseEvent> getHistory() { return new ArrayList<>(history); }
}