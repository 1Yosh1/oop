package com.warehouse.simulation;
public class DebugDump {
    public static void dump(WarehouseController c) {
        System.out.println("RESERVED RESOURCES: " + c.getReservedResources().size());
        for (java.awt.Point p : c.getReservedResources()) {
            System.out.println("Reserved: " + p);
        }
    }
}
