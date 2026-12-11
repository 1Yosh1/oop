package com.warehouse.model;

import java.util.UUID;

public class Package {
    // Encapsulation: Private fields 
    private final UUID id;
    private final double weight; // 1-50kg
    private final Priority priority;
    private final long tCreated; // Timestamp

    public enum Priority { HIGH, NORMAL, LOW }

    public Package(double weight, Priority priority) {
        this.id = UUID.randomUUID();
        this.weight = weight;
        this.priority = priority;
        this.tCreated = System.currentTimeMillis();
    }

    // Getters only (Immutable data)
    public double getWeight() { return weight; }
    public Priority getPriority() { return priority; }
    public UUID getId() { return id; }
}