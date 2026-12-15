package com.warehouse.model;

/**
 * Operational lifecycle states for autonomous warehouse robots,
 * encapsulating movement eligibility and mission classification metadata.
 */
public enum RobotState {
    IDLE("Idle", true, false, false),
    RECEIVING("Receiving", true, true, false),
    STOWING("Stowing", true, true, true),
    PICKING("Picking", true, true, false),
    SHIPPING("Shipping", true, true, true),
    CARRYING("Carrying", true, true, true),
    CHARGING("Charging", false, false, false),
    CRASHED("Crashed", false, false, false),
    STUCK("Stuck", true, true, false);

    private final String displayName;
    private final boolean movable;
    private final boolean activeMission;
    private final boolean carryingLoad;

    RobotState(String displayName, boolean movable, boolean activeMission, boolean carryingLoad) {
        this.displayName = displayName;
        this.movable = movable;
        this.activeMission = activeMission;
        this.carryingLoad = carryingLoad;
    }

    public String getDisplayName() { return displayName; }
    public boolean canMove() { return movable; }
    public boolean isActiveMission() { return activeMission; }
    public boolean isCarryingLoad() { return carryingLoad; }
}
