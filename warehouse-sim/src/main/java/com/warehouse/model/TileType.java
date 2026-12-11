package com.warehouse.model;

public enum TileType {
    EMPTY,
    SHELF,           // Obstacle
    INBOUND_DOCK,    // Spawning point
    OUTBOUND_DOCK,   // Delivery point
    CHARGING_STATION // Refuel point
}