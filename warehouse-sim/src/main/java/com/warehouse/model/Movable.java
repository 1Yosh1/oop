package com.warehouse.model;

/**
 * Capability interface representing any autonomous entity capable of discrete grid locomotion.
 * Combined with {@link Rechargeable} on {@link Robot} to demonstrate interface-based multi-typing.
 */
public interface Movable {
    int getX();
    int getY();
    Position getPosition();
    void moveTo(Position pos);
    void moveTo(int x, int y);
    double getStepDuration();
}
