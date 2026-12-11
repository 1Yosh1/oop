package com.warehouse.model;

import java.awt.Point;

/**
 * Immutable 2D grid coordinate value object decoupling domain logic from mutable AWT UI points.
 */
public record Position(int x, int y) {

    public static Position from(Point p) {
        if (p == null) return null;
        return new Position(p.x, p.y);
    }

    public Point toPoint() {
        return new Point(x, y);
    }

    public Position offset(int dx, int dy) {
        return new Position(x + dx, y + dy);
    }

    public int manhattanDistanceTo(Position other) {
        return Math.abs(this.x - other.x) + Math.abs(this.y - other.y);
    }

    public boolean equalsPoint(Point p) {
        return p != null && this.x == p.x && this.y == p.y;
    }

    @Override
    public String toString() {
        return "(" + x + "," + y + ")";
    }
}
