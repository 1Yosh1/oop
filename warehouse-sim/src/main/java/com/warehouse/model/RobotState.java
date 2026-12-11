package com.warehouse.model;

public enum RobotState {
    IDLE,       // Blue
    RECEIVING,  // En route to dock
    STOWING,    // Carrying package dock -> shelf
    PICKING,    // En route to shelf
    SHIPPING,   // Carrying package shelf -> dock
    CARRYING,   // Red
    CHARGING,   // Green
    CRASHED,
    STUCK       // Yellow (Debug)
}