package com.amazonia.simulation;
public class StateDumper {
    public static void dump(WarehouseController c) {
        System.out.println("=== STATE DUMP ===");
        System.out.println("Pending In: " + c.getInboundQueue().size());
        System.out.println("Pending Out: " + c.getOutboundQueue().size());
        System.out.println("Idle Robots: " + c.getRobots().stream().filter(r -> r.isIdle() && !r.isCharging()).count());
        System.out.println("Available Workers: " + c.getRobots().stream().filter(r -> r.isIdle() && !r.isCharging() && r.getBatteryLevel() >= 30.0).count());
        
        System.out.println("Reserved Resources:");
        for (java.awt.Point p : c.getReservedResources()) {
            System.out.println(" - " + p.x + "," + p.y);
        }
        
        if (!c.getInboundQueue().isEmpty()) {
            com.amazonia.model.Order o = c.getInboundQueue().peek();
            System.out.println("Inbound Peek: " + o.getId() + " - " + o.getItemDescription());
        }
        
        if (!c.getOutboundQueue().isEmpty()) {
            com.amazonia.model.Order o = c.getOutboundQueue().peek();
            System.out.println("Outbound Peek: " + o.getId() + " - " + o.getItemDescription());
            java.awt.Point shelf = c.getItemLocations().get(o.getItemDescription());
            System.out.println("Outbound Item Location: " + (shelf != null ? shelf.x + "," + shelf.y : "null"));
            if (shelf != null) {
                System.out.println("Is Shelf Reserved? " + c.getReservedResources().contains(shelf));
            }
        }
    }
}
