package com.amazonia.simulation;

import com.amazonia.model.Order;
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
        OUTBOUND_DELIVERED  // Package delivered to dock
    }

    public record WarehouseEvent(long tick, EventType type, String orderId, String itemDesc, double weight, Point location, String robotId) {
        public String toCSV() {
            return String.format("%d,%s,%s,%s,%.2f,%d:%d,%s", tick, type, orderId, itemDesc, weight, location.x, location.y, robotId);
        }
    }

    private final List<WarehouseEvent> history = new ArrayList<>();

    public synchronized void log(long tick, EventType type, Order order, Point location, String robotId) {
        history.add(new WarehouseEvent(
            tick, 
            type, 
            order.getId(), 
            order.getItemDescription(), 
            order.getPackage() != null ? order.getPackage().getWeight() : 0.0, 
            location, 
            robotId
        ));
    }

    public void dumpToCSV(String filename) {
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
    
    public void clear() { history.clear(); }
    public List<WarehouseEvent> getHistory() { return history; }
}