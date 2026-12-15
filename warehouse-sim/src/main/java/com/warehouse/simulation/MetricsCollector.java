package com.warehouse.simulation;

import com.warehouse.model.Order;
import java.awt.Point;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Thread-safe event telemetry collector supporting defensive history snapshots
 * and RFC-4180 locale-independent (Locale.US) CSV export.
 */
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
        public WarehouseEvent {
            location = location != null ? new Point(location) : new Point(0, 0);
        }

        @Override
        public Point location() {
            return new Point(location);
        }

        public String toCSV() {
            int lx = location.x;
            int ly = location.y;
            return String.format(Locale.US, "%d,%s,%s,%s,%.2f,%d:%d,%s",
                tick,
                type,
                escapeCsv(orderId != null ? orderId : "N/A"),
                escapeCsv(itemDesc != null ? itemDesc : "N/A"),
                weight,
                lx, ly,
                escapeCsv(robotId != null ? robotId : "SYSTEM"));
        }

        private static String escapeCsv(String field) {
            if (field.contains(",") || field.contains("\"") || field.contains("\n")) {
                return "\"" + field.replace("\"", "\"\"") + "\"";
            }
            return field;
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

    public synchronized void dumpToCSV(String filename) throws IOException {
        try (PrintWriter pw = new PrintWriter(new FileWriter(filename, StandardCharsets.UTF_8))) {
            pw.println("Tick,Type,OrderID,Item,Weight,Location,RobotID");
            for (WarehouseEvent e : history) {
                pw.println(e.toCSV());
            }
        }
    }

    public synchronized void clear() { history.clear(); }
    public synchronized List<WarehouseEvent> getHistory() { return new ArrayList<>(history); }
}
