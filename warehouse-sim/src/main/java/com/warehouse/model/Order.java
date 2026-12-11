package com.warehouse.model;

import java.awt.Point;

public class Order implements Comparable<Order> {
    public enum Type { INBOUND, OUTBOUND }

    // Core Data
    private final String id;
    private final String customer;
    private final String address;
    private final String itemDescription;
    
    // Physics & Logic
    private final Package pkg;
    private final Type type;
    private Point targetLocation; // Assigned by Controller later
    private Point finalDestination; // For outbound orders
    private final long timestamp;
    private double arrivalSimTime = 0.0;

    public Order(String id, String customer, String address, String item, Package pkg, Type type) {
        this.id = id;
        this.customer = customer;
        this.address = address;
        this.itemDescription = item;
        this.pkg = pkg;
        this.type = type;
        this.timestamp = System.currentTimeMillis();
    }

    // Setters for the Controller to assign shelf spots
    public void setLocation(Point p) { this.targetLocation = p; }

    public String getId() { return id; }
    public Package getPackage() { return pkg; }
    public Point getLocation() { return targetLocation; }
    public Type getType() { return type; }
    public String getItemDescription() { return itemDescription; }
    public void setFinalDestination(Point p) { this.finalDestination = p; }
    public Point getFinalDestination() { return finalDestination; }
    public double getArrivalSimTime() { return arrivalSimTime; }
    public void setArrivalSimTime(double arrivalSimTime) { this.arrivalSimTime = arrivalSimTime; }
    public String getDetails() { return itemDescription + " for " + customer; }

    @Override
    public int compareTo(Order other) {
        // 1. Priority First (High -> Normal -> Low)
        int p1 = this.pkg.getPriority().ordinal();
        int p2 = other.pkg.getPriority().ordinal();
        if (p1 != p2) return Integer.compare(p1, p2);

        // 2. Weight Second (Lighter items processed faster? Or Heavier first?)
        // Let's prioritize LIGHTER items to clear throughput numbers faster
        int w1 = (int) this.pkg.getWeight();
        int w2 = (int) other.pkg.getWeight();
        if (w1 != w2) return Integer.compare(w1, w2);

        // 3. FIFO
        return Long.compare(this.timestamp, other.timestamp);
    }
}